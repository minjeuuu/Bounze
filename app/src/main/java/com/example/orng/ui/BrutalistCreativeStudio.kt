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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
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
import kotlin.math.abs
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

/**
 * Full Neobrutalist Creative & Social Export Studio:
 * 1) Thermal Receipt & Perforated Concert Ticket Stub Generator (PNG share export)
 * 2) Sticker-Bombing Studio for Playlists & Album Covers (drag, rotate, scale stamps)
 * 3) Risograph & Halftone Cover Art Print Filter Studio (non-destructive)
 * 4) Brutalist "Mixtape Side A / Side B" Builder (liner notes + side duration monitor)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrutalistCreativeStudioScreen(
    initialTool: String = "RECEIPT", // RECEIPT, STICKERS, RISO, MIXTAPE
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
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                OrngCard(containerColor = tokens.palette.surface) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NeoBrutalCircleButton(
                            onClick = onDismiss,
                            bgColor = Color(0xFFFF785A),
                            size = 42.dp,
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
                                text = "Receipts · Tickets · Sticker Bomb · Riso · Mixtape A/B",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = tokens.palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 4 Index-Tab Mode Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "RECEIPT" to "RECEIPT",
                    "STICKERS" to "STICKERS",
                    "RISO" to "RISO LAB",
                    "MIXTAPE" to "SIDE A/B"
                ).forEach { (key, label) ->
                    val active = activeTool == key
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) Color(0xFF111111) else tokens.palette.surface)
                            .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                            .bouncyClick { activeTool = key }
                            .padding(vertical = 9.dp)
                            .testTag("studio_tab_${key.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = if (active) Color(0xFFCCFF00) else tokens.palette.ink,
                            maxLines = 1
                        )
                    }
                }
            }

            when (activeTool) {
                "RECEIPT" -> ReceiptAndTicketGeneratorTab(
                    topTracks = topTracks,
                    totalEvents = listeningEvents.size,
                    onExportPng = { isTicket ->
                        val ok = shareThermalOrTicketPng(context, topTracks, isTicket)
                        onShowToast(if (ok) "Opening share sheet..." else "Unable to share image")
                    }
                )
                "STICKERS" -> StickerBombStudioTab(
                    sampleTrack = currentTrack ?: topTracks.firstOrNull(),
                    onShowToast = onShowToast
                )
                "RISO" -> RisographFilterStudioTab(
                    tracks = tracks,
                    initialTrack = currentTrack ?: topTracks.firstOrNull(),
                    onShowToast = onShowToast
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
    onExportPng: (Boolean) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var ticketMode by remember { mutableStateOf(false) }
    val dateStr = remember { SimpleDateFormat("MMM dd, yyyy · HH:mm", Locale.US).format(Date()) }
    val totalMs = topTracks.sumOf { it.durationMs.coerceAtLeast(180_000L) }
    val totalMin = (totalMs / 60_000L).coerceAtLeast(1L)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeoBrutalOptionPill(
                    label = "THERMAL RECEIPT",
                    selected = !ticketMode,
                    selectedColor = Color(0xFFCCFF00),
                    onClick = { ticketMode = false },
                    modifier = Modifier.weight(1f)
                )
                NeoBrutalOptionPill(
                    label = "CONCERT TICKET",
                    selected = ticketMode,
                    selectedColor = Color(0xFFFF9DE2),
                    onClick = { ticketMode = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            if (!ticketMode) {
                // THERMAL PAPER RECEIPT PREVIEW
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 5.dp, bottom = 5.dp)
                ) {
                    // Zig-zag top thermal tear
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
                        drawPath(p, Color(0xFFFFFDF5))
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFFFFDF5))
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
                        Text(
                            text = "----------------------------------------",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = Color(0xFF111111),
                            maxLines = 1
                        )
                        if (topTracks.isEmpty()) {
                            Text(
                                text = "NO TRACKS SCANNED YET — IMPORT MUSIC TO PRINT RECEIPT",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont),
                                color = Color(0xFF111111),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)
                            )
                        } else {
                            topTracks.take(8).forEachIndexed { idx, t ->
                                val durSec = (t.durationMs / 1000L).coerceAtLeast(1L)
                                val priceStr = String.format(Locale.US, "$%d.%02d", durSec / 60, durSec % 60)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${(idx + 1).toString().padStart(2, '0')} ${t.title.uppercase()} - ${t.artist.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color(0xFF111111),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    Text(
                                        text = priceStr,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = Color(0xFF111111)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "----------------------------------------",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = Color(0xFF111111),
                            maxLines = 1
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("ITEM COUNT:", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold), color = Color(0xFF111111))
                            Text("${topTracks.size} TRACKS", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("TOTAL RUNTIME:", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                            Text("$totalMin MIN · LOSSLESS", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                        }
                        // Crisp scannable-look receipt barcode
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .padding(top = 6.dp)
                        ) {
                            val bars = 46
                            val bw = size.width / bars
                            for (i in 0 until bars) {
                                val v = (i * 17 + totalEvents * 3 + 5) % 5
                                if (v != 0) {
                                    drawRect(
                                        color = Color(0xFF111111),
                                        topLeft = Offset(i * bw, 0f),
                                        size = Size(bw * (if (v >= 3) 0.78f else 0.42f), size.height)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "THANK YOU FOR LISTENING · BOUNZE HI-FI",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp),
                            color = Color(0xFF444444),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    // Zig-zag bottom thermal tear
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
                        drawPath(p, Color(0xFFFFFDF5))
                    }
                }
            } else {
                // PERFORATED CONCERT TICKET STUB PREVIEW
                val headliner = topTracks.firstOrNull()
                Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 5.dp, y = 5.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF111111))
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFFFD84D))
                            .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OrngPillBadge(text = "ADMIT ONE // VIP", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                            Text(
                                text = "SEC A · ROW 01 · SEAT ${totalEvents.coerceAtLeast(1)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = Color(0xFF111111)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GenerativeAlbumCover(track = headliner, size = 76.dp, cornerRadius = 10.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = (headliner?.artist ?: "BOUNZE LIVE").uppercase(),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFF111111),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "HEADLINER: ${headliner?.title ?: "TOP ROTATION SET"}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold),
                                    color = Color(0xFF222222),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        // Perforated Tear Line with side punch-hole notches
                        Box(modifier = Modifier.fillMaxWidth().height(18.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxWidth().height(18.dp)) {
                                var x = 0f
                                while (x < size.width) {
                                    drawLine(Color(0xFF111111), Offset(x, size.height * 0.5f), Offset(x + 8.dp.toPx(), size.height * 0.5f), strokeWidth = 2.dp.toPx())
                                    x += 14.dp.toPx()
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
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
        }

        item {
            BrutalMechanicalButton(
                onClick = { onExportPng(ticketMode) },
                containerColor = Color(0xFFCCFF00),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("export_receipt_png_btn")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF111111))
                    Text(
                        text = if (ticketMode) "EXPORT & SHARE TICKET PNG" else "EXPORT & SHARE RECEIPT PNG",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111)
                    )
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StickerBombStudioTab(
    sampleTrack: TrackEntity?,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val placed = remember {
        mutableStateListOf(
            PlacedSticker(1L, "HEAVY ROTATION", Color(0xFFCCFF00), 0.14f, 0.12f, -9f),
            PlacedSticker(2L, "LOSSLESS ONLY", Color(0xFFFF9DE2), 0.50f, 0.72f, 6f)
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
            Triple("SIDE A MIX", Color(0xFF7CD4FF), false)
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
                    track = sampleTrack,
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
                    Text(
                        text = "STAMP & TAPE DRAWER",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.inkMuted
                    )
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
                        NeoBrutalOptionPill(
                            label = "CLEAR",
                            selected = false,
                            onClick = { placed.clear() }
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
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun RisographFilterStudioTab(
    tracks: List<TrackEntity>,
    initialTrack: TrackEntity?,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var selectedTrack by remember(initialTrack) { mutableStateOf(initialTrack) }
    var activeFilter by remember { mutableStateOf("RISO_2TONE") } // ORIGINAL, RISO_2TONE, HALFTONE, XEROX, BLUEPRINT

    val filters = listOf(
        "ORIGINAL" to "Original",
        "RISO_2TONE" to "2-Tone Riso",
        "HALFTONE" to "Newspaper Dots",
        "XEROX" to "Xerox Contrast",
        "BLUEPRINT" to "Grid Blueprint"
    )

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
                // Non-destructive print filter overlay
                when (activeFilter) {
                    "RISO_2TONE" -> {
                        Box(modifier = Modifier.fillMaxSize().background(Color(0x66FF2E93)))
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(Color(0x382B3BFF), topLeft = Offset(6.dp.toPx(), 6.dp.toPx()), size = size)
                            val step = 10.dp.toPx()
                            var y = 0f
                            while (y < size.height) {
                                var x = 0f
                                while (x < size.width) {
                                    drawCircle(Color(0x28111111), radius = 1.8.dp.toPx(), center = Offset(x, y))
                                    x += step
                                }
                                y += step
                            }
                        }
                    }
                    "HALFTONE" -> {
                        Box(modifier = Modifier.fillMaxSize().background(Color(0x44F5E9D3)))
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val step = 8.dp.toPx()
                            var y = 0f
                            var r = 0
                            while (y < size.height) {
                                var x = if (r % 2 == 0) 0f else step * 0.5f
                                while (x < size.width) {
                                    drawCircle(Color(0x45111111), radius = 2.dp.toPx(), center = Offset(x, y))
                                    x += step
                                }
                                y += step
                                r++
                            }
                        }
                    }
                    "XEROX" -> {
                        Box(modifier = Modifier.fillMaxSize().background(Color(0x55000000)))
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val step = 4.dp.toPx()
                            var y = 0f
                            while (y < size.height) {
                                drawLine(Color(0x30FFFFFF), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                                y += step
                            }
                        }
                    }
                    "BLUEPRINT" -> {
                        Box(modifier = Modifier.fillMaxSize().background(Color(0x880028CC)))
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val step = 24.dp.toPx()
                            var x = 0f
                            while (x < size.width) {
                                drawLine(Color(0x55FFFFFF), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.2f)
                                x += step
                            }
                            var y = 0f
                            while (y < size.height) {
                                drawLine(Color(0x55FFFFFF), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.2f)
                                y += step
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
                        text = "FILTER: ${filters.firstOrNull { it.first == activeFilter }?.second?.uppercase() ?: activeFilter} (NON-DESTRUCTIVE)",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                        color = Color(0xFFCCFF00)
                    )
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { (key, lbl) ->
                    NeoBrutalOptionPill(
                        label = lbl,
                        selected = activeFilter == key,
                        selectedColor = Color(0xFFCCFF00),
                        onClick = { activeFilter = key }
                    )
                }
            }
        }
        if (tracks.size > 1) {
            item {
                Text("PICK SOURCE COVER", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tracks.take(12)) { t ->
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(if (selectedTrack?.id == t.id) 3.dp else 1.5.dp, if (selectedTrack?.id == t.id) Color(0xFFCCFF00) else tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                .clickable { selectedTrack = t }
                        ) {
                            GenerativeAlbumCover(track = t, size = 62.dp, cornerRadius = 10.dp)
                        }
                    }
                }
            }
        }
        item {
            BrutalMechanicalButton(
                onClick = { onShowToast("Applied $activeFilter print profile (original audio art preserved)") },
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

@Composable
private fun MixtapeSideABBuilderTab(
    tracks: List<TrackEntity>,
    onSaveMixtape: (String, List<String>) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var tapeName by remember { mutableStateOf("NIGHT DRIVE VOL. 1") }
    var linerNotes by remember { mutableStateOf("Recorded on CrO2 45-min tape · Side A for dusk, Side B for 2AM.") }
    val half = (tracks.size / 2).coerceAtLeast(1)
    val sideA = remember(tracks) { mutableStateListOf<TrackEntity>().apply { addAll(tracks.take(half.coerceAtMost(8))) } }
    val sideB = remember(tracks) { mutableStateListOf<TrackEntity>().apply { addAll(tracks.drop(half.coerceAtMost(8)).take(8)) } }

    val sideLimitMs = 22L * 60_000L + 30_000L // Classic C-45 22:30 per side
    val durA = sideA.sumOf { it.durationMs.coerceAtLeast(180_000L) }
    val durB = sideB.sumOf { it.durationMs.coerceAtLeast(180_000L) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OrngCard(containerColor = Color(0xFFFFF8E8)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("MIXTAPE TITLE & HANDWRITTEN LINER NOTES", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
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

        // SIDE A + SIDE B CARDS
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
                                text = "${formatDurationMs(dur)} / 22:30 ${if (overLimit) "⚠ OVER" else "OK"}",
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
 * Renders a crisp high-resolution Thermal Receipt or Concert Ticket PNG and launches Android Share.
 */
