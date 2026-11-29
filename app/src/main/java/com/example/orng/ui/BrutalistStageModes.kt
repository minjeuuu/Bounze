package com.example.orng.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.TrackEntity
import com.example.orng.lyrics.LyricLine
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.LocalOrngTokens
import kotlin.math.abs
import kotlin.math.sin

/**
 * Zine / Poster Collage Mode:
 * Transforms Now Playing into an indie concert poster / risograph zine sheet combining
 * uncropped square artwork, oversized display typography, halftone dot overlays,
 * barcode metadata strip, and high-contrast cover-extracted color blocks.
 */
@Composable
fun ZinePosterStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    beatPulseBorderEnabled: Boolean,
    onTapOpenLyrics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val coverSeed = remember(track.artSeedColorHex) {
        AlbumArtPastelExtractor.hexToColor(track.artSeedColorHex, Color(0xFFFFD84D))
    }
    val beatBoost by animateFloatAsState(
        targetValue = if (isPlaying && beatPulseBorderEnabled) telemetry.bassEnergy.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh),
        label = "zine_beat_border"
    )
    val dynamicBorderWidth = (2.8f + beatBoost * 3.2f).dp
    val dynamicBorderColor = if (beatBoost > 0.55f) Color(0xFFCCFF00) else Color(0xFF111111)

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(end = 5.dp, bottom = 5.dp)
            .testTag("zine_poster_stage")
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF111111))
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFFDF8EB))
                .border(dynamicBorderWidth, dynamicBorderColor, RoundedCornerShape(16.dp))
                .clickable { onTapOpenLyrics() }
        ) {
            // Risograph Halftone Dot Overlay on poster paper
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dotStep = 14.dp.toPx()
                var y = 8.dp.toPx()
                var row = 0
                while (y < size.height) {
                    var x = if (row % 2 == 0) 8.dp.toPx() else 15.dp.toPx()
                    while (x < size.width) {
                        drawCircle(
                            color = Color(0xFF111111).copy(alpha = 0.065f),
                            radius = 1.6.dp.toPx(),
                            center = Offset(x, y)
                        )
                        x += dotStep
                    }
                    y += dotStep
                    row++
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Concert Issue Masthead Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF111111))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BOUNZE ZINE // ISSUE #${(abs(track.id.hashCode()) % 99 + 1).toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.5.sp,
                            letterSpacing = 1.sp
                        ),
                        color = Color(0xFFCCFF00)
                    )
                    Text(
                        text = "${track.bpm} BPM · ${track.codec.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.5.sp
                        ),
                        color = Color.White
                    )
                }

                // Middle Uncropped Square Artwork + Extracted Accent Block Collage
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val artSide = minOf(maxWidth * 0.62f, maxHeight * 0.94f).coerceAtLeast(120.dp)
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Uncropped Square Cover with slight zine tilt
                        Box(
                            modifier = Modifier
                                .size(artSide)
                                .graphicsLayer { rotationZ = -2.2f }
                                .padding(end = 4.dp, bottom = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = 4.dp, y = 4.dp)
                                    .background(coverSeed)
                                    .border(2.2.dp, Color(0xFF111111))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .border(2.6.dp, Color(0xFF111111))
                            ) {
                                GenerativeAlbumCover(
                                    track = track,
                                    size = artSide,
                                    cornerRadius = 0.dp,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        // Right Poster Side Column: Giant Artist Name + Color Swatch Blocks + Barcode
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(coverSeed)
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            ) {
                                val seedInk = AlbumArtPastelExtractor.ensureReadableInk(Color(0xFF111111), coverSeed)
                                Text(
                                    text = track.artist.uppercase(),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        lineHeight = 16.sp
                                    ),
                                    color = seedInk,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // 3-tone Risograph Ink Swatches
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf(Color(0xFFCCFF00), Color(0xFFFF6B81), Color(0xFF2B3BFF)).forEach { sw ->
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .background(sw, RoundedCornerShape(4.dp))
                                            .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(4.dp))
                                    )
                                }
                            }

                            // Crisp Poster Barcode Strip
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(26.dp)
                                    .background(Color.White)
                                    .border(1.6.dp, Color(0xFF111111))
                                    .padding(horizontal = 4.dp, vertical = 3.dp)
                            ) {
                                val hash = abs(track.title.hashCode() * 31 + track.artist.hashCode())
                                val bars = 26
                                val barW = size.width / bars
                                for (i in 0 until bars) {
                                    val bit = ((hash shr (i % 16)) + i * 7) % 3
                                    if (bit != 0) {
                                        drawRect(
                                            color = Color(0xFF111111),
                                            topLeft = Offset(i * barW, 0f),
                                            size = Size(barW * (if (bit == 2) 0.78f else 0.42f), size.height)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Giant Poster Headline + Album Footnote
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = track.title.uppercase(),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 22.sp,
                            letterSpacing = (-0.5).sp
                        ),
                        color = Color(0xFF111111),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "ALBUM: ${track.album.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold, fontSize = 9.5.sp),
                            color = Color(0xFF333333),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${track.bitDepth}B/${track.sampleRateHz / 1000}K",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                            color = Color(0xFF111111)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Retro-Industrial Oscilloscope & Dot-Matrix LED Rack Visualizer:
 * Teenage Engineering / Braun-inspired studio rack display with razor-sharp gridlines,
 * pixel-crisp dot-matrix LED frequency bars, decaying peak-hold markers, and real-time waveform.
 */
@Composable
fun DotMatrixOscilloscopeStage(
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    track: TrackEntity,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    var rackMode by remember { mutableStateOf("HYBRID") } // HYBRID, DOT_LED, SCOPE
    val peakHold = remember { mutableStateListOf<Float>().apply { repeat(20) { add(0f) } } }

    LaunchedEffect(telemetry.fftBins, isPlaying) {
        val bins = telemetry.fftBins
        for (i in 0 until 20) {
            val raw = if (isPlaying) {
                bins.getOrElse((i * bins.size) / 20) { 0f }.coerceIn(0f, 1f)
            } else 0.04f
            peakHold[i] = if (raw >= peakHold[i]) raw else (peakHold[i] - 0.032f).coerceAtLeast(raw)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(end = 5.dp, bottom = 5.dp)
            .testTag("dot_matrix_scope_stage")
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF121316))
                .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Braun / TE Rack Header with Mode Switcher Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) Color(0xFFFF5500) else Color(0xFF55555F))
                    )
                    Text(
                        text = "OP-RACK // ${track.sampleRateHz / 1000}KHZ",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = Color(0xFFEAECEF)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("HYBRID" to "MIX", "DOT_LED" to "LED", "SCOPE" to "OSC").forEach { (k, lbl) ->
                        val active = rackMode == k
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) Color(0xFFFF5500) else Color(0xFF23252C))
                                .border(1.4.dp, if (active) Color(0xFFFFD84D) else Color(0xFF454854), RoundedCornerShape(6.dp))
                                .clickable { rackMode = k }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.sp
                                ),
                                color = if (active) Color(0xFF111111) else Color(0xFFC8CCD6)
                            )
                        }
                    }
                }
            }

            // Crisp Studio CRT/LED Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A0B0D))
                    .border(1.8.dp, Color(0xFF2E313B), RoundedCornerShape(10.dp))
                    .padding(8.dp)
            ) {
                // Razor-sharp studio calibration grid
                val cols = 10
                val rows = 6
                val gridCol = Color(0xFF23262E)
                for (c in 1 until cols) {
                    val x = size.width * (c.toFloat() / cols)
                    drawLine(gridCol, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                }
                for (r in 1 until rows) {
                    val y = size.height * (r.toFloat() / rows)
                    drawLine(gridCol, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }
                // Center axis
                drawLine(Color(0xFF3A3F4B), Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), strokeWidth = 1.4f)

                // 1. Dot-Matrix LED Frequency Columns + Peak-Hold Dots
                if (rackMode == "HYBRID" || rackMode == "DOT_LED") {
                    val barCount = 20
                    val rowsLed = 14
                    val colW = size.width / barCount
                    val rowH = size.height / rowsLed
                    val bins = telemetry.fftBins
                    for (b in 0 until barCount) {
                        val mag = if (isPlaying) {
                            bins.getOrElse((b * bins.size) / barCount) { 0f }.coerceIn(0.04f, 1f)
                        } else 0.05f
                        val litRows = (mag * rowsLed).toInt().coerceIn(0, rowsLed)
                        val peakRow = (peakHold[b] * (rowsLed - 1)).toInt().coerceIn(0, rowsLed - 1)

                        for (r in 0 until rowsLed) {
                            val y = size.height - (r + 1) * rowH + rowH * 0.18f
                            val x = b * colW + colW * 0.16f
                            val w = colW * 0.68f
                            val h = rowH * 0.64f
                            val isLit = r < litRows
                            val isPeak = r == peakRow && isPlaying
                            val color = when {
                                isPeak -> Color(0xFFFFFFFF)
                                isLit && r >= rowsLed - 2 -> Color(0xFFFF3B30)
                                isLit && r >= rowsLed - 5 -> Color(0xFFFFD60A)
                                isLit -> Color(0xFFCCFF00)
                                else -> Color(0xFF191C22)
                            }
                            drawRect(color = color, topLeft = Offset(x, y), size = Size(w, h))
                        }
                    }
                }

                // 2. Crisp Phosphor Oscilloscope Trace
                if (rackMode == "HYBRID" || rackMode == "SCOPE") {
                    val wf = telemetry.waveform
                    val pts = wf.size.coerceAtLeast(16)
                    val path = Path()
                    val cy = size.height * 0.5f
                    val amp = size.height * (if (rackMode == "SCOPE") 0.42f else 0.28f)
                    for (i in 0 until pts) {
                        val x = size.width * (i.toFloat() / (pts - 1).coerceAtLeast(1))
                        val sample = if (isPlaying) {
                            wf.getOrElse(i) { 0f }
                        } else {
                            sin(i * 0.4f) * 0.06f
                        }
                        val y = (cy - sample * amp).coerceIn(4f, size.height - 4f)
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = Color(0xFFFF5500),
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Bottom Hardware Spec Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "BASS ${(telemetry.bassEnergy * 100).toInt()}% · MID ${(telemetry.midEnergy * 100).toInt()}% · HI ${(telemetry.trebleEnergy * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.5.sp
                    ),
                    color = Color(0xFFCCFF00)
                )
                Text(
                    text = if (telemetry.isClipping) "CLIP!" else "PEAK HOLD",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.5.sp
                    ),
                    color = if (telemetry.isClipping) Color(0xFFFF3B30) else Color(0xFF9EA5B5)
                )
            }
        }
    }
}

