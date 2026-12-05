package com.example.orng.system

import android.app.Presentation
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.hardware.display.DisplayManager
import android.media.MediaRouter
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Display
import android.view.View
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.data.TrackEntity
import com.example.orng.ui.BrutalMechanicalButton
import com.example.orng.ui.OrngPillBadge
import com.example.orng.ui.bouncyClick
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.min

data class CastDeviceItem(
    val id: String,
    val name: String,
    val description: String,
    val isConnected: Boolean,
    val isPresentationDisplay: Boolean
)

data class CastStagePayload(
    val trackTitle: String = "BOUNZE! TV STAGE",
    val trackArtist: String = "Ready to cast local audio or video",
    val stageStyleId: String = "VINYL",
    val activeLyricLine: String = "",
    val artUri: String? = null,
    val isPlaying: Boolean = false,
    val isVideoMode: Boolean = false
)

/**
 * Native Android TV Cast / Chromecast / Wireless Display Manager + Secondary-Display Stage Presentation.
 * Projects the user's chosen BOUNZE! Stage Style (Spinning Vinyl, Cassette, CD Jewel, Bauhaus, etc.),
 * album artwork, and live synced lyrics directly onto connected Cast/Miracast/HDMI TV screens!
 */
object BounzeCastManager {
    private val _devices = MutableStateFlow<List<CastDeviceItem>>(emptyList())
    val devices: StateFlow<List<CastDeviceItem>> = _devices.asStateFlow()

    private val _isCasting = MutableStateFlow(false)
    val isCasting: StateFlow<Boolean> = _isCasting.asStateFlow()

    private val _connectedName = MutableStateFlow("")
    val connectedName: StateFlow<String> = _connectedName.asStateFlow()

    private var activePresentation: BounzeTvStagePresentation? = null
    private var lastPayload: CastStagePayload = CastStagePayload()

    fun refreshDevices(context: Context) {
        val found = mutableListOf<CastDeviceItem>()
        runCatching {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val presDisplays = dm?.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION).orEmpty()
            presDisplays.forEach { disp ->
                found.add(
                    CastDeviceItem(
                        id = "disp_${disp.displayId}",
                        name = disp.name.ifBlank { "TV / Wireless Display" },
                        description = "Secondary TV Stage · Stage Style & Lyrics Ready",
                        isConnected = activePresentation?.display?.displayId == disp.displayId,
                        isPresentationDisplay = true
                    )
                )
            }
        }
        runCatching {
            val mr = context.getSystemService(Context.MEDIA_ROUTER_SERVICE) as? MediaRouter
            if (mr != null) {
                val selected = mr.getSelectedRoute(MediaRouter.ROUTE_TYPE_LIVE_VIDEO)
                val count = mr.routeCount
                for (i in 0 until count) {
                    val r = mr.getRouteAt(i)
                    val name = r.name?.toString()?.trim().orEmpty()
                    if (name.isBlank() || name.equals("Phone", true)) continue
                    if (found.none { it.name.equals(name, true) }) {
                        found.add(
                            CastDeviceItem(
                                id = "route_$i",
                                name = name,
                                description = r.description?.toString()?.ifBlank { "Chromecast / Cast Audio-Video Route" }
                                    ?: "Chromecast / Cast Audio-Video Route",
                                isConnected = selected == r,
                                isPresentationDisplay = r.presentationDisplay != null
                            )
                        )
                    }
                }
            }
        }
        _devices.value = found
        val connected = found.firstOrNull { it.isConnected }
        _isCasting.value = connected != null || activePresentation?.isShowing == true
        _connectedName.value = connected?.name ?: activePresentation?.display?.name.orEmpty()
    }

    fun updateStagePayload(context: Context, payload: CastStagePayload) {
        lastPayload = payload
        activePresentation?.updatePayload(payload)
        // Auto-attach presentation if a wireless TV display is already connected
        if (activePresentation == null) {
            runCatching {
                val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                val disp = dm?.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)?.firstOrNull()
                if (disp != null) {
                    attachPresentation(context, disp)
                }
            }
        }
    }

    fun connectToDevice(context: Context, device: CastDeviceItem) {
        runCatching {
            if (device.id.startsWith("disp_")) {
                val idNum = device.id.removePrefix("disp_").toIntOrNull()
                val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                val disp = dm?.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)?.firstOrNull { it.displayId == idNum }
                if (disp != null) {
                    attachPresentation(context, disp)
                    Toast.makeText(context, "Casting BOUNZE! Stage to ${disp.name}", Toast.LENGTH_SHORT).show()
                }
            } else if (device.id.startsWith("route_")) {
                val idx = device.id.removePrefix("route_").toIntOrNull() ?: return
                val mr = context.getSystemService(Context.MEDIA_ROUTER_SERVICE) as? MediaRouter ?: return
                if (idx in 0 until mr.routeCount) {
                    val route = mr.getRouteAt(idx)
                    mr.selectRoute(MediaRouter.ROUTE_TYPE_LIVE_VIDEO, route)
                    route.presentationDisplay?.let { attachPresentation(context, it) }
                    Toast.makeText(context, "Casting to ${route.name}", Toast.LENGTH_SHORT).show()
                }
            }
        }.onFailure {
            openSystemCastSettings(context)
        }
        refreshDevices(context)
    }

    fun disconnect(context: Context) {
        runCatching { activePresentation?.dismiss() }
        activePresentation = null
        runCatching {
            val mr = context.getSystemService(Context.MEDIA_ROUTER_SERVICE) as? MediaRouter
            mr?.defaultRoute?.let { mr.selectRoute(MediaRouter.ROUTE_TYPE_LIVE_VIDEO, it) }
        }
        _isCasting.value = false
        _connectedName.value = ""
        refreshDevices(context)
    }

    fun openSystemCastSettings(context: Context) {
        val intents = listOf(
            Intent(Settings.ACTION_CAST_SETTINGS),
            Intent("android.settings.WIFI_DISPLAY_SETTINGS"),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in intents) {
            val ok = runCatching {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (ok) return
        }
    }

    private fun attachPresentation(context: Context, display: Display) {
        runCatching { activePresentation?.dismiss() }
        val pres = BounzeTvStagePresentation(context, display, lastPayload)
        runCatching {
            pres.show()
            activePresentation = pres
            _isCasting.value = true
            _connectedName.value = display.name.ifBlank { "TV Stage" }
        }
    }
}

