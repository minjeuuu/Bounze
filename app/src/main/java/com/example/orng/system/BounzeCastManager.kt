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
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.hardware.display.DisplayManager
import android.media.MediaRouter
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.Display
import android.view.View
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.net.URL
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
    val stageStyleId: String = "VINYL_TURNTABLE",
    val activeLyricLine: String = "",
    val nextLyricLine: String = "",
    val progressFrac: Float = 0f,
    val artUri: String? = null,
    val isPlaying: Boolean = false,
    val isVideoMode: Boolean = false
)

/**
 * Native Android TV Cast / Chromecast / Wireless Display Manager + Secondary-Display Stage Presentation.
 * Projects the user's EXACT chosen BOUNZE! Stage Style (Spinning Vinyl, Cassette, CD Jewel, iPod Classic,
 * Boombox, VU Console, CRT Scope, Swiss/Bauhaus/Riso Poster, etc.), HD artwork, and live synced lyrics
 * onto connected TV screens for local audio, and hands over cleanly to full-screen video when watching video.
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
    private var displayListenerRegistered = false
    private var appContextRef: Context? = null

    private fun ensureDisplayListener(context: Context) {
        if (displayListenerRegistered) return
        val appCtx = context.applicationContext
        appContextRef = appCtx
        runCatching {
            val dm = appCtx.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager ?: return
            dm.registerDisplayListener(
                object : DisplayManager.DisplayListener {
                    override fun onDisplayAdded(displayId: Int) {
                        appContextRef?.let { refreshDevices(it) }
                    }
                    override fun onDisplayRemoved(displayId: Int) {
                        if (activePresentation?.display?.displayId == displayId) {
                            runCatching { activePresentation?.dismiss() }
                            activePresentation = null
                        }
                        appContextRef?.let { refreshDevices(it) }
                    }
                    override fun onDisplayChanged(displayId: Int) {
                        appContextRef?.let { refreshDevices(it) }
                    }
                },
                Handler(Looper.getMainLooper())
            )
            displayListenerRegistered = true
        }
    }

    fun refreshDevices(context: Context) {
        ensureDisplayListener(context)
        val found = mutableListOf<CastDeviceItem>()
        runCatching {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val presDisplays = dm?.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION).orEmpty()
            presDisplays.forEach { disp ->
                found.add(
                    CastDeviceItem(
                        id = "disp_${disp.displayId}",
                        name = disp.name.ifBlank { "TV / Wireless Display" },
                        description = "Secondary TV Stage · Live Stage Style & Lyrics",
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
                                description = r.description?.toString()?.ifBlank { "Chromecast / Wireless TV Route" }
                                    ?: "Chromecast / Wireless TV Route",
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
        ensureDisplayListener(context)
        lastPayload = payload
        // In Video Mode, dismiss the audio-stage Presentation so the TV cleanly mirrors full-screen HD video!
        if (payload.isVideoMode) {
            if (activePresentation != null) {
                runCatching { activePresentation?.dismiss() }
                activePresentation = null
            }
            return
        }
        activePresentation?.updatePayload(payload)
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
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var payload = CastStagePayload()
    private var cachedArtUri: String? = null
    @Volatile
    private var cachedBitmap: Bitmap? = null
    private var spinAngle = 0f
    private var lastBgW = 0f
    private var lastBgH = 0f

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val artPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val clipPath = Path()
    private val workRect = RectF()
    private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.WHITE
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.parseColor("#CCFF00")
        typeface = Typeface.MONOSPACE
    }
    private val lyricPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.parseColor("#FFD84D")
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val nextLyricPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.argb(170, 226, 232, 240)
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    fun setPayload(next: CastStagePayload) {
        payload = next
        if (next.artUri != cachedArtUri) {
            cachedArtUri = next.artUri
            val targetUri = next.artUri
            if (targetUri.isNullOrBlank()) {
                cachedBitmap = null
            } else {
                ioScope.launch {
                    val bmp = runCatching {
                        when {
                            targetUri.startsWith("content://") || targetUri.startsWith("file://") ->
                                context.contentResolver.openInputStream(Uri.parse(targetUri))?.use {
                                    com.example.orng.audio.BounzeSafeBitmap.decodeStream(it, 768)
                                }
                            targetUri.startsWith("http://") || targetUri.startsWith("https://") ->
                                URL(targetUri).openStream().use {
                                    com.example.orng.audio.BounzeSafeBitmap.decodeStream(it, 768)
                                }
                            else -> null
                        }
                    }.getOrNull()
                    if (cachedArtUri == targetUri) {
                        cachedBitmap = bmp
                        postInvalidate()
                    }
                }
            }
        }
        invalidate()
    }

    private fun drawCenterCropBitmap(canvas: Canvas, bmp: Bitmap, dst: RectF) {
        val bw = bmp.width.toFloat().coerceAtLeast(1f)
        val bh = bmp.height.toFloat().coerceAtLeast(1f)
        val scale = maxOf(dst.width() / bw, dst.height() / bh)
        val sw = bw * scale
        val sh = bh * scale
        val left = dst.centerX() - sw * 0.5f
        val top = dst.centerY() - sh * 0.5f
        workRect.set(left, top, left + sw, top + sh)
        canvas.drawBitmap(bmp, null, workRect, artPaint)
    }

    private fun drawWrappedText(canvas: Canvas, text: String, paint: TextPaint, x: Float, y: Float, maxW: Float, maxLines: Int): Float {
        if (text.isBlank()) return y
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxW.toInt().coerceAtLeast(120))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(maxLines)
            .setEllipsize(android.text.TextUtils.TruncateAt.END)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return y + layout.height
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat().coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(1f)

        if (lastBgW != w || lastBgH != h) {
            lastBgW = w; lastBgH = h
            bgPaint.shader = LinearGradient(
                0f, 0f, w, h,
                AColor.parseColor("#0B0D16"),
                AColor.parseColor("#1B1430"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        val stageUpper = payload.stageStyleId.uppercase(Locale.US)
        val telemetry = com.example.orng.audio.AudioAnalysisBus.telemetry.value
        val stageSize = min(w * 0.39f, h * 0.66f)
        val cx = w * 0.27f
        val cy = h * 0.50f

        when {
            stageUpper.contains("VINYL") || stageUpper.contains("DJ") || stageUpper.contains("TURNTABLE") -> {
                val r = stageSize * 0.50f
                fillPaint.color = AColor.parseColor("#0A0B0F")
                canvas.drawCircle(cx, cy, r, fillPaint)
                strokePaint.strokeWidth = 6f
                strokePaint.color = AColor.parseColor("#CCFF00")
                canvas.drawCircle(cx, cy, r, strokePaint)
                strokePaint.strokeWidth = 2f
                strokePaint.color = AColor.argb(46, 255, 255, 255)
                for (g in 1..6) canvas.drawCircle(cx, cy, r * (0.42f + g * 0.082f), strokePaint)
                canvas.save()
                canvas.rotate(spinAngle, cx, cy)
                val labelR = r * 0.38f
                clipPath.reset()
                clipPath.addCircle(cx, cy, labelR, Path.Direction.CW)
                canvas.clipPath(clipPath)
                fillPaint.color = AColor.parseColor("#FFD84D")
                canvas.drawCircle(cx, cy, labelR, fillPaint)
                cachedBitmap?.let { drawCenterCropBitmap(canvas, it, RectF(cx - labelR, cy - labelR, cx + labelR, cy + labelR)) }
                canvas.restore()
                fillPaint.color = AColor.parseColor("#111111")
                canvas.drawCircle(cx, cy, r * 0.06f, fillPaint)
                // Brushed turntable tonearm
                val pivX = cx + r * 0.88f; val pivY = cy - r * 0.78f
                strokePaint.color = AColor.parseColor("#E2E8F0"); strokePaint.strokeWidth = 8f
                val armEndX = cx + r * (if (payload.isPlaying) 0.44f else 0.72f)
                val armEndY = cy + r * 0.16f
                canvas.drawLine(pivX, pivY, armEndX, armEndY, strokePaint)
                fillPaint.color = AColor.parseColor("#FF4D9E")
                canvas.drawCircle(pivX, pivY, 18f, fillPaint)
            }
            stageUpper.contains("CASSETTE") || stageUpper.contains("TAPE") || stageUpper.contains("REEL") || stageUpper.contains("BOOMBOX") -> {
                val shell = RectF(cx - stageSize * 0.54f, cy - stageSize * 0.36f, cx + stageSize * 0.54f, cy + stageSize * 0.36f)
                fillPaint.color = AColor.parseColor("#CCFF00")
                canvas.drawRoundRect(RectF(shell.left + 12f, shell.top + 12f, shell.right + 12f, shell.bottom + 12f), 26f, 26f, fillPaint)
                fillPaint.color = AColor.parseColor("#1A1E2E")
                canvas.drawRoundRect(shell, 26f, 26f, fillPaint)
                strokePaint.color = AColor.WHITE; strokePaint.strokeWidth = 5f
                canvas.drawRoundRect(shell, 26f, 26f, strokePaint)
                // Top artwork label strip
                val label = RectF(shell.left + 26f, shell.top + 22f, shell.right - 26f, shell.top + shell.height() * 0.42f)
                canvas.save()
                clipPath.reset(); clipPath.addRoundRect(label, 14f, 14f, Path.Direction.CW); canvas.clipPath(clipPath)
                fillPaint.color = AColor.parseColor("#FFD84D"); canvas.drawRect(label, fillPaint)
                cachedBitmap?.let { drawCenterCropBitmap(canvas, it, label) }
                canvas.restore()
                // Dual spinning tape reels
                val reelY = shell.top + shell.height() * 0.68f
                val reelR = shell.height() * 0.17f
                listOf(shell.left + shell.width() * 0.30f, shell.right - shell.width() * 0.30f).forEach { rx ->
                    fillPaint.color = AColor.parseColor("#0B0D16")
                    canvas.drawCircle(rx, reelY, reelR, fillPaint)
                    strokePaint.color = AColor.parseColor("#CCFF00"); strokePaint.strokeWidth = 4f
                    canvas.drawCircle(rx, reelY, reelR * 0.66f, strokePaint)
                    for (spoke in 0..2) {
                        val a = Math.toRadians((spinAngle * 1.8f + spoke * 120f).toDouble())
                        canvas.drawLine(rx, reelY, rx + (cos(a) * reelR * 0.62f).toFloat(), reelY + (sin(a) * reelR * 0.62f).toFloat(), strokePaint)
                    }
                }
            }
            stageUpper.contains("CD") || stageUpper.contains("DISC") || stageUpper.contains("JEWEL") -> {
                val r = stageSize * 0.49f
                fillPaint.color = AColor.parseColor("#CBD5E1")
                canvas.drawCircle(cx, cy, r, fillPaint)
                strokePaint.strokeWidth = 10f
                strokePaint.color = AColor.parseColor("#7CD4FF")
                canvas.drawCircle(cx, cy, r * 0.74f, strokePaint)
                strokePaint.color = AColor.parseColor("#FF9DE2")
                canvas.drawCircle(cx, cy, r * 0.56f, strokePaint)
                canvas.save()
                canvas.rotate(spinAngle * 1.4f, cx, cy)
                clipPath.reset(); clipPath.addCircle(cx, cy, r * 0.88f, Path.Direction.CW); canvas.clipPath(clipPath)
                cachedBitmap?.let { drawCenterCropBitmap(canvas, it, RectF(cx - r * 0.88f, cy - r * 0.88f, cx + r * 0.88f, cy + r * 0.88f)) }
                canvas.restore()
                fillPaint.color = AColor.parseColor("#0B0D16")
                canvas.drawCircle(cx, cy, r * 0.16f, fillPaint)
                strokePaint.color = AColor.WHITE; strokePaint.strokeWidth = 4f
                canvas.drawCircle(cx, cy, r * 0.24f, strokePaint)
            }
            stageUpper.contains("IPOD") || stageUpper.contains("CLASSIC") -> {
                val body = RectF(cx - stageSize * 0.36f, cy - stageSize * 0.54f, cx + stageSize * 0.36f, cy + stageSize * 0.54f)
                fillPaint.color = AColor.parseColor("#E5E7EB")
                canvas.drawRoundRect(body, 32f, 32f, fillPaint)
                strokePaint.color = AColor.parseColor("#111111"); strokePaint.strokeWidth = 6f
                canvas.drawRoundRect(body, 32f, 32f, strokePaint)
                val lcd = RectF(body.left + 22f, body.top + 24f, body.right - 22f, body.top + body.height() * 0.46f)
                canvas.save()
                clipPath.reset(); clipPath.addRoundRect(lcd, 14f, 14f, Path.Direction.CW); canvas.clipPath(clipPath)
                fillPaint.color = AColor.parseColor("#111827"); canvas.drawRect(lcd, fillPaint)
                cachedBitmap?.let { drawCenterCropBitmap(canvas, it, lcd) }
                canvas.restore()
                val wheelCy = body.top + body.height() * 0.74f
                val wheelR = body.width() * 0.34f
                fillPaint.color = AColor.WHITE; canvas.drawCircle(cx, wheelCy, wheelR, fillPaint)
                strokePaint.color = AColor.parseColor("#111111"); strokePaint.strokeWidth = 4f; canvas.drawCircle(cx, wheelCy, wheelR, strokePaint)
                fillPaint.color = AColor.parseColor("#CBD5E1"); canvas.drawCircle(cx, wheelCy, wheelR * 0.36f, fillPaint)
            }
            stageUpper.contains("VU") || stageUpper.contains("CRT") || stageUpper.contains("VISUAL") || stageUpper.contains("SPECTRUM") -> {
                val frame = RectF(cx - stageSize * 0.52f, cy - stageSize * 0.46f, cx + stageSize * 0.52f, cy + stageSize * 0.46f)
                fillPaint.color = AColor.parseColor("#11131C")
                canvas.drawRoundRect(frame, 26f, 26f, fillPaint)
                strokePaint.color = AColor.parseColor("#CCFF00"); strokePaint.strokeWidth = 5f
                canvas.drawRoundRect(frame, 26f, 26f, strokePaint)
                val artBox = RectF(frame.left + 24f, frame.top + 24f, frame.right - 24f, frame.top + frame.height() * 0.56f)
                canvas.save()
                clipPath.reset(); clipPath.addRoundRect(artBox, 16f, 16f, Path.Direction.CW); canvas.clipPath(clipPath)
                cachedBitmap?.let { drawCenterCropBitmap(canvas, it, artBox) }
                canvas.restore()
                val barCount = 16
                val barGap = 8f
                val barAreaW = frame.width() - 48f
                val barW = (barAreaW - barGap * (barCount - 1)) / barCount
                val baseY = frame.bottom - 24f
                val maxBarH = frame.height() * 0.30f
                for (b in 0 until barCount) {
                    val lvl = telemetry.fftBins.getOrNull(b % telemetry.fftBins.size.coerceAtLeast(1)) ?: (0.25f + 0.4f * kotlin.math.abs(sin(spinAngle * 0.08f + b)))
                    val bh = (maxBarH * lvl.coerceIn(0.12f, 1f))
                    val bx = frame.left + 24f + b * (barW + barGap)
                    fillPaint.color = if (b % 3 == 0) AColor.parseColor("#FF4D9E") else if (b % 2 == 0) AColor.parseColor("#7CD4FF") else AColor.parseColor("#CCFF00")
                    canvas.drawRoundRect(RectF(bx, baseY - bh, bx + barW, baseY), 6f, 6f, fillPaint)
                }
            }
            else -> {
                val cardRect = RectF(cx - stageSize * 0.48f, cy - stageSize * 0.48f, cx + stageSize * 0.48f, cy + stageSize * 0.48f)
                fillPaint.color = AColor.parseColor("#CCFF00")
                canvas.drawRoundRect(RectF(cardRect.left + 14f, cardRect.top + 14f, cardRect.right + 14f, cardRect.bottom + 14f), 28f, 28f, fillPaint)
                canvas.save()
                clipPath.reset(); clipPath.addRoundRect(cardRect, 28f, 28f, Path.Direction.CW); canvas.clipPath(clipPath)
                fillPaint.color = AColor.parseColor("#1A1D2B")
                canvas.drawRect(cardRect, fillPaint)
                cachedBitmap?.let { drawCenterCropBitmap(canvas, it, cardRect) }
                canvas.restore()
                strokePaint.color = AColor.WHITE; strokePaint.strokeWidth = 5f
                canvas.drawRoundRect(cardRect, 28f, 28f, strokePaint)
            }
        }

        // Right half: Crisp Multi-Line TV Typography + Live Synced Lyrics + Progress Rail
        val textLeft = w * 0.52f
        val textMaxW = w * 0.43f
        artistPaint.textSize = (h * 0.026f).coerceIn(18f, 34f)
        titlePaint.textSize = (h * 0.056f).coerceIn(30f, 68f)
        lyricPaint.textSize = (h * 0.044f).coerceIn(24f, 52f)
        nextLyricPaint.textSize = (h * 0.030f).coerceIn(18f, 34f)

        var y = h * 0.17f
        val cleanStageLabel = payload.stageStyleId.replace('_', ' ').uppercase(Locale.US)
        y = drawWrappedText(canvas, "BOUNZE! TV · $cleanStageLabel", artistPaint, textLeft, y, textMaxW, 1) + 18f
        y = drawWrappedText(canvas, payload.trackTitle, titlePaint, textLeft, y, textMaxW, 2) + 10f
        y = drawWrappedText(canvas, payload.trackArtist, artistPaint, textLeft, y, textMaxW, 1) + 34f

        // Live progress rail
        val barRect = RectF(textLeft, y, textLeft + textMaxW, y + 12f)
        fillPaint.color = AColor.argb(65, 255, 255, 255)
        canvas.drawRoundRect(barRect, 6f, 6f, fillPaint)
        fillPaint.color = AColor.parseColor("#CCFF00")
        canvas.drawRoundRect(RectF(barRect.left, barRect.top, barRect.left + textMaxW * payload.progressFrac.coerceIn(0.02f, 1f), barRect.bottom), 6f, 6f, fillPaint)
        y += 42f

        if (payload.activeLyricLine.isNotBlank()) {
            y = drawWrappedText(canvas, payload.activeLyricLine, lyricPaint, textLeft, y, textMaxW, 3) + 16f
            if (payload.nextLyricLine.isNotBlank()) {
                drawWrappedText(canvas, payload.nextLyricLine, nextLyricPaint, textLeft, y, textMaxW, 2)
            }
        }

        if (payload.isPlaying) {
            spinAngle = (spinAngle + 1.25f) % 360f
            postInvalidateDelayed(33L)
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
        sheetMaxWidth = 620.dp,
        containerColor = tokens.palette.bg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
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
}