/**
 * Brutalist Kinetic Lyric Poster Mode:
 * Full-screen kinetic typography engine where the active lyric slams in at giant display scale,
 * alternating between stark inverse highlight blocks, underlined stamps, and crisp mono-spaced
 * pronunciation & translation strips.
 */
@Composable
fun KineticLyricPosterView(
    lines: List<LyricLine>,
    pronunciationLines: List<LyricLine>,
    activeIndex: Int,
    showPronunciation: Boolean,
    showTranslation: Boolean,
    bassEnergy: Float,
    onSeekMs: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val safeIdx = activeIndex.coerceIn(0, (lines.size - 1).coerceAtLeast(0))
    val currentLine = lines.getOrNull(safeIdx)
    val prevLine = lines.getOrNull(safeIdx - 1)
    val nextLine = lines.getOrNull(safeIdx + 1)
    val pronText = remember(safeIdx, pronunciationLines, currentLine) {
        if (currentLine == null) ""
        else pronunciationLines.getOrNull(safeIdx)?.text
            ?: pronunciationLines.firstOrNull { abs(it.timestampMs - currentLine.timestampMs) < 900L }?.text
            ?: ""
    }
    val bassScale by animateFloatAsState(
        targetValue = 1f + (bassEnergy * 0.045f).coerceIn(0f, 0.055f),
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessHigh),
        label = "kinetic_lyric_bass"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(end = 56.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Previous line faint ghost stamp
        if (prevLine != null) {
            Text(
                text = prevLine.text.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Bold
                ),
                color = tokens.palette.inkMuted.copy(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clickable { onSeekMs(prevLine.timestampMs) }
                    .padding(vertical = 4.dp)
            )
        } else {
            Spacer(Modifier.height(16.dp))
        }

        // Giant Animated Kinetic Hero Lyric Block
        AnimatedContent(
            targetState = safeIdx,
            transitionSpec = {
                (slideInVertically(spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium)) { it / 2 } +
                    scaleIn(spring(dampingRatio = 0.52f), initialScale = 0.90f) + fadeIn(tween(150))) togetherWith
                    (slideOutVertically(tween(140)) { -it / 3 } + fadeOut(tween(120)))
            },
            label = "kinetic_poster_line",
            modifier = Modifier.weight(1f)
        ) { idx ->
            val line = lines.getOrNull(idx)
            val isInverse = idx % 2 == 0
            val blockBg = if (isInverse) Color(0xFF111111) else Color(0xFFCCFF00)
            val blockInk = if (isInverse) Color(0xFFCCFF00) else Color(0xFF111111)
            val accentStripe = if (isInverse) Color(0xFFFF9DE2) else Color(0xFF111111)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = bassScale
                        scaleY = bassScale
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                if (line != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Stark Brutalist Inverse Poster Block
                        Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = 5.dp, y = 5.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(accentStripe)
                                    .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(blockBg)
                                    .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 16.dp, vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = line.text.uppercase(),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 27.sp,
                                        lineHeight = 32.sp,
                                        letterSpacing = (-0.5).sp
                                    ),
                                    color = blockInk
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.55f)
                                        .height(4.dp)
                                        .background(accentStripe)
                                )
                            }
                        }

                        // Crisp Mono Pronunciation Strip
                        if (showPronunciation && pronText.isNotBlank() && !pronText.equals(line.text, ignoreCase = true)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFFC7B8FF))
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = pronText,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFF111111)
                                )
                            }
                        }

                        // Translation Strip
                        if (showTranslation && line.translation.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFFFFD84D))
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = line.translation,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Next upcoming line preview pill
        if (nextLine != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.palette.surface)
                    .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                    .clickable { onSeekMs(nextLine.timestampMs) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "NEXT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink,
                        maxLines = 1,
                        softWrap = false
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = tokens.palette.ink,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = nextLine.text,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Spacer(Modifier.height(16.dp))
        }
    }
}
