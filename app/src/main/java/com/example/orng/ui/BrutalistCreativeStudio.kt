package com.example.orng.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.orng.data.ListeningEventEntity
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private data class PlacedSticker(
    val id: Long,
    val text: String,
    val bgColor: Color,
    val xFrac: Float,
    val yFrac: Float,
    val rotation: Float,
    val scale: Float = 1f,
    val isTape: Boolean = false
)

private data class RisoInkProfile(
    val id: String,
    val name: String,
    val inkTag: String,
    val primaryInk: Color,
    val secondaryInk: Color,
    val pattern: String // DOTS, LINES, GRID, XEROX, CLEAN
)

/**
 * Full Neo-Brutalist Creative & Social Export Studio (8 Aesthetic Labs):
 * 1) Receipt / Concert Ticket / Boarding Pass / VHS Label (PNG share export)
 * 2) Japanese Vinyl OBI Strip & Sleeve Studio (PNG export)
 * 3) Swiss Editorial Poster Studio (PNG export)
 * 4) Polaroid Zine Card Studio (PNG export)
 * 5) Sticker-Bombing Studio (20+ stamps, drag/pinch/rotate, undo)
 * 6) Risograph Print Lab (14-profile 2-column visual ink swatch grid + grain/offset sliders)
 * 7) Mixtape Side A / Side B Builder (C-45/C-60/C-90 + shell colors + liner notes)
 * 8) CD Jewel Case & Booklet Flip Studio
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrutalistCreativeStudioScreen(
    initialTool: String = "RECEIPT",
    tracks: List<TrackEntity>,
    currentTrack: TrackEntity?,
    listeningEvents: List<ListeningEventEntity>,
    onSaveMixtapePlaylist: (name: String, trackIds: List<String>) -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    var activeTool by remember(initialTool) { mutableStateOf(initialTool) }

    BackHandler(enabled = true) { onDismiss() }

    val topTracks = remember(tracks, listeningEvents) {
        val counts = listeningEvents.groupingBy { it.trackId }.eachCount()
        tracks.sortedByDescending { counts[it.id] ?: it.playCount }.take(10)
    }
    val heroTrack = currentTrack ?: topTracks.firstOrNull()

    val studioTabs = remember {
        listOf(
            Triple("RECEIPT", "RECEIPT", Color(0xFFCCFF00)),
            Triple("OBI", "VINYL OBI", Color(0xFFFF9DE2)),
            Triple("POSTER", "POSTER", Color(0xFFFFD84D)),
            Triple("POLAROID", "POLAROID", Color(0xFF7CD4FF)),
            Triple("STICKERS", "STICKERS", Color(0xFFC7B8FF)),
            Triple("RISO", "RISO LAB", Color(0xFF4BE3B0)),
            Triple("MIXTAPE", "SIDE A/B", Color(0xFFFF9F68)),
            Triple("CD_BOOKLET", "CD CASE", Color(0xFFE0E7FF))
        )
    }

    OrngBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .testTag("creative_studio_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Framed Header
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                OrngCard(containerColor = tokens.palette.surface) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NeoBrutalCircleButton(
                            onClick = onDismiss,
                            bgColor = Color(0xFFFF785A),
                            size = 40.dp,
                            modifier = Modifier.testTag("creative_studio_close")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close Studio", tint = Color(0xFF111111))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CREATIVE EXPORT LAB",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.ink
                            )
                            Text(
                                text = "8 Neo-Brutalist Print, Zine & Social Studios",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = tokens.palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 2x4 Grid Mode Switcher (Zero horizontal scroll, instant 1-tap switching!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                studioTabs.chunked(4).forEach { rowTabs ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowTabs.forEach { (key, label, accentCol) ->
                            val active = activeTool == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) accentCol else tokens.palette.surface)
                                    .border(
                                        width = if (active) 2.4.dp else 1.8.dp,
                                        color = if (active) Color(0xFF111111) else tokens.palette.borderColor,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .bouncyClick { activeTool = key }
                                    .padding(vertical = 8.dp)
                                    .testTag("studio_tab_${key.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.5.sp
                                    ),
                                    color = if (active) Color(0xFF111111) else tokens.palette.ink,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            when (activeTool) {
                "RECEIPT" -> ReceiptAndTicketGeneratorTab(
                    topTracks = topTracks,
                    totalEvents = listeningEvents.size,
                    onExportPng = { styleKey ->
                        val ok = shareBrutalExportPng(context, topTracks, styleKey)
                        onShowToast(if (ok) "Opening share sheet..." else "Unable to share image")
                    }
                )
                "OBI" -> VinylObiStudioTab(
                    tracks = tracks,
                    initialTrack = heroTrack,
                    onExportPng = { t, accentHex ->
                        val ok = shareGraphicCardPng(context, "VINYL OBI EDITION", t, accentHex)
                        onShowToast(if (ok) "Opening Vinyl OBI share sheet..." else "Unable to export")
                    }
                )
                "POSTER" -> SwissPosterStudioTab(
                    topTracks = topTracks,
                    heroTrack = heroTrack,
                    onExportPng = { t, accentHex ->
                        val ok = shareGraphicCardPng(context, "SWISS ZINE POSTER", t, accentHex)
                        onShowToast(if (ok) "Opening Swiss Poster share sheet..." else "Unable to export")
                    }
                )
                "POLAROID" -> PolaroidZineStudioTab(
                    tracks = tracks,
                    initialTrack = heroTrack,
                    onExportPng = { t, caption, accentHex ->
                        val ok = shareGraphicCardPng(context, caption.ifBlank { "POLAROID ZINE" }, t, accentHex)
                        onShowToast(if (ok) "Opening Polaroid share sheet..." else "Unable to export")
                    }
                )
                "STICKERS" -> StickerBombStudioTab(
                    tracks = tracks,
                    sampleTrack = heroTrack,
                    onShowToast = onShowToast
                )
                "RISO" -> RisographFilterStudioTab(
                    tracks = tracks,
                    initialTrack = heroTrack,
                    onShowToast = onShowToast
                )
                "CD_BOOKLET" -> CdBookletStudioTab(
                    tracks = tracks,
                    initialTrack = heroTrack,
                    onExportPng = { t ->
                        val ok = shareGraphicCardPng(context, "CD JEWEL EDITION", t, "#C7B8FF")
                        onShowToast(if (ok) "Opening CD Booklet share sheet..." else "Unable to export")
                    }
                )
                else -> MixtapeSideABBuilderTab(
                    tracks = tracks,
                    onSaveMixtape = { name, ids ->
                        onSaveMixtapePlaylist(name, ids)
                        onShowToast("Saved mixtape \"$name\" (${ids.size} tracks)")
                    }
                )
            }
        }
    }
}

@Composable
private fun ReceiptAndTicketGeneratorTab(
    topTracks: List<TrackEntity>,
    totalEvents: Int,
    onExportPng: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var printMode by remember { mutableStateOf("RECEIPT") } // RECEIPT, TICKET, BOARDING, VHS
    var paperTintIdx by remember { mutableIntStateOf(0) }
    val paperTints = remember {
        listOf(
            "THERMAL" to Color(0xFFFFFDF5),
            "ACID" to Color(0xFFEAFF99),
            "PINK" to Color(0xFFFFD6EC),
            "KRAFT" to Color(0xFFF0DFC8)
        )
    }
    val paperBg = paperTints[paperTintIdx].second
    val dateStr = remember { SimpleDateFormat("MMM dd, yyyy · HH:mm", Locale.US).format(Date()) }
    val totalMs = topTracks.sumOf { it.durationMs.coerceAtLeast(180_000L) }
    val totalMin = (totalMs / 60_000L).coerceAtLeast(1L)
    val headliner = topTracks.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NeoBrutalOptionPill(
                        label = "RECEIPT",
                        selected = printMode == "RECEIPT",
                        selectedColor = Color(0xFFCCFF00),
                        onClick = { printMode = "RECEIPT" },
                        modifier = Modifier.weight(1f)
                    )
                    NeoBrutalOptionPill(
                        label = "TICKET",
                        selected = printMode == "TICKET",
                        selectedColor = Color(0xFFFFD84D),
                        onClick = { printMode = "TICKET" },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NeoBrutalOptionPill(
                        label = "BOARDING PASS",
                        selected = printMode == "BOARDING",
                        selectedColor = Color(0xFF7CD4FF),
                        onClick = { printMode = "BOARDING" },
                        modifier = Modifier.weight(1f)
                    )
                    NeoBrutalOptionPill(
                        label = "VHS LABEL",
                        selected = printMode == "VHS",
                        selectedColor = Color(0xFFFF9DE2),
                        onClick = { printMode = "VHS" },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (printMode == "RECEIPT") {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    paperTints.forEachIndexed { idx, (lbl, col) ->
                        val active = idx == paperTintIdx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(col)
                                .border(if (active) 2.6.dp else 1.5.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                .clickable { paperTintIdx = idx }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = Color(0xFF111111))
                        }
                    }
                }
            }
        }

        item {
            when (printMode) {
                "RECEIPT" -> {
                    Column(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
                        Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                            val teeth = 28
                            val tw = size.width / teeth
                            val p = Path().apply {
                                moveTo(0f, size.height)
                                for (i in 0 until teeth) {
                                    lineTo(i * tw + tw * 0.5f, 0f)
                                    lineTo((i + 1) * tw, size.height)
                                }
                                close()
                            }
                            drawPath(p, paperBg)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(paperBg)
                                .border(2.2.dp, Color(0xFF111111))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "BOUNZE AUDIO MART",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.2.sp
                                ),
                                color = Color(0xFF111111),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "ORDER #BNZ-${(totalEvents + 409)} · $dateStr",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = Color(0xFF444444),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("----------------------------------------", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFF111111), maxLines = 1)
                            if (topTracks.isEmpty()) {
                                Text(
                                    text = "IMPORT MUSIC TO PRINT RECEIPT",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont),
                                    color = Color(0xFF111111),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)
                                )
                            } else {
                                topTracks.take(8).forEachIndexed { idx, t ->
                                    val durSec = (t.durationMs / 1000L).coerceAtLeast(1L)
                                    val priceStr = String.format(Locale.US, "$%d.%02d", durSec / 60, durSec % 60)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            text = "${(idx + 1).toString().padStart(2, '0')} ${t.title.uppercase()} - ${t.artist.uppercase()}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold),
                                            color = Color(0xFF111111),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                                        )
                                        Text(priceStr, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                    }
                                }
                            }
                            Text("----------------------------------------", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFF111111), maxLines = 1)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("ITEM COUNT:", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold), color = Color(0xFF111111))
                                Text("${topTracks.size} TRACKS", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("TOTAL RUNTIME:", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                Text("$totalMin MIN · LOSSLESS", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                            }
                            Canvas(modifier = Modifier.fillMaxWidth().height(40.dp).padding(top = 6.dp)) {
                                val bars = 46
                                val bw = size.width / bars
                                for (i in 0 until bars) {
                                    val v = (i * 17 + totalEvents * 3 + 5) % 5
                                    if (v != 0) {
                                        drawRect(Color(0xFF111111), Offset(i * bw, 0f), Size(bw * (if (v >= 3) 0.78f else 0.42f), size.height))
                                    }
                                }
                            }
                            Text("THANK YOU FOR LISTENING · BOUNZE HI-FI", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp), color = Color(0xFF444444), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        }
                        Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                            val teeth = 28
                            val tw = size.width / teeth
                            val p = Path().apply {
                                moveTo(0f, 0f)
                                for (i in 0 until teeth) {
                                    lineTo(i * tw + tw * 0.5f, size.height)
                                    lineTo((i + 1) * tw, 0f)
                                }
                                close()
                            }
                            drawPath(p, paperBg)
                        }
                    }
                }

                "TICKET" -> {
                    Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
                        Box(modifier = Modifier.matchParentSize().offset(x = 5.dp, y = 5.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF111111)))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFFFFD84D))
                                .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                OrngPillBadge(text = "ADMIT ONE // VIP", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                                Text("BPM ${headliner?.bpm ?: 120} · ${headliner?.codec ?: "FLAC"}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                GenerativeAlbumCover(track = headliner, size = 78.dp, cornerRadius = 10.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text((headliner?.artist ?: "BOUNZE LIVE").uppercase(), style = MaterialTheme.typography.headlineSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text("HEADLINER: ${headliner?.title ?: "TOP ROTATION SET"}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold), color = Color(0xFF222222), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
                                var x = 0f
                                while (x < size.width) {
                                    drawLine(Color(0xFF111111), Offset(x, size.height * 0.5f), Offset(x + 8.dp.toPx(), size.height * 0.5f), strokeWidth = 2.dp.toPx())
                                    x += 14.dp.toPx()
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("SETLIST", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFF333333))
                                    Text("${topTracks.size} SONGS · $totalMin MIN", style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                }
                                Box(
                                    modifier = Modifier
                                        .graphicsLayer { rotationZ = -7f }
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFFF6B81))
                                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("VERIFIED FAN", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                }
                            }
                        }
                    }
                }

                "BOARDING" -> {
                    // AUDIO BOARDING PASS
                    Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
                        Box(modifier = Modifier.matchParentSize().offset(x = 5.dp, y = 5.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF111111)))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFFF5F7FF))
                                .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().background(Color(0xFF7CD4FF)).padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("BOUNZE AIR · SOUND PASS", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                Text("FLT BNZ-24", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                            }
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text("FROM", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFF555555))
                                        Text("LOCAL", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                    }
                                    Text("✈", fontSize = 26.sp, color = Color(0xFF111111))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("TO", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFF555555))
                                        Text("HI-RES", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    GenerativeAlbumCover(track = headliner, size = 56.dp, cornerRadius = 8.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("PASSENGER TRACK", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp), color = Color(0xFF555555))
                                        Text((headliner?.title ?: "NO TRACK").uppercase(), style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(headliner?.artist ?: "Bounze Audio", style = MaterialTheme.typography.labelSmall, color = Color(0xFF333333), maxLines = 1)
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    OrngPillBadge(text = "GATE ${headliner?.bpm ?: 100}", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                                    OrngPillBadge(text = "CLASS ${headliner?.bitDepth ?: 24}-BIT", bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
                                    OrngPillBadge(text = "$totalMin MIN", bgColor = Color(0xFFFF9DE2), contentColor = Color(0xFF111111), useMono = true)
                                }
                            }
                        }
                    }
                }

                else -> {
                    // RETRO VHS RENTAL SPINE LABEL
                    Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
                        Box(modifier = Modifier.matchParentSize().offset(x = 5.dp, y = 5.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF111111)))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF18181E))
                                .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().height(12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(Color(0xFFFF4D6D), Color(0xFFFF9F1C), Color(0xFFFFD84D), Color(0xFFCCFF00), Color(0xFF00E5FF)).forEach { col ->
                                    Box(Modifier.weight(1f).fillMaxHeight().background(col))
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("VHS HI-FI STEREO · E-180", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFFCCFF00))
                                Text("BE KIND · REWIND", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFFFF9DE2))
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFFFDF5))
                                    .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(8.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = (headliner?.album?.ifBlank { headliner.title } ?: "BOUNZE ARCHIVE TAPE").uppercase(),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "RECORDED: $dateStr · ${topTracks.size} TRACKS · $totalMin MIN",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                    color = Color(0xFF333333)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            BrutalMechanicalButton(
                onClick = { onExportPng(printMode) },
                containerColor = Color(0xFFCCFF00),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("export_receipt_png_btn")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF111111))
                    Text(
                        text = "EXPORT & SHARE $printMode PNG",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111)
                    )
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/**
 * JAPANESE VINYL OBI STRIP & SLEEVE STUDIO
 */