private class BounzeTvStagePresentation(
    outerContext: Context,
    display: Display,
    initialPayload: CastStagePayload
) : Presentation(outerContext, display) {

    private var stageView: TvStageCanvasView? = null
    private var currentPayload = initialPayload

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val view = TvStageCanvasView(context).apply {
            setPayload(currentPayload)
        }
        stageView = view
        setContentView(view)
    }

    fun updatePayload(payload: CastStagePayload) {
        currentPayload = payload
        stageView?.post { stageView?.setPayload(payload) }
    }
}

private class TvStageCanvasView(context: Context) : View(context) {
    private var payload = CastStagePayload()
    private var cachedArtUri: String? = null
    private var cachedBitmap: Bitmap? = null
    private var spinAngle = 0f

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.WHITE
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.parseColor("#CCFF00")
        typeface = Typeface.MONOSPACE
    }
    private val lyricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.parseColor("#FFD84D")
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    fun setPayload(next: CastStagePayload) {
        payload = next
        if (next.artUri != cachedArtUri) {
            cachedArtUri = next.artUri
            cachedBitmap = runCatching {
                val u = next.artUri ?: return@runCatching null
                if (u.startsWith("content://") || u.startsWith("file://")) {
                    context.contentResolver.openInputStream(Uri.parse(u))?.use { com.example.orng.audio.BounzeSafeBitmap.decodeStream(it, 512) }
                } else null
            }.getOrNull()
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat().coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(1f)

        bgPaint.shader = LinearGradient(
            0f, 0f, w, h,
            AColor.parseColor("#0D101B"),
            AColor.parseColor("#1D1433"),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // Render chosen Stage Style (Vinyl / Cassette / Bauhaus / Cover) on the left half of the TV screen
        val stageSize = min(w * 0.38f, h * 0.64f)
        val cx = w * 0.28f
        val cy = h * 0.50f

        if (payload.stageStyleId.contains("VINYL", true) || payload.stageStyleId.contains("DJ", true)) {
            ringPaint.style = Paint.Style.FILL
            ringPaint.color = AColor.parseColor("#14151E")
            canvas.drawCircle(cx, cy, stageSize * 0.52f, ringPaint)
            ringPaint.style = Paint.Style.STROKE
            ringPaint.strokeWidth = 6f
            ringPaint.color = AColor.parseColor("#CCFF00")
            canvas.drawCircle(cx, cy, stageSize * 0.52f, ringPaint)
            ringPaint.strokeWidth = 2f
            ringPaint.color = AColor.argb(60, 255, 255, 255)
            for (r in 1..4) {
                canvas.drawCircle(cx, cy, stageSize * (0.28f + r * 0.055f), ringPaint)
            }
            canvas.save()
            canvas.rotate(spinAngle, cx, cy)
            val artRect = RectF(cx - stageSize * 0.25f, cy - stageSize * 0.25f, cx + stageSize * 0.25f, cy + stageSize * 0.25f)
            cachedBitmap?.let { canvas.drawBitmap(it, null, artRect, null) }
            canvas.restore()
            if (payload.isPlaying) {
                spinAngle = (spinAngle + 1.2f) % 360f
                postInvalidateDelayed(33L)
            }
        } else {
            val cardRect = RectF(cx - stageSize * 0.48f, cy - stageSize * 0.48f, cx + stageSize * 0.48f, cy + stageSize * 0.48f)
            ringPaint.style = Paint.Style.FILL
            ringPaint.color = AColor.parseColor("#CCFF00")
            canvas.drawRoundRect(RectF(cardRect.left + 12f, cardRect.top + 12f, cardRect.right + 12f, cardRect.bottom + 12f), 28f, 28f, ringPaint)
            ringPaint.color = AColor.parseColor("#1A1D2B")
            canvas.drawRoundRect(cardRect, 28f, 28f, ringPaint)
            cachedBitmap?.let { canvas.drawBitmap(it, null, cardRect, null) }
        }

        // Right half: Crisp TV Typography + Stage Badge + Live Synced Lyrics
        val textLeft = w * 0.54f
        titlePaint.textSize = (h * 0.062f).coerceIn(32f, 76f)
        artistPaint.textSize = (h * 0.030f).coerceIn(18f, 38f)
        lyricPaint.textSize = (h * 0.042f).coerceIn(24f, 52f)

        canvas.drawText("BOUNZE! TV · ${payload.stageStyleId.uppercase(Locale.US)}", textLeft, h * 0.28f, artistPaint)
        canvas.drawText(payload.trackTitle.take(32), textLeft, h * 0.40f, titlePaint)
        canvas.drawText(payload.trackArtist.take(38), textLeft, h * 0.48f, artistPaint)
        if (payload.activeLyricLine.isNotBlank()) {
            canvas.drawText(payload.activeLyricLine.take(44), textLeft, h * 0.66f, lyricPaint)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BounzeCastPickerSheet(
    track: TrackEntity?,
    stageStyleId: String,
    activeLyricLine: String,
    isPlaying: Boolean,
    isVideoMode: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    val devices by BounzeCastManager.devices.collectAsState()
    val isCasting by BounzeCastManager.isCasting.collectAsState()
    val connectedName by BounzeCastManager.connectedName.collectAsState()

    LaunchedEffect(Unit) {
        BounzeCastManager.refreshDevices(context)
        BounzeCastManager.updateStagePayload(
            context,
            CastStagePayload(
                trackTitle = track?.title ?: "BOUNZE! TV Stage",
                trackArtist = track?.artist ?: "Local Hi-Res Audio & Video",
                stageStyleId = stageStyleId,
                activeLyricLine = activeLyricLine,
                artUri = track?.artUri,
                isPlaying = isPlaying,
                isVideoMode = isVideoMode
            )
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = tokens.palette.bg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFCCFF00))
                            .border(2.dp, Color(0xFF111111), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isCasting) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                            contentDescription = "Cast to TV",
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "CAST TO TV / CHROMECAST",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                        Text(
                            text = if (isCasting) "Connected to $connectedName · Stage: $stageStyleId" else "Projects chosen Stage Style + Lyrics or Video to TV",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.palette.inkMuted
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.palette.surface2)
                        .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                        .bouncyClick(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                }
            }

            if (devices.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.palette.surface)
                        .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "No active Cast / Wireless Display paired yet",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = tokens.palette.ink
                    )
                    Text(
                        text = "Tap OPEN CAST SETTINGS below to connect your Chromecast, Smart TV, or Wireless Display — BOUNZE! will automatically mirror your chosen Stage Style ($stageStyleId) and synced lyrics to your TV!",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.palette.inkMuted
                    )
                }
            } else {
                devices.forEach { dev ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (dev.isConnected) Color(0xFFCCFF00) else tokens.palette.surface)
                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                            .clickable { BounzeCastManager.connectToDevice(context, dev) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Tv,
                            contentDescription = null,
                            tint = if (dev.isConnected) Color(0xFF111111) else tokens.palette.ink,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dev.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = if (dev.isConnected) Color(0xFF111111) else tokens.palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = dev.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (dev.isConnected) Color(0xFF282B36) else tokens.palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OrngPillBadge(
                            text = if (dev.isConnected) "LIVE" else "CAST",
                            bgColor = Color(0xFF111111),
                            contentColor = Color(0xFFCCFF00),
                            useMono = true
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BrutalMechanicalButton(
                    onClick = { BounzeCastManager.openSystemCastSettings(context) },
                    containerColor = Color(0xFFCCFF00),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Text(
                        text = "OPEN TV CAST SETTINGS",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111)
                    )
                }
                if (isCasting) {
                    BrutalMechanicalButton(
                        onClick = { BounzeCastManager.disconnect(context) },
                        containerColor = Color(0xFFFF6B57),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "STOP",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color.White
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