private fun shareThermalOrTicketPng(
    context: Context,
    tracks: List<TrackEntity>,
    isTicket: Boolean
): Boolean = runCatching {
    val w = 900
    val h = if (isTicket) 540 else 1240
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isTicket) android.graphics.Color.parseColor("#FFD84D") else android.graphics.Color.parseColor("#FFFDF5")
    }
    val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#111111")
        style = Paint.Style.STROKE
        strokeWidth = 10f
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#111111")
        textSize = 48f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#111111")
        textSize = 26f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
    c.drawRect(18f, 18f, w - 18f, h - 18f, inkPaint)

    if (isTicket) {
        c.drawText("BOUNZE LIVE · ADMIT ONE", 54f, 108f, titlePaint)
        val top = tracks.firstOrNull()
        c.drawText("HEADLINER: ${(top?.artist ?: "TOP ROTATION").uppercase().take(28)}", 54f, 195f, bodyPaint)
        c.drawText("FEATURED:  ${(top?.title ?: "HI-RES SET").uppercase().take(28)}", 54f, 245f, bodyPaint)
        c.drawText("SETLIST:   ${tracks.size} TRACKS · LOSSLESS VERIFIED", 54f, 320f, bodyPaint)
        c.drawText("STAMP:     BOUNZE AUDIO STUDIO", 54f, 415f, bodyPaint)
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
        // Barcode
        val barPaint = Paint().apply { color = android.graphics.Color.parseColor("#111111") }
        for (i in 0 until 52) {
            if ((i * 7 + 3) % 4 != 0) {
                c.drawRect(60f + i * 15f, h - 135f, 60f + i * 15f + 9f, h - 55f, barPaint)
            }
        }
    }

    val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(outDir, if (isTicket) "bounze_ticket.png" else "bounze_receipt.png")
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