@Composable
private fun VinylObiStudioTab(
    tracks: List<TrackEntity>,
    initialTrack: TrackEntity?,
    onExportPng: (TrackEntity?, String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var selectedTrack by remember(initialTrack) { mutableStateOf(initialTrack) }
    var obiColorIdx by remember { mutableIntStateOf(0) }
    val obiThemes = remember {
        listOf(
            Triple("TOKYO RED", Color(0xFFFF3B5C), "#FF3B5C"),
            Triple("ACID LIME", Color(0xFFCCFF00), "#CCFF00"),
            Triple("COBALT", Color(0xFF3B6CFF), "#3B6CFF"),
            Triple("MARIGOLD", Color(0xFFFFD84D), "#FFD84D"),
            Triple("BUBBLEGUM", Color(0xFFFF9DE2), "#FF9DE2"),
            Triple("OBSIDIAN", Color(0xFF16161C), "#16161C")
        )
    }
    val (_, obiBg, obiHex) = obiThemes[obiColorIdx]
    val obiInk = if (obiColorIdx == 5 || obiColorIdx == 2) Color.White else Color(0xFF111111)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            // Vinyl Sleeve + Peeking Black LP + Vertical OBI Strip
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(1.12f).padding(end = 6.dp, bottom = 6.dp), contentAlignment = Alignment.CenterStart) {
                // Peeking Vinyl Record on the Right
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight(0.88f)
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .background(Color(0xFF121216))
                        .border(2.6.dp, Color(0xFF111111), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        for (i in 1..6) {
                            drawCircle(Color.White.copy(alpha = 0.12f), size.minDimension * (0.24f + i * 0.04f), style = Stroke(1.5f))
                        }
                    }
                    Box(modifier = Modifier.size(64.dp).clip(CircleShape).background(obiBg).border(2.dp, Color.White, CircleShape))
                }

                // Square Sleeve with OBI Band
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.palette.surface)
                        .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                ) {
                    GenerativeAlbumCover(track = selectedTrack, size = 300.dp, cornerRadius = 10.dp, modifier = Modifier.fillMaxSize())
                    // Left Japanese-style OBI Strip
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(74.dp)
                            .background(obiBg)
                            .border(2.4.dp, Color(0xFF111111))
                            .padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("STEREO\n33⅓", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.sp, lineHeight = 10.sp), color = obiInk, textAlign = TextAlign.Center)
                        Text(
                            text = "限定盤\nHI-RES\n${selectedTrack?.codec ?: "FLAC"}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, lineHeight = 15.sp),
                            color = obiInk,
                            textAlign = TextAlign.Center
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("¥2,800", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = obiInk)
                            Text("BNZ-${(selectedTrack?.bpm ?: 120)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.sp), color = obiInk.copy(alpha = 0.85f))
                        }
                    }
                }
            }
        }

        item {
            Text("OBI STRIP COLOR", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                obiThemes.chunked(3).forEachIndexed { rIdx, row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEachIndexed { cIdx, (name, col, _) ->
                            val idx = rIdx * 3 + cIdx
                            val active = idx == obiColorIdx
                            val txtInk = if (idx == 5 || idx == 2) Color.White else Color(0xFF111111)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(col)
                                    .border(if (active) 3.dp else 1.8.dp, if (active) Color(0xFFCCFF00) else Color(0xFF111111), RoundedCornerShape(10.dp))
                                    .clickable { obiColorIdx = idx }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(name, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp), color = txtInk)
                            }
                        }
                    }
                }
            }
        }

        item {
            TrackGridPicker(tracks = tracks, selectedTrack = selectedTrack, onPick = { selectedTrack = it })
        }

        item {
            BrutalMechanicalButton(
                onClick = { onExportPng(selectedTrack, obiHex) },
                containerColor = Color(0xFFCCFF00),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF111111))
                    Text("EXPORT VINYL OBI PNG", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/**
 * SWISS EDITORIAL ZINE POSTER STUDIO
 */
@Composable
private fun SwissPosterStudioTab(
    topTracks: List<TrackEntity>,
    heroTrack: TrackEntity?,
    onExportPng: (TrackEntity?, String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var paletteIdx by remember { mutableIntStateOf(0) }
    val palettes = remember {
        listOf(
            Triple("SWISS RED", Color(0xFFFF3B30), "#FF3B30"),
            Triple("ACID ZINE", Color(0xFFCCFF00), "#CCFF00"),
            Triple("COBALT", Color(0xFF1D4ED8), "#1D4ED8"),
            Triple("PAPER", Color(0xFFFFFBF0), "#FFFBF0"),
            Triple("NOIR", Color(0xFF141418), "#141418")
        )
    }
    val (_, bgCol, hex) = palettes[paletteIdx]
    val fgCol = if (paletteIdx == 0 || paletteIdx == 2 || paletteIdx == 4) Color.White else Color(0xFF111111)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
                Box(modifier = Modifier.matchParentSize().offset(x = 5.dp, y = 5.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF111111)))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(bgCol)
                        .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("ISSUE NO. 01 // 2026", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = fgCol)
                        Text("✚  ✚", style = MaterialTheme.typography.labelSmall, color = fgCol)
                    }
                    Text(
                        text = (heroTrack?.artist ?: "BOUNZE SOUND").uppercase(),
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, lineHeight = 32.sp),
                        color = fgCol,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                        Box(modifier = Modifier.size(124.dp).clip(RoundedCornerShape(8.dp)).border(2.4.dp, fgCol, RoundedCornerShape(8.dp))) {
                            GenerativeAlbumCover(track = heroTrack, size = 124.dp, cornerRadius = 8.dp)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("ROTATION INDEX", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = fgCol.copy(alpha = 0.8f))
                            topTracks.take(5).forEachIndexed { idx, t ->
                                Text(
                                    text = "${idx + 1}. ${t.title}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = fgCol,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(2.dp).background(fgCol))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${heroTrack?.codec ?: "FLAC"} · ${heroTrack?.bitDepth ?: 24}-BIT", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = fgCol)
                        Text("${heroTrack?.bpm ?: 120} BPM", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = fgCol)
                    }
                }
            }
        }

        item {
            FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                palettes.forEachIndexed { idx, (name, col, _) ->
                    val txt = if (idx == 0 || idx == 2 || idx == 4) Color.White else Color(0xFF111111)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(col)
                            .border(if (idx == paletteIdx) 3.dp else 1.8.dp, if (idx == paletteIdx) Color(0xFFCCFF00) else Color(0xFF111111), RoundedCornerShape(10.dp))
                            .clickable { paletteIdx = idx }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(name, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = txt)
                    }
                }
            }
        }

        item {
            BrutalMechanicalButton(
                onClick = { onExportPng(heroTrack, hex) },
                containerColor = Color(0xFFFFD84D),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF111111))
                    Text("EXPORT SWISS POSTER PNG", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/**
 * POLAROID ZINE CARD STUDIO
 */
@Composable
private fun PolaroidZineStudioTab(
    tracks: List<TrackEntity>,
    initialTrack: TrackEntity?,
    onExportPng: (TrackEntity?, String, String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var selectedTrack by remember(initialTrack) { mutableStateOf(initialTrack) }
    var caption by remember(initialTrack) { mutableStateOf(initialTrack?.title ?: "Late night repeat.") }
    var frameIdx by remember { mutableIntStateOf(0) }
    val frames = remember {
        listOf(
            Triple("CREAM FILM", Color(0xFFFFFDF5), "#FFFDF5"),
            Triple("NOIR FILM", Color(0xFF18181E), "#18181E"),
            Triple("LILAC", Color(0xFFE5DAFF), "#E5DAFF"),
            Triple("MINT", Color(0xFFD5FBE8), "#D5FBE8"),
            Triple("SUNSHINE", Color(0xFFFFEE99), "#FFEE99")
        )
    }
    val (_, frameBg, frameHex) = frames[frameIdx]
    val frameInk = if (frameIdx == 1) Color.White else Color(0xFF111111)
    val today = remember { SimpleDateFormat("dd.MM.yy", Locale.US).format(Date()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.fillMaxWidth(0.86f).padding(top = 8.dp, end = 6.dp, bottom = 6.dp)) {
                    Box(modifier = Modifier.matchParentSize().offset(x = 6.dp, y = 6.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF111111)))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(frameBg)
                            .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(4.dp))
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(4.dp))
                        ) {
                            GenerativeAlbumCover(track = selectedTrack, size = 260.dp, cornerRadius = 4.dp, modifier = Modifier.fillMaxSize())
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = caption.ifBlank { selectedTrack?.title ?: "BOUNZE" },
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                color = frameInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(selectedTrack?.artist ?: "Artist", style = MaterialTheme.typography.labelSmall, color = frameInk.copy(alpha = 0.72f), maxLines = 1)
                                Text("$today · ${selectedTrack?.bpm ?: 120} BPM", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold), color = frameInk.copy(alpha = 0.72f))
                            }
                        }
                    }
                    // Angled Washi Tape on Top
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = (-10).dp)
                            .graphicsLayer { rotationZ = -4f }
                            .width(86.dp)
                            .height(22.dp)
                            .background(Color(0xDDCCFF00))
                            .border(1.6.dp, Color(0xFF111111))
                    )
                }
            }
        }

        item {
            OrngCard(containerColor = tokens.palette.surface) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("HANDWRITTEN CAPTION", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.palette.surface2)
                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        BasicTextField(
                            value = caption,
                            onValueChange = { caption = it.take(36) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.palette.ink, fontWeight = FontWeight.Bold),
                            cursorBrush = SolidColor(tokens.palette.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        frames.forEachIndexed { idx, (name, col, _) ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(col)
                                    .border(if (idx == frameIdx) 2.6.dp else 1.5.dp, if (idx == frameIdx) Color(0xFFCCFF00) else Color(0xFF111111), RoundedCornerShape(8.dp))
                                    .clickable { frameIdx = idx }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(name, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = if (idx == 1) Color.White else Color(0xFF111111))
                            }
                        }
                    }
                }
            }
        }

        item {
            TrackGridPicker(tracks = tracks, selectedTrack = selectedTrack, onPick = {
                selectedTrack = it
                caption = it.title
            })
        }

        item {
            BrutalMechanicalButton(
                onClick = { onExportPng(selectedTrack, caption, frameHex) },
                containerColor = Color(0xFF7CD4FF),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF111111))
                    Text("EXPORT POLAROID PNG", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/**
 * EXPANDED STICKER-BOMBING STUDIO (20+ Stamps + Undo + Cover Picker)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StickerBombStudioTab(
    tracks: List<TrackEntity>,
    sampleTrack: TrackEntity?,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var selectedTrack by remember(sampleTrack) { mutableStateOf(sampleTrack) }
    val placed = remember {
        mutableStateListOf(
            PlacedSticker(1L, "HEAVY ROTATION", Color(0xFFCCFF00), 0.14f, 0.12f, -9f),
            PlacedSticker(2L, "LOSSLESS ONLY", Color(0xFFFF9DE2), 0.48f, 0.72f, 6f)
        )
    }
    var customStamp by remember { mutableStateOf("") }

    val catalog = remember {
        listOf(
            Triple("HEAVY ROTATION", Color(0xFFCCFF00), false),
            Triple("NO SKIPS", Color(0xFFFFD84D), false),
            Triple("LOSSLESS ONLY", Color(0xFFFF9DE2), false),
            Triple("3AM VIBE", Color(0xFFC7B8FF), false),
            Triple("BASS CHECK", Color(0xFFFF6B57), false),
            Triple("MASKING TAPE", Color(0xFFEFE6C8), true),
            Triple("HI-RES 24/96", Color(0xFF8CFF9B), false),
            Triple("SIDE A MIX", Color(0xFF7CD4FF), false),
            Triple("CERTIFIED BOP", Color(0xFFFFE548), false),
            Triple("ANALOG SOUL", Color(0xFFFFB58A), false),
            Triple("LIMITED PRESS", Color(0xFFFF4D8D), false),
            Triple("PLAY LOUD!", Color(0xFFCCFF00), false),
            Triple("CAUTION: HEAT", Color(0xFFFFD84D), true),
            Triple("BOUNZE ARCHIVE", Color(0xFF4BE3B0), false),
            Triple("STEREO HI-FI", Color(0xFFD8B4FE), false),
            Triple("VINYL RIP", Color(0xFF93C5FD), false),
            Triple("BOOTLEG ED.", Color(0xFFFDA4AF), false),
            Triple("PURE AUDIO", Color(0xFFA8F5D4), false)
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "DRAG, PINCH & ROTATE STICKERS ON YOUR COVER",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.inkMuted
            )
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.palette.surface)
                    .border(2.8.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
            ) {
                GenerativeAlbumCover(
                    track = selectedTrack,
                    size = 320.dp,
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxSize()
                )
                placed.forEachIndexed { idx, st ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(st.id) {
                                detectTransformGestures { _, pan, zoom, rot ->
                                    val cur = placed.getOrNull(idx) ?: return@detectTransformGestures
                                    placed[idx] = cur.copy(
                                        xFrac = (cur.xFrac + pan.x / size.width.coerceAtLeast(1)).coerceIn(0.02f, 0.78f),
                                        yFrac = (cur.yFrac + pan.y / size.height.coerceAtLeast(1)).coerceIn(0.02f, 0.84f),
                                        rotation = cur.rotation + rot,
                                        scale = (cur.scale * zoom).coerceIn(0.65f, 1.85f)
                                    )
                                }
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset((st.xFrac * 240.dp.toPx()).roundToInt(), (st.yFrac * 240.dp.toPx()).roundToInt())
                                }
                                .graphicsLayer {
                                    rotationZ = st.rotation
                                    scaleX = st.scale
                                    scaleY = st.scale
                                }
                                .clip(RoundedCornerShape(if (st.isTape) 2.dp else 8.dp))
                                .background(if (st.isTape) st.bgColor.copy(alpha = 0.88f) else st.bgColor)
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(if (st.isTape) 2.dp else 8.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = st.text,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111)
                            )
                        }
                    }
                }
            }
        }
        item {
            OrngCard(containerColor = tokens.palette.surface) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("STAMP & TAPE VAULT (${catalog.size})", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NeoBrutalOptionPill(
                                label = "UNDO",
                                selected = false,
                                onClick = { if (placed.isNotEmpty()) placed.removeAt(placed.lastIndex) }
                            )
                            NeoBrutalOptionPill(
                                label = "CLEAR",
                                selected = false,
                                onClick = { placed.clear() }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        catalog.forEach { (lbl, col, tape) ->
                            NeoBrutalOptionPill(
                                label = "+ $lbl",
                                selected = false,
                                selectedColor = col,
                                onClick = {
                                    placed.add(
                                        PlacedSticker(
                                            id = System.currentTimeMillis() + placed.size,
                                            text = lbl,
                                            bgColor = col,
                                            xFrac = (0.12f + (placed.size % 4) * 0.14f),
                                            yFrac = (0.18f + (placed.size % 3) * 0.22f),
                                            rotation = listOf(-12f, -5f, 7f, 11f)[placed.size % 4],
                                            isTape = tape
                                        )
                                    )
                                }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.palette.surface2)
                                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            if (customStamp.isEmpty()) {
                                Text("Custom stamp text...", style = MaterialTheme.typography.bodySmall, color = tokens.palette.inkMuted)
                            }
                            BasicTextField(
                                value = customStamp,
                                onValueChange = { customStamp = it.take(20) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(color = tokens.palette.ink, fontWeight = FontWeight.Bold),
                                cursorBrush = SolidColor(tokens.palette.accent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        NeoBrutalOptionPill(
                            label = "STAMP",
                            selected = true,
                            selectedColor = Color(0xFFCCFF00),
                            onClick = {
                                if (customStamp.isNotBlank()) {
                                    placed.add(
                                        PlacedSticker(
                                            id = System.currentTimeMillis(),
                                            text = customStamp.trim().uppercase(),
                                            bgColor = Color(0xFFFFD84D),
                                            xFrac = 0.25f,
                                            yFrac = 0.45f,
                                            rotation = -6f
                                        )
                                    )
                                    customStamp = ""
                                }
                            }
                        )
                    }
                    BrutalMechanicalButton(
                        onClick = { onShowToast("Sticker-bombed cover saved (${placed.size} stamps applied)") },
                        containerColor = Color(0xFFCCFF00),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text(
                            "SAVE STICKER-BOMBED COVER",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111)
                        )
                    }
                }
            }
        }
        item {
            TrackGridPicker(tracks = tracks, selectedTrack = selectedTrack, onPick = { selectedTrack = it })
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/**
 * UX-FRIENDLY RISOGRAPH PRINT LAB
 * - NO left/right horizontal scrolling chooser!
 * - Visual 2-column Ink Swatch Grid (14 profiles) showing exact dual-ink color circles
 * - Live Halftone Grain & Ink Misregistration Offset sliders
 * - 4-column Cover Grid Picker
 */
@Composable
private fun RisographFilterStudioTab(
    tracks: List<TrackEntity>,
    initialTrack: TrackEntity?,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var selectedTrack by remember(initialTrack) { mutableStateOf(initialTrack) }
    var activeProfileId by remember { mutableStateOf("FLUORO_PINK_COBALT") }
    var grainIntensity by remember { mutableFloatStateOf(0.55f) }
    var misregOffsetDp by remember { mutableFloatStateOf(6f) }

    val profiles = remember {
        listOf(
            RisoInkProfile("ORIGINAL", "Original Print", "RAW", Color(0xFFFFFFFF), Color(0xFF111111), "CLEAN"),
            RisoInkProfile("FLUORO_PINK_COBALT", "Fluoro Pink + Cobalt", "2-TONE", Color(0xFFFF2E93), Color(0xFF2B3BFF), "DOTS"),
            RisoInkProfile("ACID_INDIGO", "Acid Lime + Indigo", "2-TONE", Color(0xFFCCFF00), Color(0xFF312E81), "DOTS"),
            RisoInkProfile("VERMILION_TEAL", "Vermilion + Teal", "2-TONE", Color(0xFFFF4D2D), Color(0xFF00B4A6), "DOTS"),
            RisoInkProfile("MARIGOLD_VIOLET", "Marigold + Violet", "2-TONE", Color(0xFFFFC300), Color(0xFF7C3AED), "DOTS"),
            RisoInkProfile("MATCHA_PLUM", "Matcha + Plum", "2-TONE", Color(0xFF8BE28B), Color(0xFF581C87), "DOTS"),
            RisoInkProfile("CYAN_MAGENTA", "Cyber Cyan + Magenta", "CMYK", Color(0xFF00E5FF), Color(0xFFFF00A8), "GRID"),
            RisoInkProfile("CRIMSON_GOLD", "Crimson + Gold", "ZINE", Color(0xFFDC2626), Color(0xFFFACC15), "DOTS"),
            RisoInkProfile("NEWSPAPER", "Newspaper Halftone", "NEWS", Color(0xFFF5E9D3), Color(0xFF111111), "DOTS"),
            RisoInkProfile("XEROX_PUNK", "Xerox Punk Copy", "COPY", Color(0xFF111111), Color(0xFFFFFFFF), "XEROX"),
            RisoInkProfile("BLUEPRINT", "Cyanotype Blueprint", "GRID", Color(0xFF0028CC), Color(0xFFFFFFFF), "GRID"),
            RisoInkProfile("SCANLINE_CRT", "CRT Phosphor Mint", "SCAN", Color(0xFF064E3B), Color(0xFF4BE3B0), "LINES"),
            RisoInkProfile("SUNSET_CORAL", "Sunset Coral + Navy", "2-TONE", Color(0xFFFF785A), Color(0xFF1E3A8A), "DOTS"),
            RisoInkProfile("ULTRAVIOLET", "Ultraviolet + Lime", "NEON", Color(0xFF9333EA), Color(0xFFCCFF00), "LINES")
        )
    }
    val active = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.first()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .border(2.8.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
            ) {
                GenerativeAlbumCover(
                    track = selectedTrack,
                    size = 320.dp,
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxSize()
                )
                if (active.pattern != "CLEAN") {
                    Box(modifier = Modifier.fillMaxSize().background(active.primaryInk.copy(alpha = 0.36f)))
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val offPx = misregOffsetDp.dp.toPx()
                        drawRect(active.secondaryInk.copy(alpha = 0.24f), topLeft = Offset(offPx, offPx), size = size)
                        when (active.pattern) {
                            "DOTS" -> {
                                val step = (12f - grainIntensity * 5f).coerceIn(5f, 12f).dp.toPx()
                                val rad = (1.1f + grainIntensity * 1.4f).dp.toPx()
                                var y = 0f
                                var row = 0
                                while (y < size.height) {
                                    var x = if (row % 2 == 0) 0f else step * 0.5f
                                    while (x < size.width) {
                                        drawCircle(Color(0xFF111111).copy(alpha = 0.16f + grainIntensity * 0.22f), radius = rad, center = Offset(x, y))
                                        x += step
                                    }
                                    y += step
                                    row++
                                }
                            }
                            "GRID" -> {
                                val step = (26f - grainIntensity * 10f).coerceIn(12f, 26f).dp.toPx()
                                var x = 0f
                                while (x < size.width) {
                                    drawLine(active.secondaryInk.copy(alpha = 0.42f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.4f)
                                    x += step
                                }
                                var y = 0f
                                while (y < size.height) {
                                    drawLine(active.secondaryInk.copy(alpha = 0.42f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.4f)
                                    y += step
                                }
                            }
                            "LINES", "XEROX" -> {
                                val step = (6f - grainIntensity * 2.5f).coerceIn(3f, 6f).dp.toPx()
                                var y = 0f
                                while (y < size.height) {
                                    drawLine(active.secondaryInk.copy(alpha = 0.22f + grainIntensity * 0.22f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.4f)
                                    y += step
                                }
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF111111))
                        .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${active.name.uppercase()} · GRAIN ${(grainIntensity * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                        color = Color(0xFFCCFF00)
                    )
                }
            }
        }

        // Tactile Grain & Misregistration Sliders
        item {
            OrngCard(containerColor = tokens.palette.surface) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("HALFTONE GRAIN", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                        Text("${(grainIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.accent)
                    }
                    Slider(
                        value = grainIntensity,
                        onValueChange = { grainIntensity = it },
                        colors = SliderDefaults.colors(thumbColor = Color(0xFFCCFF00), activeTrackColor = Color(0xFF111111))
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("INK MISREGISTRATION OFFSET", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                        Text("${misregOffsetDp.toInt()} DP", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.accent)
                    }
                    Slider(
                        value = misregOffsetDp,
                        onValueChange = { misregOffsetDp = it },
                        valueRange = 0f..14f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFFFF9DE2), activeTrackColor = Color(0xFF111111))
                    )
                }
            }
        }

        // 2-Column Visual Riso Ink Swatch Grid (Zero Left/Right Horizontal Scrolling!)
        item {
            Text(
                text = "RISOGRAPH INK SWATCHES (${profiles.size})",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.inkMuted
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                profiles.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { profile ->
                            val isSelected = profile.id == activeProfileId
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) Color(0xFFCCFF00) else tokens.palette.surface)
                                    .border(
                                        width = if (isSelected) 2.6.dp else 1.8.dp,
                                        color = if (isSelected) Color(0xFF111111) else tokens.palette.borderColor,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .bouncyClick { activeProfileId = profile.id }
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Overlapping Dual-Ink Swatch Circles
                                    Box(modifier = Modifier.width(34.dp).height(22.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(profile.primaryInk)
                                                .border(1.6.dp, Color(0xFF111111), CircleShape)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .offset(x = 12.dp)
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(profile.secondaryInk)
                                                .border(1.6.dp, Color(0xFF111111), CircleShape)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = profile.name,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                            color = if (isSelected) Color(0xFF111111) else tokens.palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = profile.inkTag,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.5.sp),
                                            color = if (isSelected) Color(0xFF282433) else tokens.palette.inkMuted
                                        )
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            TrackGridPicker(tracks = tracks, selectedTrack = selectedTrack, onPick = { selectedTrack = it })
        }

        item {
            BrutalMechanicalButton(
                onClick = { onShowToast("Applied ${active.name} print profile (non-destructive)") },
                containerColor = Color(0xFFFFD84D),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(
                    "APPLY TO SHARE CARDS & PLAYLIST COVER",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111)
                )
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/**
 * CD JEWEL CASE & LINER NOTES FLIP STUDIO
 */
@Composable
private fun CdBookletStudioTab(
    tracks: List<TrackEntity>,
    initialTrack: TrackEntity?,
    onExportPng: (TrackEntity?) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var selectedTrack by remember(initialTrack) { mutableStateOf(initialTrack) }
    var showBackCover by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            // Acrylic Jewel Case Frame with Left Plastic Spine Hinge
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(1.06f).padding(end = 5.dp, bottom = 5.dp)) {
                Box(modifier = Modifier.matchParentSize().offset(x = 5.dp, y = 5.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF111111)))
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.palette.surface)
                        .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                ) {
                    // Left Acrylic Spine with Ribbed Grip
                    Column(
                        modifier = Modifier
                            .width(28.dp)
                            .fillMaxHeight()
                            .background(Color(0xFFE5E7EB))
                            .border(2.dp, Color(0xFF111111)),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        repeat(10) {
                            Box(Modifier.width(16.dp).height(2.4.dp).background(Color(0xFF111111).copy(alpha = 0.45f)))
                        }
                    }

                    // Front Cover OR Back Tracklist
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { showBackCover = !showBackCover }
                    ) {
                        if (!showBackCover) {
                            GenerativeAlbumCover(track = selectedTrack, size = 300.dp, cornerRadius = 4.dp, modifier = Modifier.fillMaxSize())
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFCCFF00))
                                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("COMPACT DISC", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = Color(0xFF111111))
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF16161C))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("BACK INSERT · TRACKLIST", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFFCCFF00))
                                    Text((selectedTrack?.album?.ifBlank { selectedTrack?.title } ?: "ALBUM").uppercase(), style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    tracks.take(7).forEachIndexed { i, t ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${i + 1}. ${t.title}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.88f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Text(formatDurationMs(t.durationMs), style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFFFFD84D))
                                        }
                                    }
                                }
                                Text("DIGITAL AUDIO · ${selectedTrack?.codec ?: "FLAC"} ${selectedTrack?.bitDepth ?: 24}-BIT", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp), color = Color.White.copy(alpha = 0.65f))
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BrutalMechanicalButton(
                    onClick = { showBackCover = !showBackCover },
                    containerColor = Color(0xFFFFD84D),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        Text(if (showBackCover) "VIEW FRONT" else "FLIP TO BACK", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                    }
                }
                BrutalMechanicalButton(
                    onClick = { onExportPng(selectedTrack) },
                    containerColor = Color(0xFFCCFF00),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        Text("EXPORT PNG", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                    }
                }
            }
        }

        item {
            TrackGridPicker(tracks = tracks, selectedTrack = selectedTrack, onPick = { selectedTrack = it })
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun MixtapeSideABBuilderTab(
    tracks: List<TrackEntity>,
    onSaveMixtape: (String, List<String>) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var tapeName by remember { mutableStateOf("NIGHT DRIVE VOL. 1") }
    var linerNotes by remember { mutableStateOf("Recorded on CrO2 tape · Side A for dusk, Side B for 2AM.") }
    var tapeLengthMin by remember { mutableIntStateOf(45) } // 45, 60, 90
    var shellIdx by remember { mutableIntStateOf(0) }
    val shells = remember {
        listOf(
            "CREAM" to Color(0xFFFFF8E8),
            "ACID" to Color(0xFFEAFF99),
            "LILAC" to Color(0xFFE5DAFF),
            "PINK" to Color(0xFFFFD6EC),
            "CYAN" to Color(0xFFCFF4FF)
        )
    }

    val half = (tracks.size / 2).coerceAtLeast(1)
    val sideA = remember(tracks) { mutableStateListOf<TrackEntity>().apply { addAll(tracks.take(half.coerceAtMost(8))) } }
    val sideB = remember(tracks) { mutableStateListOf<TrackEntity>().apply { addAll(tracks.drop(half.coerceAtMost(8)).take(8)) } }

    val sideLimitMs = (tapeLengthMin * 60_000L) / 2L
    val durA = sideA.sumOf { it.durationMs.coerceAtLeast(180_000L) }
    val durB = sideB.sumOf { it.durationMs.coerceAtLeast(180_000L) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OrngCard(containerColor = shells[shellIdx].second) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("MIXTAPE J-CARD · C-$tapeLengthMin", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(45, 60, 90).forEach { len ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (tapeLengthMin == len) Color(0xFF111111) else Color.White)
                                        .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                                        .clickable { tapeLengthMin = len }
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text("C-$len", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = if (tapeLengthMin == len) Color(0xFFCCFF00) else Color(0xFF111111))
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        shells.forEachIndexed { idx, (lbl, col) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(col)
                                    .border(if (idx == shellIdx) 2.4.dp else 1.2.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                                    .clickable { shellIdx = idx }
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lbl, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp), color = Color(0xFF111111))
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        BasicTextField(
                            value = tapeName,
                            onValueChange = { tapeName = it.take(36) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, color = Color(0xFF111111)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        BasicTextField(
                            value = linerNotes,
                            onValueChange = { linerNotes = it.take(140) },
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = tokens.monoFont, color = Color(0xFF222222)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        listOf(
            Triple("SIDE A", sideA, durA to Color(0xFFCCFF00)),
            Triple("SIDE B", sideB, durB to Color(0xFFFF9DE2))
        ).forEach { (sideLabel, sideList, pair) ->
            val (dur, badgeCol) = pair
            val overLimit = dur > sideLimitMs
            item {
                OrngCard(containerColor = tokens.palette.surface) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OrngPillBadge(text = "$sideLabel · ${sideList.size} TRACKS", bgColor = badgeCol, contentColor = Color(0xFF111111), useMono = true)
                            Text(
                                text = "${formatDurationMs(dur)} / ${formatDurationMs(sideLimitMs)} ${if (overLimit) "OVER" else "OK"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = if (overLimit) Color(0xFFFF3B30) else tokens.palette.ink
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (dur.toFloat() / sideLimitMs.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                            color = if (overLimit) Color(0xFFFF3B30) else badgeCol,
                            trackColor = tokens.palette.surface2
                        )
                        sideList.forEachIndexed { idx, t ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tokens.palette.surface2)
                                    .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${sideLabel.last()}${(idx + 1).toString().padStart(2, '0')}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = tokens.palette.accent
                                )
                                Text(
                                    text = t.title,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(tokens.palette.surface)
                                        .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(6.dp))
                                        .clickable {
                                            if (sideLabel == "SIDE A") {
                                                sideA.remove(t); sideB.add(t)
                                            } else {
                                                sideB.remove(t); sideA.add(t)
                                            }
                                        }
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap side", tint = tokens.palette.ink, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            BrutalMechanicalButton(
                onClick = {
                    val allIds = (sideA + sideB).map { it.id }
                    if (allIds.isNotEmpty()) {
                        onSaveMixtape(tapeName.ifBlank { "MIXTAPE A/B" }, allIds)
                    }
                },
                containerColor = Color(0xFFCCFF00),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(
                    "SAVE MIXTAPE SIDE A/B TO PLAYLISTS",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111)
                )
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/**
 * Clean 4-Column Track Cover Grid Picker (replaces horizontal LazyRow scrolling)
 */
@Composable
private fun TrackGridPicker(
    tracks: List<TrackEntity>,
    selectedTrack: TrackEntity?,
    onPick: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    if (tracks.size <= 1) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "PICK SOURCE COVER",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
            color = tokens.palette.inkMuted
        )
        tracks.take(8).chunked(4).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { t ->
                    val isSel = selectedTrack?.id == t.id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (isSel) 3.dp else 1.5.dp,
                                color = if (isSel) Color(0xFFCCFF00) else tokens.palette.borderColor,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onPick(t) }
                    ) {
                        GenerativeAlbumCover(track = t, size = 80.dp, cornerRadius = 10.dp, modifier = Modifier.fillMaxSize())
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private fun shareBrutalExportPng(
    context: Context,
    tracks: List<TrackEntity>,
    mode: String
): Boolean = runCatching {
    val isCompact = mode != "RECEIPT"
    val w = 900
    val h = if (isCompact) 560 else 1240
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    val bgHex = when (mode) {
        "TICKET" -> "#FFD84D"
        "BOARDING" -> "#7CD4FF"
        "VHS" -> "#18181E"
        else -> "#FFFDF5"
    }
    val fgHex = if (mode == "VHS") "#CCFF00" else "#111111"
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor(bgHex) }
    val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor(fgHex)
        style = Paint.Style.STROKE
        strokeWidth = 10f
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor(fgHex)
        textSize = 46f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor(if (mode == "VHS") "#FFFFFF" else "#111111")
        textSize = 26f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
    c.drawRect(18f, 18f, w - 18f, h - 18f, inkPaint)

    if (isCompact) {
        val top = tracks.firstOrNull()
        val header = when (mode) {
            "BOARDING" -> "BOUNZE AIR · SOUND PASS"
            "VHS" -> "VHS HI-FI STEREO · E-180"
            else -> "BOUNZE LIVE · ADMIT ONE"
        }
        c.drawText(header, 54f, 108f, titlePaint)
        c.drawText("ARTIST:   ${(top?.artist ?: "TOP ROTATION").uppercase().take(28)}", 54f, 195f, bodyPaint)
        c.drawText("TRACK:    ${(top?.title ?: "HI-RES SET").uppercase().take(28)}", 54f, 248f, bodyPaint)
        c.drawText("SETLIST:  ${tracks.size} TRACKS · LOSSLESS VERIFIED", 54f, 324f, bodyPaint)
        c.drawText("STUDIO:   BOUNZE CREATIVE EXPORT LAB", 54f, 420f, bodyPaint)
    } else {
        c.drawText("BOUNZE AUDIO MART", 190f, 108f, titlePaint)
        var y = 185f
        tracks.take(10).forEachIndexed { idx, t ->
            val sec = (t.durationMs / 1000L).coerceAtLeast(1L)
            val price = String.format(Locale.US, "$%d.%02d", sec / 60, sec % 60)
            c.drawText("${(idx + 1).toString().padStart(2, '0')} ${t.title.uppercase().take(24)}", 56f, y, bodyPaint)
            c.drawText(price, w - 165f, y, bodyPaint)
            y += 66f
        }
        val totalMin = (tracks.sumOf { it.durationMs.coerceAtLeast(180_000L) } / 60_000L).coerceAtLeast(1L)
        c.drawText("TOTAL: ${tracks.size} TRACKS · $totalMin MIN", 56f, h - 180f, titlePaint.apply { textSize = 34f })
        val barPaint = Paint().apply { color = android.graphics.Color.parseColor("#111111") }
        for (i in 0 until 52) {
            if ((i * 7 + 3) % 4 != 0) {
                c.drawRect(60f + i * 15f, h - 135f, 60f + i * 15f + 9f, h - 55f, barPaint)
            }
        }
    }

    val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(outDir, "bounze_${mode.lowercase()}.png")
    FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 96, it) }
    bmp.recycle()

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Bounze Export"))
    true
}.getOrDefault(false)

private fun shareGraphicCardPng(
    context: Context,
    label: String,
    track: TrackEntity?,
    bgHex: String
): Boolean = runCatching {
    val w = 900
    val h = 1100
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    val isDarkBg = bgHex.equals("#141418", true) || bgHex.equals("#16161C", true) || bgHex.equals("#18181E", true) || bgHex.equals("#1D4ED8", true) || bgHex.equals("#3B6CFF", true) || bgHex.equals("#FF3B30", true) || bgHex.equals("#FF3B5C", true)
    val fgHex = if (isDarkBg) "#FFFFFF" else "#111111"

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor(bgHex) }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#111111")
        style = Paint.Style.STROKE
        strokeWidth = 14f
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor(fgHex)
        textSize = 52f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor(fgHex)
        textSize = 30f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }

    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
    c.drawRect(24f, 24f, w - 24f, h - 24f, borderPaint)
    c.drawText(label.uppercase().take(24), 64f, 120f, titlePaint)
    c.drawText((track?.title ?: "BOUNZE AUDIO").uppercase().take(26), 64f, 230f, bodyPaint)
    c.drawText((track?.artist ?: "HI-RES EDITION").uppercase().take(26), 64f, 290f, bodyPaint)
    c.drawText("${track?.codec ?: "FLAC"} · ${track?.bitDepth ?: 24}-BIT · ${track?.bpm ?: 120} BPM", 64f, h - 110f, bodyPaint)

    val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(outDir, "bounze_graphic_card.png")
    FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 96, it) }
    bmp.recycle()

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Bounze Art"))
    true
}.getOrDefault(false)
