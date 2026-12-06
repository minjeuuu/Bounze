package com.example.orng.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.orng.data.ListeningEventEntity
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    val pattern: String
)

private fun Modifier.captureToLayer(layer: GraphicsLayer): Modifier = this.drawWithContent {
    layer.record {
        this@drawWithContent.drawContent()
    }
    drawLayer(layer)
}

private suspend fun captureSoftwareBitmap(
    layer: GraphicsLayer,
    ultraHd: Boolean = true
): Bitmap {
    withFrameNanos { }
    val imageBitmap = layer.toImageBitmap()
    val rawBitmap = imageBitmap.asAndroidBitmap()
    val srcSoft = if (rawBitmap.config != Bitmap.Config.ARGB_8888) {
        rawBitmap.copy(Bitmap.Config.ARGB_8888, false)
    } else {
        rawBitmap
    }
    val scaleFactor = if (ultraHd && srcSoft.width < 1600) 2 else 1
    val targetW = (srcSoft.width * scaleFactor).coerceIn(1, 3200)
    val targetH = (srcSoft.height * scaleFactor).coerceIn(1, 4096)

    val out = Bitmap.createBitmap((targetW).coerceAtLeast(1), (targetH).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(out)
    canvas.drawColor(android.graphics.Color.parseColor("#FAF8F0"))
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    canvas.drawBitmap(
        srcSoft,
        Rect(0, 0, srcSoft.width, srcSoft.height),
        Rect(0, 0, targetW, targetH),
        paint
    )
    if (srcSoft !== rawBitmap) srcSoft.recycle()
    return out
}

private suspend fun exportGraphicsLayerPng(
    context: Context,
    layer: GraphicsLayer,
    filePrefix: String,
    ultraHd: Boolean = true
): Boolean = runCatching {
    val softwareBitmap = captureSoftwareBitmap(layer, ultraHd = ultraHd)
    val outFile = withContext(Dispatchers.IO) {
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(outDir, "bounze_${filePrefix}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { fos ->
            softwareBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        softwareBitmap.recycle()
        file
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share BOUNZE! Export"))
    true
}.getOrDefault(false)

private suspend fun saveGraphicsLayerToGalleryPng(
    context: Context,
    layer: GraphicsLayer,
    filePrefix: String,
    ultraHd: Boolean = true
): Boolean = runCatching {
    val softwareBitmap = captureSoftwareBitmap(layer, ultraHd = ultraHd)
    val fileName = "BOUNZE_${filePrefix}_${System.currentTimeMillis()}.png"
    withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/BOUNZE")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("MediaStore insert failed")
                resolver.openOutputStream(uri)?.use { out ->
                    softwareBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: error("Unable to open output stream")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } else {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.cacheDir
                val outDir = File(baseDir, "BOUNZE").apply { mkdirs() }
                val file = File(outDir, fileName)
                FileOutputStream(file).use { fos ->
                    softwareBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                }
            }
        } finally {
            softwareBitmap.recycle()
        }
    }
    true
}.getOrDefault(false)

/**
 * Responsive 2-column layout on landscape/tablets (>= 640dp), single scrollable column on portrait phones.
 */
@Composable
private fun ResponsiveStudioViewport(
    bottomInset: Dp,
    previewStage: @Composable () -> Unit,
    controlsContent: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 880.dp
        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = bottomInset + 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    StudioPrintStageFrame { previewStage() }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = bottomInset + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    controlsContent()
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .brutalElasticOverscroll(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = bottomInset + 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    StudioPrintStageFrame { previewStage() }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        controlsContent()
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioPrintStageFrame(
    content: @Composable () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(18.dp)
    Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(shape)
                .background(tokens.palette.ink)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(tokens.palette.surface)
                .border(2.4.dp, tokens.palette.ink, shape)
                .padding(10.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun StudioExportActionRow(
    saveLabel: String,
    accentColor: Color,
    ultraHd: Boolean,
    onToggleUltraHd: (Boolean) -> Unit,
    onSaveGallery: () -> Unit,
    onShare: () -> Unit,
    saveTestTag: String = ""
) {
    val tokens = LocalOrngTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "EXPORT QUALITY",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black
                ),
                color = tokens.palette.inkMuted
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NeoBrutalOptionPill(
                    label = "HD 1X",
                    selected = !ultraHd,
                    selectedColor = Color(0xFF7CD4FF),
                    onClick = { onToggleUltraHd(false) }
                )
                NeoBrutalOptionPill(
                    label = "ULTRA 2X PNG",
                    selected = ultraHd,
                    selectedColor = Color(0xFFCCFF00),
                    onClick = { onToggleUltraHd(true) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BrutalMechanicalButton(
                onClick = onSaveGallery,
                containerColor = accentColor,
                modifier = Modifier
                    .weight(1.35f)
                    .height(52.dp)
                    .then(if (saveTestTag.isNotBlank()) Modifier.testTag(saveTestTag) else Modifier)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                    Text(
                        text = saveLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            BrutalMechanicalButton(
                onClick = onShare,
                containerColor = Color(0xFF111111),
                modifier = Modifier
                    .weight(0.85f)
                    .height(52.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(17.dp))
                    Text(
                        text = "SHARE",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = Color(0xFFCCFF00),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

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
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var activeTool by remember(initialTool) { mutableStateOf(initialTool) }
    var sourceScopeKind by remember { mutableStateOf("ALL") } // "ALL", "ARTIST", "ALBUM", "TRACK"
    var selectedArtistFilter by remember { mutableStateOf<String?>(null) }
    var selectedAlbumFilter by remember { mutableStateOf<String?>(null) }
    var selectedTrackIdFilter by remember { mutableStateOf<String?>(null) }
    var sourceSearchQuery by remember { mutableStateOf("") }
    var showSourceChooser by remember { mutableStateOf(false) }

    BackHandler(enabled = true) { onDismiss() }

    val availableArtists = remember(tracks) {
        tracks.map { it.artist.trim() }
            .filter { it.isNotBlank() && !it.equals("Unknown Artist", ignoreCase = true) }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
    }
    val availableAlbums = remember(tracks) {
        tracks.filter { it.album.isNotBlank() && !it.album.equals("Unknown Album", ignoreCase = true) }
            .groupBy { it.album.trim() }
            .entries
            .sortedByDescending { it.value.size }
            .map { it.key to it.value.first() }
    }

    // Unified Track / Artist / Album scope feeding ALL 8 studio tools accurately
    val scopedTracks = remember(tracks, sourceScopeKind, selectedArtistFilter, selectedAlbumFilter, selectedTrackIdFilter) {
        when (sourceScopeKind) {
            "ARTIST" -> {
                val f = selectedArtistFilter?.trim()
                if (f.isNullOrBlank()) tracks else tracks.filter { it.artist.trim().equals(f, ignoreCase = true) }
            }
            "ALBUM" -> {
                val f = selectedAlbumFilter?.trim()
                if (f.isNullOrBlank()) tracks else tracks.filter { it.album.trim().equals(f, ignoreCase = true) }
                    .sortedWith(compareBy<TrackEntity> { it.discNumber }.thenBy { it.trackNumber }.thenBy { it.title })
            }
            "TRACK" -> {
                val picked = tracks.firstOrNull { it.id == selectedTrackIdFilter }
                if (picked != null) listOf(picked) + tracks.filter { it.id != picked.id && it.artist.equals(picked.artist, true) }
                else tracks
            }
            else -> tracks
        }
    }

    val topTracks = remember(scopedTracks, listeningEvents, sourceScopeKind) {
        if (sourceScopeKind == "ALBUM") {
            scopedTracks.take(12)
        } else {
            val counts = listeningEvents.groupingBy { it.trackId }.eachCount()
            scopedTracks.sortedByDescending { counts[it.id] ?: it.playCount }.take(10)
        }
    }
    val heroTrack = remember(scopedTracks, currentTrack, topTracks, sourceScopeKind, selectedTrackIdFilter) {
        if (sourceScopeKind == "TRACK") {
            scopedTracks.firstOrNull { it.id == selectedTrackIdFilter } ?: scopedTracks.firstOrNull()
        } else if (sourceScopeKind != "ALL") {
            topTracks.firstOrNull() ?: scopedTracks.firstOrNull()
        } else {
            currentTrack ?: topTracks.firstOrNull() ?: scopedTracks.firstOrNull()
        }
    }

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
    val activeAccent = studioTabs.firstOrNull { it.first == activeTool }?.third ?: Color(0xFFCCFF00)

    OrngBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .testTag("creative_studio_screen")
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = 1240.dp)
                    .fillMaxSize()
            ) {
                // Solid Neo-Brutalist Dynamic-Color Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .coachAnchor("coach_creative_header")
                        .background(activeAccent)
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NeoBrutalCircleButton(
                            onClick = onDismiss,
                            bgColor = Color(0xFF111111),
                            size = 42.dp,
                            modifier = Modifier.testTag("creative_studio_close")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close Studio", tint = Color(0xFFCCFF00))
                        }
                        InteractiveBounzyBuddy(
                            defaultMood = BounzyMood.PAINTING_STUDIO,
                            size = 42.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CREATIVE EXPORT LAB",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.6.sp
                                ),
                                color = Color(0xFF111111),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "PRINT & EXPORT PNG",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF282433),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(2.4.dp).background(Color(0xFF111111)))
                }

                // Compact 8-Studio Switcher Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .coachAnchor("coach_creative_templates")
                        .background(tokens.palette.surface)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    studioTabs.chunked(4).forEach { rowTabs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowTabs.forEach { (key, label, accentCol) ->
                                val activeTab = activeTool == key
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (activeTab) accentCol else tokens.palette.surface2)
                                        .border(
                                            width = if (activeTab) 2.4.dp else 1.5.dp,
                                            color = if (activeTab) Color(0xFF111111) else tokens.palette.borderColor,
                                            shape = RoundedCornerShape(9.dp)
                                        )
                                        .bouncyClick { activeTool = key }
                                        .padding(vertical = 7.dp)
                                        .testTag("studio_tab_${key.lowercase(Locale.US)}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.5.sp
                                        ),
                                        color = if (activeTab) Color(0xFF111111) else tokens.palette.ink,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
                // Unified Track / Artist / Album Source Chooser (applies to ALL 8 Export Studio templates!)
                if (tracks.isNotEmpty()) {
                    val activeSourceSummary = when (sourceScopeKind) {
                        "ARTIST" -> "ARTIST: ${(selectedArtistFilter ?: "ALL").uppercase(Locale.US)}"
                        "ALBUM" -> "ALBUM: ${(selectedAlbumFilter ?: "ALL").uppercase(Locale.US)}"
                        "TRACK" -> "TRACK: ${(heroTrack?.title ?: "AUTO").uppercase(Locale.US)}"
                        else -> "SOURCE: FULL LIBRARY (${tracks.size})"
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(tokens.palette.surface2)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            heroTrack?.let { ht ->
                                GenerativeAlbumCover(track = ht, size = 28.dp, cornerRadius = 6.dp)
                            }
                            Text(
                                text = activeSourceSummary,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                ),
                                color = tokens.palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (showSourceChooser || sourceScopeKind != "ALL") Color(0xFFFFD84D) else tokens.palette.surface)
                                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                    .clickable { showSourceChooser = !showSourceChooser }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = if (showSourceChooser) "CLOSE ▲" else "CHOOSE SOURCE ▾",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.sp
                                    ),
                                    color = if (showSourceChooser || sourceScopeKind != "ALL") Color(0xFF111111) else tokens.palette.ink
                                )
                            }
                        }
                        if (showSourceChooser) {
                            // 4-Mode Segment Strip: ALL | ARTIST | ALBUM | TRACK
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "ALL" to "ALL",
                                    "ARTIST" to "ARTIST",
                                    "ALBUM" to "ALBUM",
                                    "TRACK" to "TRACK"
                                ).forEach { (kind, lbl) ->
                                    val sel = sourceScopeKind == kind
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (sel) Color(0xFFCCFF00) else tokens.palette.surface)
                                            .border(1.8.dp, if (sel) Color(0xFF111111) else tokens.palette.borderColor, RoundedCornerShape(8.dp))
                                            .clickable {
                                                sourceScopeKind = kind
                                                sourceSearchQuery = ""
                                                if (kind == "ALL") {
                                                    selectedArtistFilter = null
                                                    selectedAlbumFilter = null
                                                    selectedTrackIdFilter = null
                                                    showSourceChooser = false
                                                }
                                            }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 9.5.sp
                                            ),
                                            color = if (sel) Color(0xFF111111) else tokens.palette.ink,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            if (sourceScopeKind != "ALL") {
                                // Compact instant search field
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tokens.palette.surface)
                                        .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    androidx.compose.foundation.text.BasicTextField(
                                        value = sourceSearchQuery,
                                        onValueChange = { sourceSearchQuery = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodySmall.copy(
                                            color = tokens.palette.ink,
                                            fontFamily = tokens.monoFont
                                        ),
                                        cursorBrush = androidx.compose.ui.graphics.SolidColor(tokens.palette.ink),
                                        decorationBox = { inner ->
                                            if (sourceSearchQuery.isBlank()) {
                                                Text(
                                                    text = "Search ${sourceScopeKind.lowercase(Locale.US)}...",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = tokens.monoFont),
                                                    color = tokens.palette.inkMuted
                                                )
                                            }
                                            inner()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                val q = sourceSearchQuery.trim()
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    when (sourceScopeKind) {
                                        "ARTIST" -> {
                                            availableArtists
                                                .filter { q.isBlank() || it.contains(q, ignoreCase = true) }
                                                .take(20)
                                                .forEach { artist ->
                                                    val isSel = selectedArtistFilter.equals(artist, ignoreCase = true)
                                                    val cnt = tracks.count { it.artist.trim().equals(artist, ignoreCase = true) }
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(if (isSel) Color(0xFFFFD84D) else tokens.palette.surface)
                                                            .border(1.6.dp, if (isSel) Color(0xFF111111) else tokens.palette.borderColor, RoundedCornerShape(8.dp))
                                                            .clickable {
                                                                selectedArtistFilter = artist
                                                                showSourceChooser = false
                                                            }
                                                            .padding(horizontal = 9.dp, vertical = 5.dp)
                                                    ) {
                                                        Text(
                                                            text = "$artist ($cnt)",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                                                            color = if (isSel) Color(0xFF111111) else tokens.palette.ink,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                        }
                                        "ALBUM" -> {
                                            availableAlbums
                                                .filter { (alb, sample) -> q.isBlank() || alb.contains(q, true) || sample.artist.contains(q, true) }
                                                .take(16)
                                                .forEach { (alb, sample) ->
                                                    val isSel = selectedAlbumFilter.equals(alb, ignoreCase = true)
                                                    Row(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(if (isSel) Color(0xFF7CD4FF) else tokens.palette.surface)
                                                            .border(1.6.dp, if (isSel) Color(0xFF111111) else tokens.palette.borderColor, RoundedCornerShape(8.dp))
                                                            .clickable {
                                                                selectedAlbumFilter = alb
                                                                showSourceChooser = false
                                                            }
                                                            .padding(horizontal = 7.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        GenerativeAlbumCover(track = sample, size = 20.dp, cornerRadius = 4.dp)
                                                        Text(
                                                            text = alb,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                                                            color = if (isSel) Color(0xFF111111) else tokens.palette.ink,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                        }
                                        "TRACK" -> {
                                            tracks
                                                .filter { q.isBlank() || it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true) }
                                                .take(16)
                                                .forEach { trk ->
                                                    val isSel = selectedTrackIdFilter == trk.id
                                                    Row(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(if (isSel) Color(0xFFFF9DE2) else tokens.palette.surface)
                                                            .border(1.6.dp, if (isSel) Color(0xFF111111) else tokens.palette.borderColor, RoundedCornerShape(8.dp))
                                                            .clickable {
                                                                selectedTrackIdFilter = trk.id
                                                                showSourceChooser = false
                                                            }
                                                            .padding(horizontal = 7.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        GenerativeAlbumCover(track = trk, size = 20.dp, cornerRadius = 4.dp)
                                                        Text(
                                                            text = "${trk.title} · ${trk.artist}",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                                                            color = if (isSel) Color(0xFF111111) else tokens.palette.ink,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(2.4.dp).background(tokens.palette.borderColor))

                AnimatedContent(
                    targetState = activeTool,
                    transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                    modifier = Modifier.weight(1f),
                    label = "creative_studio_tab_switch"
                ) { tool ->
                    when (tool) {
                        "RECEIPT" -> ReceiptAndTicketGeneratorTab(
                            topTracks = topTracks,
                            totalEvents = listeningEvents.size,
                            bottomInset = navBottomInset,
                            onShowToast = onShowToast
                        )
                        "OBI" -> VinylObiStudioTab(
                            tracks = scopedTracks,
                            initialTrack = heroTrack,
                            bottomInset = navBottomInset,
                            onShowToast = onShowToast
                        )
                        "POSTER" -> SwissPosterStudioTab(
                            topTracks = topTracks,
                            heroTrack = heroTrack,
                            bottomInset = navBottomInset,
                            onShowToast = onShowToast
                        )
                        "POLAROID" -> PolaroidZineStudioTab(
                            tracks = scopedTracks,
                            initialTrack = heroTrack,
                            bottomInset = navBottomInset,
                            onShowToast = onShowToast
                        )
                        "STICKERS" -> StickerBombStudioTab(
                            tracks = scopedTracks,
                            sampleTrack = heroTrack,
                            bottomInset = navBottomInset,
                            onShowToast = onShowToast
                        )
                        "RISO" -> RisographFilterStudioTab(
                            tracks = scopedTracks,
                            initialTrack = heroTrack,
                            bottomInset = navBottomInset,
                            onShowToast = onShowToast
                        )
                        "CD_BOOKLET" -> CdBookletStudioTab(
                            tracks = scopedTracks,
                            initialTrack = heroTrack,
                            bottomInset = navBottomInset,
                            onShowToast = onShowToast
                        )
                        else -> MixtapeSideABBuilderTab(
                            tracks = scopedTracks,
                            bottomInset = navBottomInset,
                            onSaveMixtape = { name, ids ->
                                onSaveMixtapePlaylist(name, ids)
                                onShowToast("Saved mixtape \"$name\" (${ids.size} tracks)")
                            }
                        )
                    }
                }
            }

            BounzeCoachMarkOverlay(
                screenId = "creative_studio",
                steps = BounzeCoachMarkStore.creativeStudioSteps
            )
        }
    }
}

@Composable
private fun ReceiptAndTicketGeneratorTab(
    topTracks: List<TrackEntity>,
    totalEvents: Int,
    bottomInset: Dp,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val captureLayer = rememberGraphicsLayer()

    var printMode by remember { mutableStateOf("RECEIPT") }
    var ultraHd by remember { mutableStateOf(true) }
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

    ResponsiveStudioViewport(
        bottomInset = bottomInset,
        previewStage = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .captureToLayer(captureLayer)
                    .background(tokens.palette.bg)
                    .padding(6.dp)
            ) {
                when (printMode) {
                    "RECEIPT" -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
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
                                    text = "BOUNZE! AUDIO MART",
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
                                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxWidth().height(2.dp)) {
                                    drawLine(
                                        color = Color(0xFF111111),
                                        start = androidx.compose.ui.geometry.Offset(0f, size.height / 2f),
                                        end = androidx.compose.ui.geometry.Offset(size.width, size.height / 2f),
                                        strokeWidth = 1.6.dp.toPx(),
                                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                    )
                                }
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
                                                text = "${(idx + 1).toString().padStart(2, '0')} ${t.title.uppercase(Locale.US)} - ${t.artist.uppercase(Locale.US)}",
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
                                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxWidth().height(2.dp)) {
                                    drawLine(
                                        color = Color(0xFF111111),
                                        start = androidx.compose.ui.geometry.Offset(0f, size.height / 2f),
                                        end = androidx.compose.ui.geometry.Offset(size.width, size.height / 2f),
                                        strokeWidth = 1.6.dp.toPx(),
                                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("ITEM COUNT:", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold), color = Color(0xFF111111))
                                    Text("${topTracks.size} TRACKS", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("TOTAL RUNTIME:", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                    Text("$totalMin MIN · HI-FI", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                }
                                val receiptCode = remember(topTracks.size, totalMin, totalEvents) {
                                    "BNZ-${topTracks.size}T-${totalMin}M-${totalEvents.coerceAtLeast(1)}"
                                }
                                val receiptQrPayload = remember(topTracks, totalMin) {
                                    val lead = topTracks.firstOrNull()
                                    if (lead != null) {
                                        "BOUNZE! Receipt: ${lead.title} - ${lead.artist} | ${totalMin}m Hi-Fi"
                                    } else {
                                        "BOUNZE! Hi-Fi Receipt | ${totalMin}m"
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RealCode128Barcode(
                                        payload = receiptCode,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp),
                                        barColor = Color(0xFF111111),
                                        backgroundColor = paperBg,
                                        showCaption = true,
                                        captionColor = Color(0xFF111111)
                                    )
                                    RealQrCodeMatrix(
                                        payload = receiptQrPayload,
                                        modifier = Modifier.size(50.dp),
                                        darkColor = Color(0xFF111111),
                                        lightColor = Color.White,
                                        borderWidth = 1.4.dp,
                                        borderColor = Color(0xFF111111),
                                        cornerRadius = 4.dp
                                    )
                                }
                                Text("THANK YOU FOR LISTENING · BOUNZE! HI-FI", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp), color = Color(0xFF444444), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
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
                                        Text((headliner?.artist ?: "BOUNZE! LIVE").uppercase(Locale.US), style = MaterialTheme.typography.headlineSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                                    Text("BOUNZE! AIR · SOUND PASS", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                    Text("FLT BNZ-24", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                }
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            Text("FROM", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFF555555))
                                            Text("LOCAL", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.Flight,
                                            contentDescription = null,
                                            tint = Color(0xFF111111),
                                            modifier = Modifier
                                                .size(28.dp)
                                                .graphicsLayer { rotationZ = 90f }
                                        )
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("TO", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFF555555))
                                            Text("HI-RES", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        GenerativeAlbumCover(track = headliner, size = 56.dp, cornerRadius = 8.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("PASSENGER TRACK", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp), color = Color(0xFF555555))
                                            Text((headliner?.title ?: "NO TRACK").uppercase(Locale.US), style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(headliner?.artist ?: "BOUNZE! Audio", style = MaterialTheme.typography.labelSmall, color = Color(0xFF333333), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                        text = (headliner?.album?.ifBlank { headliner.title } ?: "BOUNZE! ARCHIVE TAPE").uppercase(Locale.US),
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
        },
        controlsContent = {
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

            if (printMode == "RECEIPT") {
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

            StudioExportActionRow(
                saveLabel = "SAVE $printMode PNG",
                accentColor = Color(0xFFCCFF00),
                ultraHd = ultraHd,
                onToggleUltraHd = { ultraHd = it },
                saveTestTag = "export_receipt_png_btn",
                onSaveGallery = {
                    scope.launch {
                        val ok = saveGraphicsLayerToGalleryPng(context, captureLayer, printMode.lowercase(Locale.US), ultraHd)
                        onShowToast(if (ok) "Saved ${if (ultraHd) "Ultra-HD" else "HD"} $printMode PNG to Gallery/BOUNZE!" else "Unable to save PNG")
                    }
                },
                onShare = {
                    scope.launch {
                        val ok = exportGraphicsLayerPng(context, captureLayer, printMode.lowercase(Locale.US), ultraHd)
                        onShowToast(if (ok) "Opening share sheet..." else "Unable to share image")
                    }
                }
            )
        }
    )
}

@Composable
private fun VinylObiStudioTab(
    tracks: List<TrackEntity>,
    initialTrack: TrackEntity?,
    bottomInset: Dp,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val captureLayer = rememberGraphicsLayer()

    var selectedTrack by remember(initialTrack) { mutableStateOf(initialTrack) }
    var ultraHd by remember { mutableStateOf(true) }
    var obiColorIdx by remember { mutableIntStateOf(0) }
    val obiThemes = remember {
        listOf(
            "TOKYO RED" to Color(0xFFFF3B5C),
            "ACID LIME" to Color(0xFFCCFF00),
            "COBALT" to Color(0xFF3B6CFF),
            "MARIGOLD" to Color(0xFFFFD84D),
            "BUBBLEGUM" to Color(0xFFFF9DE2),
            "OBSIDIAN" to Color(0xFF16161C)
        )
    }
    val obiBg = obiThemes[obiColorIdx].second
    val obiInk = if (obiColorIdx == 5 || obiColorIdx == 2) Color.White else Color(0xFF111111)

    ResponsiveStudioViewport(
        bottomInset = bottomInset,
        previewStage = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .captureToLayer(captureLayer)
                    .background(tokens.palette.bg)
                    .padding(6.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().aspectRatio(1.12f),
                    contentAlignment = Alignment.CenterStart
                ) {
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

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.palette.surface)
                            .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    ) {
                        GenerativeAlbumCover(track = selectedTrack, size = 300.dp, cornerRadius = 10.dp, modifier = Modifier.fillMaxSize())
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
                            Text("STEREO\n33 1/3", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.sp, lineHeight = 10.sp), color = obiInk, textAlign = TextAlign.Center)
                            Text(
                                text = "LIMITED\nHI-RES\n${selectedTrack?.codec ?: "FLAC"}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, lineHeight = 15.sp),
                                color = obiInk,
                                textAlign = TextAlign.Center
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("2800 YEN", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.sp), color = obiInk)
                                Text("BNZ-${(selectedTrack?.bpm ?: 120)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.sp), color = obiInk.copy(alpha = 0.85f))
                            }
                        }
                    }
                }
            }
        },
        controlsContent = {
            Text("OBI STRIP COLOR", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                obiThemes.chunked(3).forEachIndexed { rIdx, row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEachIndexed { cIdx, (name, col) ->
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
            TrackGridPicker(tracks = tracks, selectedTrack = selectedTrack, onPick = { selectedTrack = it })
            StudioExportActionRow(
                saveLabel = "SAVE VINYL OBI",
                accentColor = Color(0xFFCCFF00),
                ultraHd = ultraHd,
                onToggleUltraHd = { ultraHd = it },
                onSaveGallery = {
                    scope.launch {
                        val ok = saveGraphicsLayerToGalleryPng(context, captureLayer, "vinyl_obi", ultraHd)
                        onShowToast(if (ok) "Saved Vinyl OBI PNG to Gallery/BOUNZE!" else "Unable to save")
                    }
                },
                onShare = {
                    scope.launch {
                        val ok = exportGraphicsLayerPng(context, captureLayer, "vinyl_obi", ultraHd)
                        onShowToast(if (ok) "Opening Vinyl OBI share sheet..." else "Unable to export")
                    }
                }
            )
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SwissPosterStudioTab(
    topTracks: List<TrackEntity>,
    heroTrack: TrackEntity?,
    bottomInset: Dp,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val captureLayer = rememberGraphicsLayer()

    var ultraHd by remember { mutableStateOf(true) }
    var paletteIdx by remember { mutableIntStateOf(0) }
    val palettes = remember {
        listOf(
            "SWISS RED" to Color(0xFFFF3B30),
            "ACID ZINE" to Color(0xFFCCFF00),
            "COBALT" to Color(0xFF1D4ED8),
            "PAPER" to Color(0xFFFFFBF0),
            "NOIR" to Color(0xFF141418)
        )
    }
    val bgCol = palettes[paletteIdx].second
    val fgCol = if (paletteIdx == 0 || paletteIdx == 2 || paletteIdx == 4) Color.White else Color(0xFF111111)

    ResponsiveStudioViewport(
        bottomInset = bottomInset,
        previewStage = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .captureToLayer(captureLayer)
                    .background(tokens.palette.bg)
                    .padding(6.dp)
            ) {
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
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("BOUNZE! ISSUE NO. 01 // 2026", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = fgCol)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = fgCol, modifier = Modifier.size(14.dp))
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = fgCol, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text(
                            text = (heroTrack?.artist ?: "BOUNZE! SOUND").uppercase(Locale.US),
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
                                val artistOnlyTracks = remember(topTracks, heroTrack) {
                                    val artistKey = heroTrack?.artist?.trim().orEmpty()
                                    val sameArtist = if (artistKey.isNotBlank()) {
                                        topTracks.filter { it.artist.trim().equals(artistKey, ignoreCase = true) }
                                    } else emptyList()
                                    sameArtist.ifEmpty { listOfNotNull(heroTrack) }
                                }
                                artistOnlyTracks.take(5).forEachIndexed { idx, t ->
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
        },
        controlsContent = {
            FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                palettes.forEachIndexed { idx, (name, col) ->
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

            StudioExportActionRow(
                saveLabel = "SAVE POSTER PNG",
                accentColor = Color(0xFFFFD84D),
                ultraHd = ultraHd,
                onToggleUltraHd = { ultraHd = it },
                onSaveGallery = {
                    scope.launch {
                        val ok = saveGraphicsLayerToGalleryPng(context, captureLayer, "swiss_poster", ultraHd)
                        onShowToast(if (ok) "Saved Ultra-HD Poster PNG to Gallery/BOUNZE!" else "Unable to save")
                    }
                },
                onShare = {
                    scope.launch {
                        val ok = exportGraphicsLayerPng(context, captureLayer, "swiss_poster", ultraHd)
                        onShowToast(if (ok) "Opening Swiss Poster share sheet..." else "Unable to export")
                    }
                }
            )
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PolaroidZineStudioTab(
    tracks: List<TrackEntity>,
    initialTrack: TrackEntity?,
    bottomInset: Dp,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val captureLayer = rememberGraphicsLayer()

    var selectedTrack by remember(initialTrack) { mutableStateOf(initialTrack) }
    var caption by remember(initialTrack) { mutableStateOf(initialTrack?.title ?: "Late night repeat.") }
    var ultraHd by remember { mutableStateOf(true) }
    var frameIdx by remember { mutableIntStateOf(0) }
    val frames = remember {
        listOf(
            "CREAM FILM" to Color(0xFFFFFDF5),
            "NOIR FILM" to Color(0xFF18181E),
            "LILAC" to Color(0xFFE5DAFF),
            "MINT" to Color(0xFFD5FBE8),
            "SUNSHINE" to Color(0xFFFFEE99)
        )
    }
    val frameBg = frames[frameIdx].second
    val frameInk = if (frameIdx == 1) Color.White else Color(0xFF111111)
    val today = remember { SimpleDateFormat("dd.MM.yy", Locale.US).format(Date()) }

    ResponsiveStudioViewport(
        bottomInset = bottomInset,
        previewStage = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .captureToLayer(captureLayer)
                    .background(tokens.palette.bg)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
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
                                text = caption.ifBlank { selectedTrack?.title ?: "BOUNZE!" },
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                color = frameInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(selectedTrack?.artist ?: "Artist", style = MaterialTheme.typography.labelSmall, color = frameInk.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 6.dp))
                                Text("$today · ${selectedTrack?.bpm ?: 120} BPM", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold), color = frameInk.copy(alpha = 0.72f))
                            }
                        }
                    }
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
        },
        controlsContent = {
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
                        frames.forEachIndexed { idx, (name, col) ->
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

            TrackGridPicker(tracks = tracks, selectedTrack = selectedTrack, onPick = {
                selectedTrack = it
                caption = it.title
            })

            StudioExportActionRow(
                saveLabel = "SAVE POLAROID",
                accentColor = Color(0xFF7CD4FF),
                ultraHd = ultraHd,
                onToggleUltraHd = { ultraHd = it },
                onSaveGallery = {
                    scope.launch {
                        val ok = saveGraphicsLayerToGalleryPng(context, captureLayer, "polaroid", ultraHd)
                        onShowToast(if (ok) "Saved Ultra-HD Polaroid PNG to Gallery/BOUNZE!" else "Unable to save")
                    }
                },
                onShare = {
                    scope.launch {
                        val ok = exportGraphicsLayerPng(context, captureLayer, "polaroid", ultraHd)
                        onShowToast(if (ok) "Opening Polaroid share sheet..." else "Unable to export")
                    }
                }
            )
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StickerBombStudioTab(
    tracks: List<TrackEntity>,
    sampleTrack: TrackEntity?,
    bottomInset: Dp,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val captureLayer = rememberGraphicsLayer()

    var selectedTrack by remember(sampleTrack) { mutableStateOf(sampleTrack) }
    var ultraHd by remember { mutableStateOf(true) }
    val placed = remember {
        mutableStateListOf(
            PlacedSticker(1L, "HEAVY ROTATION", Color(0xFFCCFF00), 0.14f, 0.12f, -9f),
            PlacedSticker(2L, "HI-FI ONLY", Color(0xFFFF9DE2), 0.48f, 0.72f, 6f)
        )
    }
    var customStamp by remember { mutableStateOf("") }

    val catalog = remember {
        listOf(
            Triple("HEAVY ROTATION", Color(0xFFCCFF00), false),
            Triple("NO SKIPS", Color(0xFFFFD84D), false),
            Triple("HI-FI ONLY", Color(0xFFFF9DE2), false),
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
            Triple("BOUNZE! ARCHIVE", Color(0xFF4BE3B0), false),
            Triple("STEREO HI-FI", Color(0xFFD8B4FE), false),
            Triple("VINYL RIP", Color(0xFF93C5FD), false),
            Triple("BOOTLEG ED.", Color(0xFFFDA4AF), false),
            Triple("PURE AUDIO", Color(0xFFA8F5D4), false)
        )
    }

    ResponsiveStudioViewport(
        bottomInset = bottomInset,
        previewStage = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .captureToLayer(captureLayer)
                    .background(Color(0xFF14151C))
                    .clip(RoundedCornerShape(14.dp))
                    .border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
            ) {
                GenerativeAlbumCover(
                    track = selectedTrack,
                    size = 320.dp,
                    cornerRadius = 14.dp,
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
        },
        controlsContent = {
            Text(
                text = "DRAG, PINCH & ROTATE STICKERS ON YOUR COVER",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.inkMuted
            )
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
                                            text = customStamp.trim().uppercase(Locale.US),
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
                    StudioExportActionRow(
                        saveLabel = "SAVE COVER PNG",
                        accentColor = Color(0xFFCCFF00),
                        ultraHd = ultraHd,
                        onToggleUltraHd = { ultraHd = it },
                        onSaveGallery = {
                            scope.launch {
                                val ok = saveGraphicsLayerToGalleryPng(context, captureLayer, "sticker_cover", ultraHd)
                                onShowToast(if (ok) "Saved Sticker-Bombed PNG to Gallery/BOUNZE!" else "Unable to save")
                            }
                        },
                        onShare = {
                            scope.launch {
                                val ok = exportGraphicsLayerPng(context, captureLayer, "sticker_cover", ultraHd)
                                onShowToast(if (ok) "Opening share sheet..." else "Unable to export")
                            }
                        }
                    )
                }
            }
            TrackGridPicker(tracks = tracks, selectedTrack = selectedTrack, onPick = { selectedTrack = it })
        }
    )
}

@Composable
private fun RisographFilterStudioTab(
    tracks: List<TrackEntity>,
    initialTrack: TrackEntity?,
    bottomInset: Dp,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val captureLayer = rememberGraphicsLayer()

    var selectedTrack by remember(initialTrack) { mutableStateOf(initialTrack) }
    var activeProfileId by remember { mutableStateOf("FLUORO_PINK_COBALT") }
    var grainIntensity by remember { mutableFloatStateOf(0.55f) }
    var misregOffsetDp by remember { mutableFloatStateOf(6f) }
    var ultraHd by remember { mutableStateOf(true) }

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
    val active = remember(activeProfileId, profiles) {
        profiles.firstOrNull { it.id == activeProfileId } ?: profiles.first()
    }

    ResponsiveStudioViewport(
        bottomInset = bottomInset,
        previewStage = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .captureToLayer(captureLayer)
                    .background(Color(0xFF14151C))
                    .clip(RoundedCornerShape(14.dp))
                    .border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
            ) {
                GenerativeAlbumCover(
                    track = selectedTrack,
                    size = 320.dp,
                    cornerRadius = 14.dp,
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
                        text = "${active.name.uppercase(Locale.US)} · GRAIN ${(grainIntensity * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                        color = Color(0xFFCCFF00)
                    )
                }
            }
        },
        controlsContent = {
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

            Text(
                text = "RISOGRAPH INK SWATCHES (${profiles.size})",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.inkMuted
            )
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
                                            maxLines = 2,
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

            TrackGridPicker(tracks = tracks, selectedTrack = selectedTrack, onPick = { selectedTrack = it })

            StudioExportActionRow(
                saveLabel = "SAVE RISO PNG",
                accentColor = Color(0xFFFFD84D),
                ultraHd = ultraHd,
                onToggleUltraHd = { ultraHd = it },
                onSaveGallery = {
                    scope.launch {
                        val ok = saveGraphicsLayerToGalleryPng(context, captureLayer, "riso_${active.id.lowercase(Locale.US)}", ultraHd)
                        onShowToast(if (ok) "Saved Ultra-HD ${active.name} PNG to Gallery/BOUNZE!" else "Unable to save")
                    }
                },
                onShare = {
                    scope.launch {
                        val ok = exportGraphicsLayerPng(context, captureLayer, "riso_${active.id.lowercase(Locale.US)}", ultraHd)
                        onShowToast(if (ok) "Opening Risograph share sheet..." else "Unable to export")
                    }
                }
            )
        }
    )
}

@Composable
private fun CdBookletStudioTab(
    tracks: List<TrackEntity>,
    initialTrack: TrackEntity?,
    bottomInset: Dp,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val captureLayer = rememberGraphicsLayer()

    var selectedTrack by remember(initialTrack) { mutableStateOf(initialTrack) }
    var showBackCover by remember { mutableStateOf(false) }
    var ultraHd by remember { mutableStateOf(true) }
    var onlineAlbumTracks by remember(selectedTrack?.id) { mutableStateOf<List<Pair<String, Long>>>(emptyList()) }
    var isLoadingAlbumTracks by remember(selectedTrack?.id) { mutableStateOf(false) }

    val localAlbumTracks = remember(tracks, selectedTrack) {
        val sel = selectedTrack ?: return@remember tracks
        val alb = sel.album.trim()
        val art = sel.artist.trim()
        val albArt = sel.albumArtist.trim().ifBlank { art }
        val genericAlbums = setOf("", "single", "device library", "unknown album", "youtube music", "offline downloads", "music video")
        val byAlbum = if (alb.lowercase(Locale.US) !in genericAlbums) {
            tracks.filter { cand ->
                cand.album.trim().equals(alb, ignoreCase = true) && (
                    art.isBlank() ||
                        cand.artist.trim().equals(art, ignoreCase = true) ||
                        cand.albumArtist.trim().equals(albArt, ignoreCase = true) ||
                        cand.artist.contains(art, ignoreCase = true) ||
                        art.contains(cand.artist.trim(), ignoreCase = true)
                    )
            }
        } else emptyList()
        val matched = if (byAlbum.isNotEmpty()) {
            byAlbum
        } else if (art.isNotBlank()) {
            tracks.filter { it.artist.trim().equals(art, ignoreCase = true) }
        } else {
            listOf(sel)
        }
        matched
            .distinctBy { it.id }
            .sortedWith(
                compareBy<TrackEntity>(
                    { it.discNumber.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 1 },
                    { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE },
                    { it.title.lowercase(Locale.US) }
                )
            )
    }

    // Auto-fetch the complete official album tracklist online if the local library only has a partial album
    LaunchedEffect(selectedTrack?.id, showBackCover, localAlbumTracks.size) {
        val sel = selectedTrack ?: return@LaunchedEffect
        val alb = sel.album.trim()
        val art = sel.artist.trim()
        val genericAlbums = setOf("", "single", "device library", "unknown album", "youtube music", "offline downloads", "music video")
        if (showBackCover && onlineAlbumTracks.isEmpty() && localAlbumTracks.size <= 3 && alb.lowercase(Locale.US) !in genericAlbums) {
            isLoadingAlbumTracks = true
            val fetched = runCatching {
                val query = "$art $alb".trim()
                val albums = com.example.orng.online.YouTubeCatalogService.searchAlbums(query, maxItems = 6)
                val best = albums.firstOrNull {
                    it.title.equals(alb, ignoreCase = true) || it.title.contains(alb, ignoreCase = true)
                } ?: albums.firstOrNull()
                if (best != null) {
                    val details = com.example.orng.online.YouTubeCatalogService.fetchAlbumDetails(best)
                    details.tracks.map { it.title to (it.durationSec.coerceAtLeast(0L) * 1000L) }
                } else emptyList()
            }.getOrDefault(emptyList())
            if (fetched.size > localAlbumTracks.size) {
                onlineAlbumTracks = fetched
            }
            isLoadingAlbumTracks = false
        }
    }

    val fullTracklist: List<Pair<String, Long>> = remember(localAlbumTracks, onlineAlbumTracks) {
        if (onlineAlbumTracks.size > localAlbumTracks.size) onlineAlbumTracks
        else localAlbumTracks.map { it.title to it.durationMs }
    }
    val totalAlbumRuntimeMs = remember(fullTracklist) { fullTracklist.sumOf { it.second.coerceAtLeast(0L) } }

    ResponsiveStudioViewport(
        bottomInset = bottomInset,
        previewStage = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .captureToLayer(captureLayer)
                    .background(tokens.palette.bg)
                    .padding(6.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth().aspectRatio(1.06f).padding(end = 5.dp, bottom = 5.dp)) {
                    Box(modifier = Modifier.matchParentSize().offset(x = 5.dp, y = 5.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF111111)))
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.surface)
                            .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                    ) {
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
                                val useTwoCols = fullTracklist.size > 11
                                val rowFontSp = when {
                                    fullTracklist.size > 20 -> 7.5.sp
                                    fullTracklist.size > 14 -> 8.5.sp
                                    fullTracklist.size > 9 -> 9.5.sp
                                    else -> 11.sp
                                }
                                val rowGap = if (fullTracklist.size > 14) 2.5.dp else 4.dp
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0xFF16161C))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isLoadingAlbumTracks) "SYNCING FULL ALBUM..." else "BACK INSERT · ${fullTracklist.size} TRACKS",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                                                color = Color(0xFFCCFF00)
                                            )
                                            if (totalAlbumRuntimeMs > 0L) {
                                                Text(
                                                    text = formatDurationMs(totalAlbumRuntimeMs),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold, fontSize = 9.sp),
                                                    color = Color(0xFFFFD84D)
                                                )
                                            }
                                        }
                                        Text(
                                            text = (selectedTrack?.album?.ifBlank { selectedTrack?.title } ?: "ALBUM").uppercase(Locale.US),
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (useTwoCols) {
                                            val mid = (fullTracklist.size + 1) / 2
                                            val leftCol = fullTracklist.take(mid)
                                            val rightCol = fullTracklist.drop(mid)
                                            Row(
                                                modifier = Modifier.fillMaxWidth().weight(1f),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(rowGap)
                                                ) {
                                                    leftCol.forEachIndexed { i, (tTitle, tDur) ->
                                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            Text(
                                                                text = String.format(Locale.US, "%02d", i + 1),
                                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = rowFontSp, fontWeight = FontWeight.Black),
                                                                color = Color(0xFFCCFF00)
                                                            )
                                                            Text(
                                                                text = tTitle,
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = rowFontSp),
                                                                color = Color.White.copy(alpha = 0.90f),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            if (tDur > 0L) {
                                                                Text(
                                                                    text = formatDurationMs(tDur),
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = rowFontSp),
                                                                    color = Color(0xFFFFD84D)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(rowGap)
                                                ) {
                                                    rightCol.forEachIndexed { i, (tTitle, tDur) ->
                                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            Text(
                                                                text = String.format(Locale.US, "%02d", mid + i + 1),
                                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = rowFontSp, fontWeight = FontWeight.Black),
                                                                color = Color(0xFFCCFF00)
                                                            )
                                                            Text(
                                                                text = tTitle,
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = rowFontSp),
                                                                color = Color.White.copy(alpha = 0.90f),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            if (tDur > 0L) {
                                                                Text(
                                                                    text = formatDurationMs(tDur),
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = rowFontSp),
                                                                    color = Color(0xFFFFD84D)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            Column(
                                                modifier = Modifier.fillMaxWidth().weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(rowGap)
                                            ) {
                                                fullTracklist.forEachIndexed { i, (tTitle, tDur) ->
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        Text(
                                                            text = String.format(Locale.US, "%02d", i + 1),
                                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = rowFontSp, fontWeight = FontWeight.Black),
                                                            color = Color(0xFFCCFF00)
                                                        )
                                                        Text(
                                                            text = tTitle,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = rowFontSp),
                                                            color = Color.White.copy(alpha = 0.90f),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (tDur > 0L) {
                                                            Text(
                                                                text = formatDurationMs(tDur),
                                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = rowFontSp),
                                                                color = Color(0xFFFFD84D)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = "DIGITAL AUDIO · ${selectedTrack?.codec ?: "FLAC"} ${selectedTrack?.bitDepth ?: 24}-BIT · ${selectedTrack?.artist?.uppercase(Locale.US).orEmpty()}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.5.sp),
                                        color = Color.White.copy(alpha = 0.68f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        controlsContent = {
            BrutalMechanicalButton(
                onClick = { showBackCover = !showBackCover },
                containerColor = Color(0xFFFFD84D),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                    Text(if (showBackCover) "VIEW FRONT COVER" else "FLIP TO BACK TRACKLIST", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                }
            }

            StudioExportActionRow(
                saveLabel = "SAVE CD PNG",
                accentColor = Color(0xFFCCFF00),
                ultraHd = ultraHd,
                onToggleUltraHd = { ultraHd = it },
                onSaveGallery = {
                    scope.launch {
                        val ok = saveGraphicsLayerToGalleryPng(context, captureLayer, if (showBackCover) "cd_back" else "cd_front", ultraHd)
                        onShowToast(if (ok) "Saved Ultra-HD CD Case PNG to Gallery/BOUNZE!" else "Unable to save")
                    }
                },
                onShare = {
                    scope.launch {
                        val ok = exportGraphicsLayerPng(context, captureLayer, if (showBackCover) "cd_back" else "cd_front", ultraHd)
                        onShowToast(if (ok) "Opening CD Case share sheet..." else "Unable to export")
                    }
                }
            )

            TrackGridPicker(tracks = tracks, selectedTrack = selectedTrack, onPick = { selectedTrack = it })
        }
    )
}

@Composable
private fun MixtapeSideABBuilderTab(
    tracks: List<TrackEntity>,
    bottomInset: Dp,
    onSaveMixtape: (String, List<String>) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var tapeName by remember { mutableStateOf("NIGHT DRIVE VOL. 1") }
    var linerNotes by remember { mutableStateOf("Recorded on CrO2 tape · Side A for dusk, Side B for 2AM.") }
    var tapeLengthMin by remember { mutableIntStateOf(45) }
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
        modifier = Modifier
            .fillMaxSize()
            .brutalElasticOverscroll(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = bottomInset + 28.dp),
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
            val dur = pair.first
            val badgeCol = pair.second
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
    }
}

@Composable
private fun TrackGridPicker(
    tracks: List<TrackEntity>,
    selectedTrack: TrackEntity?,
    onPick: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    if (tracks.isEmpty()) return
    var coverSearch by remember { mutableStateOf("") }
    var showAllGrid by remember { mutableStateOf(false) }

    val filtered = remember(tracks, coverSearch, selectedTrack) {
        val q = coverSearch.trim().lowercase(Locale.US)
        val base = if (q.isBlank()) {
            tracks
        } else {
            tracks.filter { t ->
                t.title.lowercase(Locale.US).contains(q) ||
                    t.artist.lowercase(Locale.US).contains(q) ||
                    t.album.lowercase(Locale.US).contains(q)
            }
        }
        // Keep active selected track pinned first if it matches the query
        if (selectedTrack != null && base.any { it.id == selectedTrack.id }) {
            listOf(selectedTrack) + base.filterNot { it.id == selectedTrack.id }
        } else {
            base
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PICK SOURCE COVER (${filtered.size})",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.inkMuted
            )
            if (filtered.size > 6) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (showAllGrid) Color(0xFFCCFF00) else tokens.palette.surface2)
                        .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                        .clickable { showAllGrid = !showAllGrid }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (showAllGrid) "COMPACT" else "SHOW ALL",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                        color = if (showAllGrid) Color(0xFF111111) else tokens.palette.ink
                    )
                }
            }
        }

        // Instant Cover Search Input (Title / Artist / Album)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.palette.surface)
                .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(16.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (coverSearch.isEmpty()) {
                    Text(
                        text = "Search cover by song, artist, or album…",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = coverSearch,
                    onValueChange = { coverSearch = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelMedium.copy(color = tokens.palette.ink, fontWeight = FontWeight.Bold),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (coverSearch.isNotEmpty()) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Clear",
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier.size(16.dp).clickable { coverSearch = "" }
                )
            }
        }

        val visibleList = if (showAllGrid) filtered.take(36) else filtered.take(6)
        visibleList.chunked(3).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { t ->
                    val isSel = selectedTrack?.id == t.id
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) Color(0xFFCCFF00) else tokens.palette.surface)
                            .border(
                                width = if (isSel) 2.5.dp else 1.5.dp,
                                color = if (isSel) Color(0xFF111111) else tokens.palette.borderColor,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onPick(t) }
                            .padding(4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(7.dp))
                        ) {
                            GenerativeAlbumCover(track = t, size = 96.dp, cornerRadius = 7.dp, modifier = Modifier.fillMaxSize())
                            if (isSel) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF111111)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color(0xFFCCFF00), modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                        Text(
                            text = t.title,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                            color = if (isSel) Color(0xFF111111) else tokens.palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = t.artist,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.5.sp),
                            color = if (isSel) Color(0xFF222222) else tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
