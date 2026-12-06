package com.example.orng.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.orng.audio.BounzeSafeBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

enum class ReplayShareLayout(val id: String, val label: String, val tag: String) {
    VINYL_MAGAZINE("VINYL_MAGAZINE", "VINYL ZINE", "EDITORIAL"),
    BENTO_GRID("BENTO_GRID", "CARTOON POP", "COMIC"),
    HOLO_CARD("HOLO_CARD", "HOLO TCG", "COLLECTOR"),
    RECEIPT_STRIP("RECEIPT_STRIP", "ZINE RECEIPT", "SHOP"),
    AUDIO_DNA("AUDIO_DNA", "AUDIO DNA", "POSTER")
}

private enum class CanvasBounzyPose {
    SINGING, PARTY, CROWN, DJ, SHADES, HEART, WINK
}

private data class ReplayExportFonts(
    val display: Typeface,
    val headline: Typeface,
    val mono: Typeface,
    val body: Typeface
)

private data class ReplayArtworkBundle(
    val trackArtById: Map<String, Bitmap> = emptyMap()
) {
    fun recycleAll() {
        trackArtById.values.forEach { runCatching { if (!it.isRecycled) it.recycle() } }
    }
}

/**
 * High-Resolution (1080×1920) Editorial Neo-Brutalist BOUNZE! Replay Image (PNG)
 * & Cinematic 30fps Animated Story Video (MP4) Exporter.
 *
 * Uses authentic bundled brand fonts (Archivo Black, Unbounded, JetBrains Mono, Plus Jakarta Sans),
 * real cropped Album Cover artwork, native vector Bounzy mascot animations, jagged thermal receipts,
 * auto-fitted typography with zero overlap, and MediaStore Gallery + Instagram Story sharing.
 */
object BounzeReplayStoryExporter {

    private const val IG_PACKAGE = "com.instagram.android"
    private const val IG_STORY_ACTION = "com.instagram.share.ADD_TO_STORY"

    private val INK = AColor.parseColor("#111111")
    private val CREAM = AColor.parseColor("#FFFDF5")
    private val LIME = AColor.parseColor("#CCFF00")
    private val PINK = AColor.parseColor("#FF4D9E")
    private val SOFT_PINK = AColor.parseColor("#FF9DE2")
    private val CYAN = AColor.parseColor("#7CD4FF")
    private val GOLD = AColor.parseColor("#FFD84D")
    private val LILAC = AColor.parseColor("#C7B8FF")
    private val CORAL = AColor.parseColor("#FF6B57")

    private fun loadFonts(context: Context?): ReplayExportFonts {
        val fallbackBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val fallbackMono = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        if (context == null) {
            return ReplayExportFonts(fallbackBold, fallbackBold, fallbackMono, fallbackBold)
        }
        val display = runCatching { ResourcesCompat.getFont(context, R.font.archivo_black) }.getOrNull() ?: fallbackBold
        val headline = runCatching { ResourcesCompat.getFont(context, R.font.unbounded) }.getOrNull()
            ?: runCatching { ResourcesCompat.getFont(context, R.font.bricolage_grotesque) }.getOrNull()
            ?: display
        val mono = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull() ?: fallbackMono
        val body = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) }.getOrNull() ?: fallbackBold
        return ReplayExportFonts(display, headline, mono, body)
    }

    private fun decodeTrackBitmap(context: Context, uriStr: String?, maxDim: Int = 420): Bitmap? {
        if (uriStr.isNullOrBlank()) return null
        return runCatching {
            val bytes: ByteArray? = when {
                uriStr.startsWith("content://") || uriStr.startsWith("file://") -> {
                    context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { it.readBytes() }
                }
                uriStr.startsWith("http://") || uriStr.startsWith("https://") -> {
                    val conn = (URL(uriStr).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 3500
                        readTimeout = 3500
                        instanceFollowRedirects = true
                    }
                    try {
                        if (conn.responseCode in 200..299) conn.inputStream.use { it.readBytes() } else null
                    } finally {
                        conn.disconnect()
                    }
                }
                else -> null
            }
            if (bytes == null || bytes.isEmpty()) return@runCatching null
            BounzeSafeBitmap.decodeByteArray(bytes, maxPx = maxDim)
        }.getOrNull()
    }

    private fun loadArtworkBundle(context: Context, data: BounzeReplayData): ReplayArtworkBundle {
        val map = LinkedHashMap<String, Bitmap>()
        data.topTracks.take(5).forEachIndexed { idx, (track, _) ->
            if (!map.containsKey(track.id)) {
                val bmp = decodeTrackBitmap(context, track.artUri, maxDim = if (idx == 0) 640 else 420)
                if (bmp != null) map[track.id] = bmp
            }
        }
        return ReplayArtworkBundle(map)
    }

    fun renderStoryBitmap(
        data: BounzeReplayData,
        layout: ReplayShareLayout,
        cardIndex: Int = -1,
        width: Int = 1080,
        height: Int = 1920,
        context: Context? = null
    ): Bitmap {
        val fonts = loadFonts(context)
        val art = if (context != null) loadArtworkBundle(context, data) else ReplayArtworkBundle()
        try {
            val bmp = Bitmap.createBitmap((width).coerceAtLeast(1), (height).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawStoryFrame(
                canvas = canvas,
                data = data,
                layout = layout,
                cardIndex = cardIndex,
                animPhase = 0.65f,
                w = width.toFloat(),
                h = height.toFloat(),
                fonts = fonts,
                art = art,
                isStaticExport = true
            )
            return bmp
        } finally {
            art.recycleAll()
        }
    }

    private fun drawStoryFrame(
        canvas: Canvas,
        data: BounzeReplayData,
        layout: ReplayShareLayout,
        cardIndex: Int,
        animPhase: Float,
        w: Float,
        h: Float,
        fonts: ReplayExportFonts,
        art: ReplayArtworkBundle,
        isStaticExport: Boolean
    ) {
        val s = w / 1080f
        // Distinct Neo-Brutalist Print-Zine Theme per Replay Period (Weekly / Monthly / Quarterly / Yearly)
        val periodPrimary = runCatching { AColor.parseColor(data.themePackHex) }.getOrDefault(AColor.parseColor("#CCFF00"))
        val periodSecondary = runCatching { AColor.parseColor(data.themeSecondaryHex) }.getOrDefault(AColor.parseColor("#FF4D9E"))
        val (bgTop, bgBottom, isLightBg) = when (layout) {
            ReplayShareLayout.VINYL_MAGAZINE -> when (data.period) {
                ReplayPeriod.WEEKLY -> Triple(AColor.parseColor("#FFFDF5"), AColor.parseColor("#F5F9D8"), true)
                ReplayPeriod.MONTHLY -> Triple(AColor.parseColor("#FFF6E8"), AColor.parseColor("#FFE4C2"), true)
                ReplayPeriod.QUARTERLY -> Triple(AColor.parseColor("#EEF7FF"), AColor.parseColor("#D5EAFF"), true)
                ReplayPeriod.YEARLY, ReplayPeriod.ALL_TIME -> Triple(AColor.parseColor("#FFFDF2"), AColor.parseColor("#FFF0B8"), true)
            }
            ReplayShareLayout.HOLO_CARD -> Triple(periodPrimary, periodSecondary, true)
            ReplayShareLayout.BENTO_GRID -> when (data.period) {
                ReplayPeriod.WEEKLY -> Triple(AColor.parseColor("#FFFBF0"), AColor.parseColor("#F4F8DC"), true)
                ReplayPeriod.MONTHLY -> Triple(AColor.parseColor("#FFF6E5"), AColor.parseColor("#FFE8CC"), true)
                ReplayPeriod.QUARTERLY -> Triple(AColor.parseColor("#F0F7FF"), AColor.parseColor("#DCEEFF"), true)
                ReplayPeriod.YEARLY, ReplayPeriod.ALL_TIME -> Triple(AColor.parseColor("#FFF8DC"), AColor.parseColor("#FFEDB2"), true)
            }
            ReplayShareLayout.RECEIPT_STRIP -> Triple(periodPrimary, AColor.parseColor("#FFFBF0"), true)
            ReplayShareLayout.AUDIO_DNA -> Triple(AColor.parseColor("#0D101B"), AColor.parseColor("#1D1433"), false)
        }
        canvas.drawRect(0f, 0f, w, h, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h, bgTop, bgBottom, Shader.TileMode.CLAMP)
        })

        // 1. Neo-Brutalist Print-Zine Drafting Grid
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLightBg) AColor.argb(30, 17, 17, 17) else AColor.argb(24, 255, 255, 255)
            strokeWidth = 2.2f * s
        }
        val step = 64f * s
        var gx = 0f
        while (gx <= w) {
            canvas.drawLine(gx, 0f, gx, h, gridPaint)
            gx += step
        }
        var gy = 0f
        while (gy <= h) {
            canvas.drawLine(0f, gy, w, gy, gridPaint)
            gy += step
        }

        // 2. Graphic Corner Halftone Dot Clusters
        val dotA = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLightBg) AColor.argb(46, 17, 17, 17) else periodPrimary
        }
        val dotB = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = periodSecondary
        }
        val dStep = 28f * s
        for (r in 0 until 6) {
            for (c in 0 until (6 - r)) {
                val rad = (4.5f + (5 - r) * 1.15f) * s
                canvas.drawCircle(28f * s + c * dStep, 28f * s + r * dStep, rad, dotA)
                canvas.drawCircle(w - 28f * s - c * dStep, h - 28f * s - r * dStep, rad, dotB)
            }
        }

        // 3. Subtle Rotating Graphic Sunburst Rays behind focal hero
        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLightBg) AColor.argb(24, 255, 255, 255) else AColor.argb(18, 204, 255, 0)
        }
        val rayCx = w * 0.5f
        val rayCy = h * 0.42f
        val rayMax = h * 0.72f
        for (i in 0 until 12) {
            val a1 = animPhase * 0.9f + (i * 2f * PI.toFloat() / 12f)
            val a2 = a1 + (PI.toFloat() / 22f)
            val p = Path().apply {
                moveTo(rayCx, rayCy)
                lineTo(rayCx + cos(a1) * rayMax, rayCy + sin(a1) * rayMax)
                lineTo(rayCx + cos(a2) * rayMax, rayCy + sin(a2) * rayMax)
                close()
            }
            canvas.drawPath(p, rayPaint)
        }

        // 4. Layout Dispatch
        when (layout) {
            ReplayShareLayout.VINYL_MAGAZINE -> drawVinylMagazineStory(canvas, data, animPhase, w, h, s, fonts, art, isStaticExport)
            ReplayShareLayout.HOLO_CARD -> drawHoloCardStory(canvas, data, cardIndex, animPhase, w, h, s, fonts, art, isStaticExport)
            ReplayShareLayout.BENTO_GRID -> drawBentoGridStory(canvas, data, animPhase, w, h, s, fonts, art, isStaticExport)
            ReplayShareLayout.RECEIPT_STRIP -> drawReceiptStory(canvas, data, animPhase, w, h, s, fonts, art)
            ReplayShareLayout.AUDIO_DNA -> drawAudioDnaStory(canvas, data, animPhase, w, h, s, fonts, art, isStaticExport)
        }

        // 5. Crisp Editorial Brand Footer Watermark (safe above bottom IG UI)
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono
            color = if (isLightBg) INK else AColor.argb(215, 255, 255, 255)
            textSize = 23f * s
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText(
            "BOUNZE! REPLAY ${data.yearLabel}  ·  ${data.periodLabel.uppercase(Locale.US)} EDITION",
            w * 0.5f,
            h - 46f * s,
            footerPaint
        )
    }

    private fun drawBrutalBox(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        fillColor: Int,
        borderColor: Int = INK,
        borderWidth: Float = 8f,
        shadowOffset: Float = 14f,
        shadowColor: Int = borderColor
    ) {
        if (shadowOffset > 0f) {
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = shadowColor
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(
                RectF(rect.left + shadowOffset, rect.top + shadowOffset, rect.right + shadowOffset, rect.bottom + shadowOffset),
                radius, radius, shadowPaint
            )
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(rect, radius, radius, fillPaint)
        if (borderWidth > 0f) {
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = borderColor
                style = Paint.Style.STROKE
                strokeWidth = borderWidth
            }
            canvas.drawRoundRect(rect, radius, radius, strokePaint)
        }
    }

    private fun drawBrutalPill(
        canvas: Canvas,
        left: Float,
        top: Float,
        text: String,
        bgColor: Int,
        textColor: Int,
        monoTypeface: Typeface,
        s: Float,
        textSizeSp: Float = 24f,
        borderColor: Int = INK
    ): Float {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoTypeface
            color = textColor
            textSize = textSizeSp * s
            letterSpacing = 0.05f
        }
        val tw = tp.measureText(text)
        val padH = 24f * s
        val pillH = 54f * s
        val rect = RectF(left, top, left + tw + padH * 2f, top + pillH)
        drawBrutalBox(canvas, rect, 16f * s, bgColor, borderColor, 4.5f * s, 7f * s)
        val fm = tp.fontMetrics
        val baseline = rect.centerY() - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(text, left + padH, baseline, tp)
        return rect.width()
    }

    private fun fitTextPaint(
        text: String,
        maxWidth: Float,
        typeface: Typeface,
        maxSizePx: Float,
        minSizePx: Float,
        color: Int
    ): TextPaint {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.color = color
            this.textSize = maxSizePx
        }
        while (tp.textSize > minSizePx && tp.measureText(text) > maxWidth) {
            tp.textSize -= 2f
        }
        return tp
    }

    private fun drawClippedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        paint: TextPaint
    ) {
        val safeW = maxWidth.coerceAtLeast(24f)
        val ellipsized = TextUtils.ellipsize(text, paint, safeW, TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipsized, x, y, paint)
    }

    private fun drawFramedAlbumCover(
        canvas: Canvas,
        bmp: Bitmap?,
        rect: RectF,
        radius: Float,
        s: Float,
        fallbackColor: Int = PINK,
        fallbackInitial: String = "B",
        displayTypeface: Typeface
    ) {
        // Hard Neo-Brutal shadow
        canvas.drawRoundRect(
            RectF(rect.left + 9f * s, rect.top + 9f * s, rect.right + 9f * s, rect.bottom + 9f * s),
            radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK }
        )
        canvas.save()
        val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        canvas.clipPath(clipPath)
        if (bmp != null && !bmp.isRecycled) {
            val bw = bmp.width
            val bh = bmp.height
            val side = min(bw, bh)
            val sx = (bw - side) / 2
            val sy = (bh - side) / 2
            canvas.drawBitmap(bmp, Rect(sx, sy, sx + side, sy + side), rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            canvas.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fallbackColor })
            val initP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = displayTypeface
                color = INK
                textSize = rect.height() * 0.46f
                textAlign = Paint.Align.CENTER
            }
            val fm = initP.fontMetrics
            canvas.drawText(fallbackInitial.uppercase(Locale.US), rect.centerX(), rect.centerY() - (fm.ascent + fm.descent) * 0.5f, initP)
        }
        canvas.restore()
        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK
            style = Paint.Style.STROKE
            strokeWidth = 6f * s
        })
    }

    /**
     * Full Expressive Official Cartoon Bounzy rendered natively onto Android Canvas
     * Features articulated rubber-hose arms & legs, chunky studio headphones, expressive cartoon faces,
     * and mood-specific cartoon props (crown, karaoke mic, shades, DJ vinyl, music notes & sparkles).
     */
    private fun drawCanvasBounzy(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        sizePx: Float,
        animPhase: Float,
        bodyColor: Int = LIME,
        earcupColor: Int = PINK,
        lightRim: Boolean = false,
        pose: CanvasBounzyPose = CanvasBounzyPose.PARTY
    ) {
        val u = sizePx
        val wave = sin(animPhase * 2f * PI.toFloat())
        val cosW = cos(animPhase * 2f * PI.toFloat())
        val bob = -abs(wave) * u * 0.085f
        val y = cy + bob
        val strokeW = (u * 0.052f).coerceAtLeast(3.2f)

        val inkStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val rimStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = CREAM
            style = Paint.Style.STROKE
            strokeWidth = strokeW * 1.75f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        fun drawLimb(x1: Float, y1: Float, mx: Float, my: Float, x2: Float, y2: Float) {
            val p = Path().apply { moveTo(x1, y1); quadTo(mx, my, x2, y2) }
            if (lightRim) canvas.drawPath(p, rimStroke)
            canvas.drawPath(p, inkStroke)
        }

        // 1. Dynamic elastic ground shadow
        val shadowScale = 1f - abs(wave) * 0.22f
        canvas.drawOval(
            RectF(cx - u * 0.30f * shadowScale, cy + u * 0.35f, cx + u * 0.30f * shadowScale, cy + u * 0.44f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.argb(if (lightRim) 110 else 80, 17, 17, 17) }
        )

        val bw = u * 0.56f
        val bh = u * 0.46f
        val bodyRect = RectF(cx - bw * 0.5f, y - bh * 0.5f, cx + bw * 0.5f, y + bh * 0.5f)

        // 2. Articulated rubber-hose legs + chunky sneaker feet
        val lHipX = cx - bw * 0.23f
        val rHipX = cx + bw * 0.23f
        val hipY = bodyRect.bottom - u * 0.03f
        val lFootX = lHipX - u * 0.07f + wave * u * 0.04f
        val rFootX = rHipX + u * 0.07f - wave * u * 0.04f
        val lFootY = cy + u * 0.36f - (if (wave > 0f) wave * u * 0.05f else 0f)
        val rFootY = cy + u * 0.36f - (if (wave < 0f) -wave * u * 0.05f else 0f)
        drawLimb(lHipX, hipY, lHipX - u * 0.05f, (hipY + lFootY) * 0.5f, lFootX, lFootY)
        drawLimb(rHipX, hipY, rHipX + u * 0.05f, (hipY + rFootY) * 0.5f, rFootX, rFootY)
        val shoeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = earcupColor }
        val shoeL = RectF(lFootX - u * 0.08f, lFootY - u * 0.035f, lFootX + u * 0.05f, lFootY + u * 0.045f)
        val shoeR = RectF(rFootX - u * 0.05f, rFootY - u * 0.035f, rFootX + u * 0.08f, rFootY + u * 0.045f)
        canvas.drawRoundRect(shoeL, u * 0.03f, u * 0.03f, shoeFill)
        canvas.drawRoundRect(shoeL, u * 0.03f, u * 0.03f, inkStroke)
        canvas.drawRoundRect(shoeR, u * 0.03f, u * 0.03f, shoeFill)
        canvas.drawRoundRect(shoeR, u * 0.03f, u * 0.03f, inkStroke)

        // 3. Articulated rubber-hose arms reacting to the cartoon pose
        val lShX = bodyRect.left + u * 0.02f
        val rShX = bodyRect.right - u * 0.02f
        val shY = y + bh * 0.04f
        when (pose) {
            CanvasBounzyPose.PARTY, CanvasBounzyPose.CROWN -> {
                val lHandX = cx - u * 0.43f
                val lHandY = y - u * 0.22f + wave * u * 0.06f
                val rHandX = cx + u * 0.43f
                val rHandY = y - u * 0.24f - wave * u * 0.06f
                drawLimb(lShX, shY, lShX - u * 0.14f, shY - u * 0.06f, lHandX, lHandY)
                drawLimb(rShX, shY, rShX + u * 0.14f, shY - u * 0.06f, rHandX, rHandY)
                canvas.drawCircle(lHandX, lHandY, u * 0.048f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM })
                canvas.drawCircle(lHandX, lHandY, u * 0.048f, inkStroke)
                canvas.drawCircle(rHandX, rHandY, u * 0.048f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM })
                canvas.drawCircle(rHandX, rHandY, u * 0.048f, inkStroke)
            }
            CanvasBounzyPose.SINGING -> {
                val lHandX = cx - u * 0.42f
                val lHandY = y - u * 0.16f + wave * u * 0.05f
                val rHandX = cx + u * 0.36f
                val rHandY = y + u * 0.05f - wave * u * 0.03f
                drawLimb(lShX, shY, lShX - u * 0.13f, shY - u * 0.04f, lHandX, lHandY)
                drawLimb(rShX, shY, rShX + u * 0.12f, shY + u * 0.06f, rHandX, rHandY)
                // Studio karaoke microphone in right hand
                val micHeadX = rHandX + u * 0.04f
                val micHeadY = rHandY - u * 0.12f
                canvas.drawLine(rHandX, rHandY + u * 0.03f, micHeadX, micHeadY, Paint(inkStroke).apply { strokeWidth = strokeW * 1.15f })
                canvas.drawCircle(micHeadX, micHeadY, u * 0.068f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.parseColor("#E2E8F0") })
                canvas.drawCircle(micHeadX, micHeadY, u * 0.068f, inkStroke)
                canvas.drawCircle(lHandX, lHandY, u * 0.045f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM })
                canvas.drawCircle(lHandX, lHandY, u * 0.045f, inkStroke)
            }
            CanvasBounzyPose.DJ -> {
                val lHandX = cx - u * 0.40f
                val lHandY = y + u * 0.12f + wave * u * 0.04f
                val rHandX = cx + u * 0.42f
                val rHandY = y - u * 0.18f - wave * u * 0.05f
                drawLimb(lShX, shY, lShX - u * 0.12f, shY + u * 0.05f, lHandX, lHandY)
                drawLimb(rShX, shY, rShX + u * 0.14f, shY - u * 0.05f, rHandX, rHandY)
                canvas.drawCircle(lHandX, lHandY, u * 0.045f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM })
                canvas.drawCircle(lHandX, lHandY, u * 0.045f, inkStroke)
                canvas.drawCircle(rHandX, rHandY, u * 0.045f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM })
                canvas.drawCircle(rHandX, rHandY, u * 0.045f, inkStroke)
            }
            else -> {
                val lHandX = cx - u * 0.40f
                val lHandY = y + u * 0.10f
                val rHandX = cx + u * 0.42f
                val rHandY = y - u * 0.18f + wave * u * 0.05f
                drawLimb(lShX, shY, lShX - u * 0.12f, shY + u * 0.08f, lHandX, lHandY)
                drawLimb(rShX, shY, rShX + u * 0.13f, shY - u * 0.04f, rHandX, rHandY)
                canvas.drawCircle(lHandX, lHandY, u * 0.045f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM })
                canvas.drawCircle(lHandX, lHandY, u * 0.045f, inkStroke)
                canvas.drawCircle(rHandX, rHandY, u * 0.045f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM })
                canvas.drawCircle(rHandX, rHandY, u * 0.045f, inkStroke)
            }
        }

        // 4. Chunky Studio Headphone Arch + Body + Earcups (tilted playfully with groove!)
        canvas.save()
        canvas.rotate(wave * 5.5f, cx, y)

        val archRect = RectF(cx - bw * 0.62f, bodyRect.top - bh * 0.30f, cx + bw * 0.62f, bodyRect.bottom + bh * 0.14f)
        if (lightRim) canvas.drawArc(archRect, 188f, 164f, false, rimStroke)
        canvas.drawArc(archRect, 188f, 164f, false, Paint(inkStroke).apply { strokeWidth = strokeW * 1.38f })
        canvas.drawArc(archRect, 192f, 156f, false, Paint(inkStroke).apply { color = CYAN; strokeWidth = strokeW * 0.46f })

        val rCorner = u * 0.18f
        canvas.drawRoundRect(
            RectF(bodyRect.left + u * 0.05f, bodyRect.top + u * 0.05f, bodyRect.right + u * 0.05f, bodyRect.bottom + u * 0.05f),
            rCorner, rCorner, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK }
        )
        canvas.drawRoundRect(bodyRect, rCorner, rCorner, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bodyColor })
        canvas.drawRoundRect(bodyRect, rCorner, rCorner, inkStroke)
        // Top studio gloss slash
        canvas.drawLine(
            bodyRect.left + bw * 0.18f, bodyRect.top + bh * 0.15f,
            bodyRect.left + bw * 0.46f, bodyRect.top + bh * 0.15f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.argb(175, 255, 255, 255); strokeWidth = strokeW * 0.7f; strokeCap = Paint.Cap.ROUND }
        )

        // Chunky dual neon earcups
        val cupW = u * 0.15f
        val cupH = u * 0.26f
        val leftCup = RectF(bodyRect.left - cupW * 0.72f, y - cupH * 0.5f, bodyRect.left + cupW * 0.28f, y + cupH * 0.5f)
        val rightCup = RectF(bodyRect.right - cupW * 0.28f, y - cupH * 0.5f, bodyRect.right + cupW * 0.72f, y + cupH * 0.5f)
        canvas.drawRoundRect(leftCup, u * 0.06f, u * 0.06f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = earcupColor })
        canvas.drawRoundRect(leftCup, u * 0.06f, u * 0.06f, inkStroke)
        canvas.drawRoundRect(rightCup, u * 0.06f, u * 0.06f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CYAN })
        canvas.drawRoundRect(rightCup, u * 0.06f, u * 0.06f, inkStroke)

        // 5. Expressive Cartoon Eyes & Mouth per Pose
        val eyeY = y - bh * 0.06f
        val eyeSep = bw * 0.20f
        val eyeR = u * 0.056f
        val eyeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK }
        val glintFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.WHITE }

        when (pose) {
            CanvasBounzyPose.SHADES -> {
                val shadeL = RectF(cx - eyeSep - eyeR * 1.6f, eyeY - eyeR * 1.15f, cx - eyeSep * 0.15f, eyeY + eyeR * 1.25f)
                val shadeR = RectF(cx + eyeSep * 0.15f, eyeY - eyeR * 1.15f, cx + eyeSep + eyeR * 1.6f, eyeY + eyeR * 1.25f)
                canvas.drawRoundRect(shadeL, u * 0.03f, u * 0.03f, eyeFill)
                canvas.drawRoundRect(shadeR, u * 0.03f, u * 0.03f, eyeFill)
                canvas.drawLine(shadeL.right, eyeY - eyeR * 0.3f, shadeR.left, eyeY - eyeR * 0.3f, inkStroke)
                val shineP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CYAN; strokeWidth = strokeW * 0.5f; strokeCap = Paint.Cap.ROUND }
                canvas.drawLine(shadeL.left + u * 0.025f, shadeL.bottom - u * 0.03f, shadeL.right - u * 0.035f, shadeL.top + u * 0.025f, shineP)
                canvas.drawLine(shadeR.left + u * 0.025f, shadeR.bottom - u * 0.03f, shadeR.right - u * 0.035f, shadeR.top + u * 0.025f, shineP)
            }
            CanvasBounzyPose.HEART -> {
                val heartFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PINK }
                listOf(cx - eyeSep, cx + eyeSep).forEach { ex ->
                    canvas.drawCircle(ex - eyeR * 0.42f, eyeY - eyeR * 0.2f, eyeR * 0.62f, heartFill)
                    canvas.drawCircle(ex + eyeR * 0.42f, eyeY - eyeR * 0.2f, eyeR * 0.62f, heartFill)
                    val tri = Path().apply {
                        moveTo(ex - eyeR * 1.0f, eyeY)
                        lineTo(ex + eyeR * 1.0f, eyeY)
                        lineTo(ex, eyeY + eyeR * 1.15f)
                        close()
                    }
                    canvas.drawPath(tri, heartFill)
                }
            }
            CanvasBounzyPose.WINK, CanvasBounzyPose.CROWN -> {
                canvas.drawCircle(cx - eyeSep, eyeY, eyeR, eyeFill)
                canvas.drawCircle(cx - eyeSep - eyeR * 0.28f, eyeY - eyeR * 0.28f, eyeR * 0.36f, glintFill)
                val winkP = Path().apply {
                    moveTo(cx + eyeSep - eyeR, eyeY + eyeR * 0.15f)
                    quadTo(cx + eyeSep, eyeY - eyeR * 0.95f, cx + eyeSep + eyeR, eyeY + eyeR * 0.15f)
                }
                canvas.drawPath(winkP, inkStroke)
            }
            CanvasBounzyPose.PARTY -> {
                // Sparkly hype star eyes
                listOf(cx - eyeSep, cx + eyeSep).forEach { ex ->
                    drawBurstStar(canvas, ex, eyeY, eyeR * 1.25f, INK, GOLD, strokeW * 0.35f)
                }
            }
            else -> {
                canvas.drawCircle(cx - eyeSep, eyeY, eyeR, eyeFill)
                canvas.drawCircle(cx + eyeSep, eyeY, eyeR, eyeFill)
                canvas.drawCircle(cx - eyeSep - eyeR * 0.28f, eyeY - eyeR * 0.28f, eyeR * 0.36f, glintFill)
                canvas.drawCircle(cx + eyeSep - eyeR * 0.28f, eyeY - eyeR * 0.28f, eyeR * 0.36f, glintFill)
            }
        }

        // Rosy blush cheeks
        val blush = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SOFT_PINK }
        canvas.drawCircle(cx - bw * 0.31f, y + bh * 0.10f, u * 0.042f, blush)
        canvas.drawCircle(cx + bw * 0.31f, y + bh * 0.10f, u * 0.042f, blush)

        // Expressive cartoon mouth
        val mouthY = y + bh * 0.16f
        if (pose == CanvasBounzyPose.SINGING || pose == CanvasBounzyPose.PARTY) {
            val openMouth = Path().apply {
                moveTo(cx - bw * 0.16f, mouthY - bh * 0.04f)
                lineTo(cx + bw * 0.16f, mouthY - bh * 0.04f)
                quadTo(cx, mouthY + bh * 0.26f, cx - bw * 0.16f, mouthY - bh * 0.04f)
                close()
            }
            canvas.drawPath(openMouth, eyeFill)
            canvas.drawCircle(cx, mouthY + bh * 0.09f, u * 0.036f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PINK })
        } else {
            canvas.drawArc(
                RectF(cx - bw * 0.17f, y - bh * 0.01f, cx + bw * 0.17f, y + bh * 0.24f),
                14f, 152f, false, inkStroke
            )
        }

        // 6. Pose-Specific Cartoon Crown / Floating Props
        if (pose == CanvasBounzyPose.CROWN) {
            val crownY = bodyRect.top - bh * 0.22f
            val crown = Path().apply {
                moveTo(cx - u * 0.17f, crownY + u * 0.11f)
                lineTo(cx - u * 0.20f, crownY - u * 0.05f)
                lineTo(cx - u * 0.07f, crownY + u * 0.03f)
                lineTo(cx, crownY - u * 0.11f)
                lineTo(cx + u * 0.07f, crownY + u * 0.03f)
                lineTo(cx + u * 0.20f, crownY - u * 0.05f)
                lineTo(cx + u * 0.17f, crownY + u * 0.11f)
                close()
            }
            canvas.drawPath(crown, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD })
            canvas.drawPath(crown, Paint(inkStroke).apply { strokeWidth = strokeW * 0.8f })
        }
        canvas.restore()

        // 7. Orbiting floating music notes / DJ vinyl beside Bounzy
        if (pose == CanvasBounzyPose.DJ) {
            val vx = cx - u * 0.42f + cosW * u * 0.03f
            val vy = y - u * 0.22f + wave * u * 0.04f
            canvas.drawCircle(vx, vy, u * 0.095f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK })
            canvas.drawCircle(vx, vy, u * 0.095f, Paint(inkStroke).apply { color = LIME; strokeWidth = strokeW * 0.45f })
            canvas.drawCircle(vx, vy, u * 0.035f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PINK })
        } else if (pose == CanvasBounzyPose.SINGING || pose == CanvasBounzyPose.PARTY) {
            drawFloatingMusicNote(canvas, cx - u * 0.42f, y - u * 0.34f - abs(wave) * u * 0.05f, u * 0.16f, GOLD)
            drawFloatingMusicNote(canvas, cx + u * 0.40f, y - u * 0.30f + abs(wave) * u * 0.04f, u * 0.14f, CYAN)
        }
    }

    private fun drawBurstStar(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        fillColor: Int,
        strokeColor: Int = INK,
        strokeW: Float = 4f
    ) {
        val p = Path()
        val pts = 10
        for (i in 0 until pts) {
            val ang = (i * PI / 5.0) - PI * 0.5
            val r = if (i % 2 == 0) radius else radius * 0.46f
            val px = cx + (cos(ang) * r).toFloat()
            val py = cy + (sin(ang) * r).toFloat()
            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
        }
        p.close()
        canvas.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor })
        if (strokeW > 0f) {
            canvas.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = strokeColor; style = Paint.Style.STROKE; strokeWidth = strokeW; strokeJoin = Paint.Join.ROUND
            })
        }
    }

    private fun drawFloatingMusicNote(canvas: Canvas, x: Float, y: Float, size: Float, fillColor: Int) {
        val sw = (size * 0.14f).coerceAtLeast(2.4f)
        val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK; style = Paint.Style.STROKE; strokeWidth = sw; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }
        val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor }
        val oval = RectF(x - size * 0.38f, y + size * 0.12f, x + size * 0.16f, y + size * 0.50f)
        canvas.drawOval(oval, fillP)
        canvas.drawOval(oval, strokeP)
        canvas.drawLine(x + size * 0.12f, y + size * 0.30f, x + size * 0.12f, y - size * 0.42f, strokeP)
        canvas.drawLine(x + size * 0.12f, y - size * 0.42f, x + size * 0.52f, y - size * 0.24f, strokeP)
    }

    private fun drawComicBubble(
        canvas: Canvas,
        left: Float,
        top: Float,
        text: String,
        bgColor: Int,
        textColor: Int,
        displayTypeface: Typeface,
        s: Float,
        rotationDeg: Float = -5f
    ) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayTypeface
            color = textColor
            textSize = 25f * s
            letterSpacing = 0.04f
        }
        val tw = tp.measureText(text)
        val padH = 24f * s
        val h = 58f * s
        val rect = RectF(left, top, left + tw + padH * 2f, top + h)
        canvas.save()
        canvas.rotate(rotationDeg, rect.centerX(), rect.centerY())
        drawBrutalBox(canvas, rect, 18f * s, bgColor, INK, 5f * s, 8f * s)
        // Little comic pointer tail at bottom-left
        val tail = Path().apply {
            moveTo(rect.left + 26f * s, rect.bottom - 3f * s)
            lineTo(rect.left + 14f * s, rect.bottom + 18f * s)
            lineTo(rect.left + 46f * s, rect.bottom - 3f * s)
            close()
        }
        canvas.drawPath(tail, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor })
        canvas.drawLine(rect.left + 26f * s, rect.bottom, rect.left + 14f * s, rect.bottom + 18f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; strokeWidth = 5f * s; strokeCap = Paint.Cap.ROUND })
        canvas.drawLine(rect.left + 14f * s, rect.bottom + 18f * s, rect.left + 46f * s, rect.bottom, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; strokeWidth = 5f * s; strokeCap = Paint.Cap.ROUND })
        val fm = tp.fontMetrics
        canvas.drawText(text, left + padH, rect.centerY() - (fm.ascent + fm.descent) * 0.5f, tp)
        canvas.restore()
    }

    private fun drawPosterTapeBanner(
        canvas: Canvas,
        y: Float,
        w: Float,
        text: String,
        bgColor: Int,
        textColor: Int,
        monoTypeface: Typeface,
        s: Float,
        rotationDeg: Float = -1.8f,
        animShift: Float = 0f
    ) {
        canvas.save()
        canvas.rotate(rotationDeg, w * 0.5f, y)
        val bar = RectF(-40f * s, y - 26f * s, w + 40f * s, y + 26f * s)
        canvas.drawRect(bar, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor })
        val borderP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; strokeWidth = 5f * s }
        canvas.drawLine(bar.left, bar.top, bar.right, bar.top, borderP)
        canvas.drawLine(bar.left, bar.bottom, bar.right, bar.bottom, borderP)
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoTypeface
            color = textColor
            textSize = 23f * s
            letterSpacing = 0.08f
        }
        val fm = tp.fontMetrics
        val baseline = y - (fm.ascent + fm.descent) * 0.5f
        val repeated = "$text   ★   $text   ★   $text"
        canvas.drawText(repeated, -animShift * 220f * s, baseline, tp)
        canvas.restore()
    }

    private fun drawCompactCollectorFooter(
        canvas: Canvas,
        pad: Float,
        bottomY: Float,
        w: Float,
        s: Float,
        data: BounzeReplayData,
        fonts: ReplayExportFonts,
        qrPayload: String,
        accentBg: Int = CREAM
    ) {
        val foot = RectF(pad, bottomY - 126f * s, w - pad, bottomY)
        drawBrutalBox(canvas, foot, 22f * s, accentBg, INK, 6f * s, 10f * s)
        val qrSize = 96f * s
        RealBarcodeEncoder.drawQrOnAndroidCanvas(
            canvas, qrPayload,
            foot.right - qrSize - 18f * s, foot.centerY() - qrSize * 0.5f, qrSize, INK, AColor.WHITE
        )
        drawBrutalPill(canvas, foot.left + 22f * s, foot.top + 16f * s, "BOUNZE! REPLAY ${data.yearLabel}", INK, LIME, fonts.mono, s, 18f)
        drawClippedText(
            canvas,
            "${data.personaTitle.uppercase(Locale.US)}  ·  ${data.totalMinutes} MIN  ·  ${data.losslessPercent}% HI-RES",
            foot.left + 24f * s,
            foot.bottom - 20f * s,
            foot.width() - qrSize - 68f * s,
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = fonts.mono; color = INK; textSize = 19f * s }
        )
    }

    // LAYOUT 0: VINYL MAGAZINE COVER (Spotify Wrapped × Apple Music × Cartoon Bounzy!)
    private fun drawVinylMagazineStory(
        canvas: Canvas,
        data: BounzeReplayData,
        animPhase: Float,
        w: Float,
        h: Float,
        s: Float,
        fonts: ReplayExportFonts,
        art: ReplayArtworkBundle,
        isStaticExport: Boolean
    ) {
        val pad = 54f * s
        val periodPrimary = runCatching { AColor.parseColor(data.themePackHex) }.getOrDefault(LIME)
        val periodSecondary = runCatching { AColor.parseColor(data.themeSecondaryHex) }.getOrDefault(PINK)
        val countFrac = if (isStaticExport) 1f else (animPhase * 2.2f).coerceIn(0.18f, 1f)
        val shownMins = (data.totalMinutes * countFrac).toInt()

        // Angled Street-Poster Marquee Tape across top
        drawPosterTapeBanner(
            canvas, 96f * s, w,
            "BOUNZE! ${data.periodLabel.uppercase(Locale.US)} ZINE  ·  ${data.yearLabel} COLLECTOR EDITION",
            INK, periodPrimary, fonts.mono, s, rotationDeg = -1.6f, animShift = animPhase
        )

        // Magazine Masthead Header with Singing Bounzy Cartoon Hero
        val topTrack = data.topTracks.firstOrNull()
        val topArtist = data.topArtists.firstOrNull()
        val mastP = fitTextPaint("BOUNZE! REPLAY", w - pad * 2f - 180f * s, fonts.display, 86f * s, 52f * s, INK)
        canvas.drawText("BOUNZE! REPLAY", pad, 224f * s, mastP)
        drawBrutalPill(canvas, pad, 244f * s, "${data.periodLabel.uppercase(Locale.US)} ${data.yearLabel} ISSUE", periodSecondary, CREAM, fonts.mono, s, 20f)
        drawCanvasBounzy(canvas, w - pad - 88f * s, 212f * s, 190f * s, animPhase, LIME, PINK, pose = CanvasBounzyPose.SINGING)

        // Centerpiece Editorial Stage: Giant #1 Album Sleeve + Glossy 180g Spinning Black Vinyl + Comic Callout
        val heroCard = RectF(pad, 332f * s, w - pad, 982f * s)
        drawBrutalBox(canvas, heroCard, 32f * s, periodPrimary, INK, 8f * s, 14f * s)

        val sleeveSize = 420f * s
        val sleeveLeft = heroCard.left + 38f * s
        val sleeveTop = heroCard.top + 48f * s
        val discCx = sleeveLeft + sleeveSize + 84f * s
        val discCy = sleeveTop + sleeveSize * 0.5f
        val discR = sleeveSize * 0.48f

        // Glossy 180g Spinning Black Vinyl with micro-grooves & stationary studio sheen
        canvas.drawCircle(discCx + 10f * s, discCy + 10f * s, discR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.argb(125, 0, 0, 0) })
        canvas.drawCircle(discCx, discCy, discR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.parseColor("#0A0B0F") })
        val grooveP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.argb(38, 255, 255, 255); style = Paint.Style.STROKE; strokeWidth = 2.2f * s }
        for (g in 1..11) {
            canvas.drawCircle(discCx, discCy, discR * (0.44f + g * 0.046f), grooveP)
        }
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                discCx - discR, discCy - discR, discCx + discR, discCy + discR,
                intArrayOf(AColor.TRANSPARENT, AColor.argb(78, 255, 255, 255), AColor.TRANSPARENT, AColor.argb(56, 255, 255, 255), AColor.TRANSPARENT),
                floatArrayOf(0f, 0.28f, 0.50f, 0.74f, 1f), Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(discCx, discCy, discR * 0.96f, sheenPaint)
        canvas.drawCircle(discCx, discCy, discR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 6f * s })
        canvas.save()
        canvas.rotate(animPhase * 360f, discCx, discCy)
        canvas.drawCircle(discCx, discCy, discR * 0.36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = periodSecondary })
        canvas.drawCircle(discCx, discCy, discR * 0.36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 4.5f * s })
        canvas.drawCircle(discCx, discCy - discR * 0.22f, discR * 0.05f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD })
        canvas.restore()
        canvas.drawCircle(discCx, discCy, discR * 0.10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM })
        canvas.drawCircle(discCx, discCy, discR * 0.05f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK })

        drawFramedAlbumCover(
            canvas = canvas,
            bmp = topTrack?.first?.id?.let { art.trackArtById[it] },
            rect = RectF(sleeveLeft, sleeveTop, sleeveLeft + sleeveSize, sleeveTop + sleeveSize),
            radius = 24f * s,
            s = s,
            fallbackColor = periodSecondary,
            fallbackInitial = topTrack?.first?.title?.take(1) ?: "B",
            displayTypeface = fonts.display
        )
        drawComicBubble(canvas, sleeveLeft + 14f * s, sleeveTop - 20f * s, "#1 ON REPEAT!", GOLD, INK, fonts.display, s, rotationDeg = -4f)
        drawBurstStar(canvas, heroCard.right - 56f * s, heroCard.top + 66f * s, 42f * s, CYAN, INK, 4.5f * s)

        // Clean White Editorial Song Plaque at bottom of Hero Card
        val capRect = RectF(heroCard.left + 28f * s, sleeveTop + sleeveSize + 32f * s, heroCard.right - 28f * s, heroCard.bottom - 24f * s)
        drawBrutalBox(canvas, capRect, 20f * s, CREAM, INK, 6f * s, 9f * s)
        val songTitle = (topTrack?.first?.title ?: "PLAY SONGS TO UNLOCK").uppercase(Locale.US)
        val songP = fitTextPaint(songTitle, capRect.width() - 56f * s, fonts.display, 44f * s, 26f * s, INK)
        drawClippedText(canvas, songTitle, capRect.left + 28f * s, capRect.top + 56f * s, capRect.width() - 56f * s, songP)
        val artStr = "${topTrack?.first?.artist ?: topArtist?.first ?: "BOUNZE!"}  ·  ${topTrack?.second ?: data.totalPlays} REAL SPINS"
        drawClippedText(canvas, artStr.uppercase(Locale.US), capRect.left + 28f * s, capRect.bottom - 24f * s, capRect.width() - 56f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = AColor.parseColor("#334155"); textSize = 22f * s
        })

        // Middle Split Editorial Row: Giant Obsidian Minutes Tile (Left) + 2×2 Real Cover Collage (Right)
        val midTop = heroCard.bottom + 34f * s
        val midBot = midTop + 424f * s
        val leftW = (w - pad * 2f - 24f * s) * 0.54f
        val leftCard = RectF(pad, midTop, pad + leftW, midBot)
        drawBrutalBox(canvas, leftCard, 28f * s, INK, INK, 6f * s, 12f * s, shadowColor = SOFT_PINK)
        canvas.drawText("TOTAL LISTENING", leftCard.left + 28f * s, leftCard.top + 54f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = LIME; textSize = 22f * s
        })
        val minText = "$shownMins"
        val minP = fitTextPaint(minText, leftCard.width() - 56f * s, fonts.display, 128f * s, 64f * s, CREAM)
        canvas.drawText(minText, leftCard.left + 26f * s, leftCard.top + 202f * s, minP)
        canvas.drawText("MINUTES  ·  ${data.totalPlays} PLAYS", leftCard.left + 28f * s, leftCard.top + 252f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = CYAN; textSize = 22f * s
        })
        drawBrutalPill(canvas, leftCard.left + 26f * s, leftCard.bottom - 134f * s, data.personaTitle.take(20).uppercase(Locale.US), GOLD, INK, fonts.mono, s, 19f)
        drawClippedText(canvas, "TOP ARTIST: ${(topArtist?.first ?: "YOUR VAULT").uppercase(Locale.US)}", leftCard.left + 28f * s, leftCard.bottom - 34f * s, leftCard.width() - 56f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = SOFT_PINK; textSize = 21f * s
        })

        val rightCard = RectF(leftCard.right + 24f * s, midTop, w - pad, midBot)
        drawBrutalBox(canvas, rightCard, 28f * s, CREAM, INK, 7f * s, 12f * s)
        canvas.drawText("HEAVY ROTATION", rightCard.left + 24f * s, rightCard.top + 44f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = INK; textSize = 20f * s
        })
        val cellGap = 14f * s
        val gridPad = 22f * s
        val cellSize = ((rightCard.width() - gridPad * 2f - cellGap) * 0.5f).coerceAtMost((rightCard.height() - 82f * s - cellGap) * 0.5f)
        val collageColors = listOf(LIME, SOFT_PINK, CYAN, GOLD)
        for (i in 0 until 4) {
            val col = i % 2
            val row = i / 2
            val cx0 = rightCard.left + gridPad + col * (cellSize + cellGap)
            val cy0 = rightCard.top + 64f * s + row * (cellSize + cellGap)
            val tr = data.topTracks.getOrNull(i)?.first
            drawFramedAlbumCover(
                canvas = canvas,
                bmp = tr?.id?.let { art.trackArtById[it] },
                rect = RectF(cx0, cy0, cx0 + cellSize, cy0 + cellSize),
                radius = 16f * s,
                s = s * 0.65f,
                fallbackColor = collageColors[i],
                fallbackInitial = tr?.title?.take(1) ?: "${i + 1}",
                displayTypeface = fonts.display
            )
        }

        // Bottom 3 Pop-Art Stat Stamps
        val ribbonTop = midBot + 32f * s
        val pillW = (w - pad * 2f - 28f * s) / 3f
        val pills = listOf(
            Triple("${data.uniqueArtists}", "ARTISTS", SOFT_PINK),
            Triple(if (data.avgBpm > 0) "${data.avgBpm}" else "HI-FI", "AVG BPM", CYAN),
            Triple("${data.losslessPercent}%", "LOSSLESS", GOLD)
        )
        pills.forEachIndexed { idx, (v, lbl, col) ->
            val pr = RectF(pad + idx * (pillW + 14f * s), ribbonTop, pad + idx * (pillW + 14f * s) + pillW, ribbonTop + 154f * s)
            drawBrutalBox(canvas, pr, 22f * s, col, INK, 6.5f * s, 10f * s)
            val vp = fitTextPaint(v, pr.width() - 28f * s, fonts.display, 56f * s, 30f * s, INK)
            vp.textAlign = Paint.Align.CENTER
            canvas.drawText(v, pr.centerX(), pr.top + 86f * s, vp)
            canvas.drawText(lbl, pr.centerX(), pr.bottom - 26f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.mono; color = INK; textSize = 20f * s; textAlign = Paint.Align.CENTER
            })
        }

        // Sleek Compact Collector Footer Strip (Zero oversized ugly barcode!)
        drawCompactCollectorFooter(
            canvas, pad, h - 98f * s, w, s, data, fonts,
            "BOUNZE! Replay ${data.yearLabel} | ${data.totalMinutes}m | #1 ${topTrack?.first?.title ?: "Hi-Fi"}",
            AColor.WHITE
        )
    }

    // LAYOUT 1: HOLO COLLECTOR TCG CARD (PTCGP Foil × Crowned Cartoon Bounzy!)
    private fun drawHoloCardStory(
        canvas: Canvas,
        data: BounzeReplayData,
        cardIndex: Int,
        animPhase: Float,
        w: Float,
        h: Float,
        s: Float,
        fonts: ReplayExportFonts,
        art: ReplayArtworkBundle,
        isStaticExport: Boolean
    ) {
        val countFrac = if (isStaticExport) 1f else (animPhase * 2.2f).coerceIn(0.15f, 1f)
        val shownMins = (data.totalMinutes * countFrac).toInt().coerceAtLeast(if (data.totalMinutes > 0) 1 else 0)

        // Outer Metallic Gold Collector TCG Border
        val outer = RectF(58f * s, 88f * s, w - 58f * s, h - 104f * s)
        drawBrutalBox(canvas, outer, 44f * s, GOLD, AColor.parseColor("#080910"), 10f * s, 18f * s)

        val inner = RectF(outer.left + 24f * s, outer.top + 24f * s, outer.right - 24f * s, outer.bottom - 24f * s)
        val shift = (animPhase * w * 1.4f) % (w * 1.4f)
        val holoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                inner.left - shift * 0.4f, inner.top,
                inner.right + shift * 0.4f, inner.bottom,
                intArrayOf(CREAM, AColor.parseColor("#E8FF8A"), AColor.parseColor("#B5EEFF"), AColor.parseColor("#FFC4EC"), CREAM),
                null,
                Shader.TileMode.MIRROR
            )
        }
        canvas.drawRoundRect(inner, 30f * s, 30f * s, holoPaint)
        canvas.drawRoundRect(inner, 30f * s, 30f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK; style = Paint.Style.STROKE; strokeWidth = 6f * s
        })

        // Top Card Bar: Secret Holo Badge + Dynamically Right-Aligned HP Pill (never clips at 10,000+ min!)
        val periodAccent = runCatching { AColor.parseColor(data.themePackHex) }.getOrDefault(LIME)
        val periodSec = runCatching { AColor.parseColor(data.themeSecondaryHex) }.getOrDefault(PINK)
        drawBrutalPill(canvas, inner.left + 30f * s, inner.top + 28f * s, "★★★ ${data.periodLabel} EX", INK, periodAccent, fonts.mono, s, 21f)
        val hpStr = "HP ${data.totalMinutes.coerceAtLeast(1)}"
        val hpMeasureP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = fonts.display; textSize = 24f * s }
        val hpPillW = hpMeasureP.measureText(hpStr) + 48f * s
        drawBrutalPill(canvas, (inner.right - 30f * s - hpPillW).coerceAtLeast(inner.left + 420f * s), inner.top + 28f * s, hpStr, periodSec, CREAM, fonts.display, s, 24f)

        val personaTitle = data.personaTitle.uppercase(Locale.US)
        val personaPaint = fitTextPaint(personaTitle, inner.width() - 64f * s, fonts.display, 56f * s, 34f * s, INK)
        canvas.drawText(personaTitle, inner.left + 32f * s, inner.top + 156f * s, personaPaint)

        // Giant Dark Prismatic Holo Art Frame featuring BIG Crowned Cartoon Bounzy + Real #1 Album Sleeve
        val stageRect = RectF(inner.left + 30f * s, inner.top + 186f * s, inner.right - 30f * s, inner.top + 860f * s)
        drawBrutalBox(canvas, stageRect, 28f * s, AColor.parseColor("#111320"), INK, 7f * s, 12f * s)

        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(stageRect, 28f * s, 28f * s, Path.Direction.CW) })
        val prismPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AColor.argb(42, 204, 255, 0)
            strokeWidth = 38f * s
        }
        for (i in -2..6) {
            val ox = (i * 150f + animPhase * 240f) * s
            canvas.drawLine(stageRect.left + ox, stageRect.top, stageRect.left + ox - 240f * s, stageRect.bottom, prismPaint)
        }
        // Starburst accents inside holo art frame
        drawBurstStar(canvas, stageRect.left + 68f * s, stageRect.top + 74f * s, 32f * s, GOLD, INK, 3f * s)
        drawBurstStar(canvas, stageRect.right - 66f * s, stageRect.top + 82f * s, 28f * s, CYAN, INK, 3f * s)
        canvas.restore()

        val topTrack = data.topTracks.firstOrNull()
        val topArtist = data.topArtists.firstOrNull()

        // Left: Real #1 Album Cover Sleeve + Peeking Gold-Rim Vinyl
        val coverSize = 310f * s
        val coverLeft = stageRect.left + 38f * s
        val coverTop = stageRect.top + 114f * s
        val discCx = coverLeft + coverSize - 10f * s
        val discCy = coverTop + coverSize * 0.5f
        val discR = coverSize * 0.44f
        canvas.drawCircle(discCx, discCy, discR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.parseColor("#1D1F2D") })
        canvas.drawCircle(discCx, discCy, discR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = LIME; style = Paint.Style.STROKE; strokeWidth = 5f * s })
        canvas.drawCircle(discCx, discCy, discR * 0.34f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PINK })
        drawFramedAlbumCover(
            canvas = canvas,
            bmp = topTrack?.first?.id?.let { art.trackArtById[it] },
            rect = RectF(coverLeft, coverTop, coverLeft + coverSize, coverTop + coverSize),
            radius = 22f * s,
            s = s,
            fallbackColor = PINK,
            fallbackInitial = topTrack?.first?.title?.firstOrNull()?.toString() ?: "B",
            displayTypeface = fonts.display
        )

        // Right: BIG Crowned Cartoon Bounzy + Giant Minutes Callout
        drawCanvasBounzy(canvas, stageRect.right - 168f * s, stageRect.top + 256f * s, 270f * s, animPhase, LIME, PINK, lightRim = true, pose = CanvasBounzyPose.CROWN)
        drawComicBubble(canvas, stageRect.right - 294f * s, stageRect.top + 38f * s, "CERTIFIED LEGEND!", GOLD, INK, fonts.display, s, rotationDeg = 4f)

        // Bottom Anthem Plaque inside Holo Stage
        val anthemRect = RectF(stageRect.left + 26f * s, stageRect.bottom - 178f * s, stageRect.right - 26f * s, stageRect.bottom - 24f * s)
        drawBrutalBox(canvas, anthemRect, 20f * s, AColor.parseColor("#1B1E31"), LIME, 4.5f * s, 0f)
        canvas.drawText("★ #1 ANTHEM  ·  $shownMins MIN TOTAL", anthemRect.left + 24f * s, anthemRect.top + 42f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = GOLD; textSize = 21f * s
        })
        val anthemTitle = (topTrack?.first?.title ?: "PLAY SONGS TO UNLOCK").uppercase(Locale.US)
        val anthemTitlePaint = fitTextPaint(anthemTitle, anthemRect.width() - 48f * s, fonts.display, 40f * s, 24f * s, AColor.WHITE)
        drawClippedText(canvas, anthemTitle, anthemRect.left + 24f * s, anthemRect.top + 96f * s, anthemRect.width() - 48f * s, anthemTitlePaint)
        val artistLine = "${topArtist?.first ?: (topTrack?.first?.artist ?: "BOUNZE!")}  ·  ${topTrack?.second ?: data.totalPlays} REAL PLAYS"
        drawClippedText(canvas, artistLine.uppercase(Locale.US), anthemRect.left + 24f * s, anthemRect.bottom - 22f * s, anthemRect.width() - 48f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = SOFT_PINK; textSize = 21f * s
        })

        // 2 Iconic TCG Attack Move Strips (Clean, spacious, ultra-readable!)
        val rowTop = stageRect.bottom + 34f * s
        drawEditorialStatRow(canvas, inner.left + 30f * s, rowTop, inner.width() - 60f * s, LIME, "HEAVY ROTATION", "${data.uniqueTracks} TRACKS · ${data.uniqueArtists} ARTISTS", "${data.totalPlays}×", s, fonts)
        drawEditorialStatRow(canvas, inner.left + 30f * s, rowTop + 114f * s, inner.width() - 60f * s, CYAN, "SONIC VELOCITY", "${data.peakHourLabel.uppercase(Locale.US)} · ${data.losslessPercent}% HI-RES", if (data.avgBpm > 0) "${data.avgBpm} BPM" else "HI-FI", s, fonts)

        // Top 3 Mini Deck Strip with Real Covers
        val listTop = rowTop + 248f * s
        data.topTracks.take(3).forEachIndexed { idx, (tr, cnt) ->
            val yRow = listTop + idx * 86f * s
            val thumbRect = RectF(inner.left + 32f * s, yRow, inner.left + 98f * s, yRow + 66f * s)
            drawFramedAlbumCover(canvas, art.trackArtById[tr.id], thumbRect, 12f * s, s * 0.65f, listOf(LIME, CYAN, SOFT_PINK)[idx], tr.title.take(1), fonts.display)
            drawClippedText(canvas, "0${idx + 1}  ${tr.title}", inner.left + 118f * s, yRow + 30f * s, inner.width() - 256f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.headline; color = INK; textSize = 26f * s
            })
            drawClippedText(canvas, tr.artist, inner.left + 118f * s, yRow + 60f * s, inner.width() - 256f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.body; color = AColor.parseColor("#3E4357"); textSize = 21f * s
            })
            val cLbl = "${cnt}×"
            val cPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = fonts.display; color = INK; textSize = 28f * s }
            canvas.drawText(cLbl, inner.right - 34f * s - cPaint.measureText(cLbl), yRow + 44f * s, cPaint)
        }

        drawCompactCollectorFooter(
            canvas, inner.left + 26f * s, inner.bottom - 22f * s, w, s, data, fonts,
            "BOUNZE! Holo TCG ${data.yearLabel} | ${data.personaTitle} | ${data.totalMinutes}m",
            AColor.WHITE
        )
    }

    private fun drawEditorialStatRow(
        canvas: Canvas,
        x: Float,
        top: Float,
        width: Float,
        accent: Int,
        kicker: String,
        subtitle: String,
        power: String,
        s: Float,
        fonts: ReplayExportFonts
    ) {
        val rect = RectF(x, top, x + width, top + 92f * s)
        drawBrutalBox(canvas, rect, 18f * s, AColor.WHITE, INK, 5f * s, 8f * s)
        canvas.drawRoundRect(
            RectF(x + 12f * s, top + 14f * s, x + 28f * s, top + 78f * s),
            6f * s, 6f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        )
        val powP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.display
            color = INK
            textSize = 30f * s
        }
        val powW = powP.measureText(power)
        val maxTextW = width - powW - 76f * s
        drawClippedText(canvas, kicker, x + 44f * s, top + 40f * s, maxTextW, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.display; color = INK; textSize = 27f * s
        })
        drawClippedText(canvas, subtitle, x + 44f * s, top + 74f * s, maxTextW, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = AColor.parseColor("#475569"); textSize = 20f * s
        })
        canvas.drawText(power, x + width - 24f * s - powW, top + 58f * s, powP)
    }

    // LAYOUT 2: CARTOON POP BENTO POSTER (Spider-Verse × Spotify Wrapped Fun!)
    private fun drawBentoGridStory(
        canvas: Canvas,
        data: BounzeReplayData,
        animPhase: Float,
        w: Float,
        h: Float,
        s: Float,
        fonts: ReplayExportFonts,
        art: ReplayArtworkBundle,
        isStaticExport: Boolean
    ) {
        val pad = 56f * s
        val countFrac = if (isStaticExport) 1f else (animPhase * 2.2f).coerceIn(0.15f, 1f)
        val shownMins = (data.totalMinutes * countFrac).toInt()
        val shownPlays = (data.totalPlays * countFrac).toInt()

        // Angled Pop-Art Poster Ribbon Top
        drawPosterTapeBanner(
            canvas, 92f * s, w,
            "BOUNZE! CARTOON REPLAY  ·  ${data.yearLabel}  ·  ${data.periodLabel.uppercase(Locale.US)}",
            PINK, CREAM, fonts.mono, s, rotationDeg = 1.4f, animShift = animPhase
        )

        // Hero Cartoon Bounzy Party Banner Card (HUGE Expressive Bounzy + Giant Minutes!)
        val hero = RectF(pad, 146f * s, w - pad, 566f * s)
        drawBrutalBox(canvas, hero, 30f * s, LIME, INK, 8f * s, 14f * s)
        drawBurstStar(canvas, hero.right - 72f * s, hero.top + 74f * s, 44f * s, GOLD, INK, 4.5f * s)
        drawBurstStar(canvas, hero.left + 64f * s, hero.bottom - 52f * s, 28f * s, CYAN, INK, 3.5f * s)

        // Left: Giant Minutes Counter + Comic Headline
        drawBrutalPill(canvas, hero.left + 28f * s, hero.top + 28f * s, "TOTAL PLAYTIME", INK, LIME, fonts.mono, s, 20f)
        val minStr = "$shownMins"
        val minP = fitTextPaint(minStr, hero.width() * 0.56f, fonts.display, 142f * s, 72f * s, INK)
        canvas.drawText(minStr, hero.left + 28f * s, hero.top + 228f * s, minP)
        canvas.drawText("MINUTES IN ${data.yearLabel}", hero.left + 30f * s, hero.top + 278f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = INK; textSize = 24f * s
        })
        drawComicBubble(canvas, hero.left + 28f * s, hero.bottom - 94f * s, "$shownPlays REAL SPINS!", CREAM, INK, fonts.display, s, rotationDeg = -2.5f)

        // Right: BIG Party Jumping Bounzy Mascot
        drawCanvasBounzy(canvas, hero.right - 178f * s, hero.centerY() + 22f * s, 300f * s, animPhase, CREAM, PINK, pose = CanvasBounzyPose.PARTY)

        // Full-Width Vibrant Obsidian Top 5 Tracks Card WITH real COVER ART
        val tracksRect = RectF(pad, 602f * s, w - pad, 1298f * s)
        drawBrutalBox(canvas, tracksRect, 30f * s, AColor.parseColor("#121420"), INK, 8f * s, 14f * s)
        drawBrutalPill(canvas, tracksRect.left + 30f * s, tracksRect.top + 28f * s, "★ TOP 5 TRACKS ON HEAVY REPEAT", GOLD, INK, fonts.mono, s, 21f)

        val tracksToShow = data.topTracks.take(5)
        val maxPlays = (tracksToShow.firstOrNull()?.second ?: 1).coerceAtLeast(1)
        if (tracksToShow.isEmpty()) {
            canvas.drawText("SPIN TRACKS IN BOUNZE! TO BUILD YOUR TOP 5", tracksRect.left + 34f * s, tracksRect.top + 210f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.mono; color = AColor.WHITE; textSize = 24f * s
            })
        } else {
            val rankColors = listOf(LIME, SOFT_PINK, CYAN, GOLD, LILAC)
            tracksToShow.forEachIndexed { idx, (tr, cnt) ->
                val rowTop = tracksRect.top + 114f * s + idx * 112f * s
                val rkColor = rankColors[idx % rankColors.size]
                val rkRect = RectF(tracksRect.left + 30f * s, rowTop + 12f * s, tracksRect.left + 92f * s, rowTop + 74f * s)
                drawBrutalBox(canvas, rkRect, 12f * s, rkColor, INK, 3.5f * s, 4f * s)
                val rkP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = fonts.display; color = INK; textSize = 28f * s; textAlign = Paint.Align.CENTER }
                val fm = rkP.fontMetrics
                canvas.drawText("0${idx + 1}", rkRect.centerX(), rkRect.centerY() - (fm.ascent + fm.descent) * 0.5f, rkP)

                val thumbRect = RectF(tracksRect.left + 110f * s, rowTop + 4f * s, tracksRect.left + 186f * s, rowTop + 80f * s)
                drawFramedAlbumCover(canvas, art.trackArtById[tr.id], thumbRect, 14f * s, s * 0.65f, rkColor, tr.title.take(1), fonts.display)

                val textLeft = tracksRect.left + 208f * s
                val playText = "${cnt}×"
                val playPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = fonts.display; color = rkColor; textSize = 28f * s }
                val pw = playPaint.measureText(playText)
                val availW = tracksRect.right - textLeft - pw - 42f * s

                drawClippedText(canvas, tr.title, textLeft, rowTop + 34f * s, availW, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = fonts.headline; color = AColor.WHITE; textSize = 29f * s
                })
                drawClippedText(canvas, tr.artist, textLeft, rowTop + 68f * s, availW, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = fonts.body; color = AColor.parseColor("#CBD5E1"); textSize = 22f * s
                })
                canvas.drawText(playText, tracksRect.right - 32f * s - pw, rowTop + 48f * s, playPaint)

                val barW = (tracksRect.right - textLeft - 32f * s) * (cnt.toFloat() / maxPlays.toFloat()).coerceIn(0.18f, 1f) * countFrac
                canvas.drawRoundRect(
                    RectF(textLeft, rowTop + 84f * s, textLeft + barW, rowTop + 94f * s),
                    5f * s, 5f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = rkColor }
                )
            }
        }

        // Row 3: Colorful Cartoon Bento Tiles (Top Artist + Vibe Tempo)
        val colW = (w - pad * 2f - 24f * s) * 0.5f
        val topArtName = (data.topArtists.firstOrNull()?.first ?: "YOUR LIBRARY").uppercase(Locale.US)
        drawBentoTile(canvas, RectF(pad, 1332f * s, pad + colW, 1624f * s), SOFT_PINK, "#1 TOP ARTIST", topArtName, "${data.uniqueArtists} ARTISTS PLAYED", s, fonts)
        drawBentoTile(canvas, RectF(pad + colW + 24f * s, 1332f * s, w - pad, 1624f * s), CYAN, "SOUND TEMPO", if (data.avgBpm > 0) "${data.avgBpm} BPM" else "HI-RES", "${data.losslessPercent}% LOSSLESS · ${data.peakHourLabel.substringBefore(" ·").uppercase(Locale.US)}", s, fonts)

        // Compact Footer Strip
        drawCompactCollectorFooter(
            canvas, pad, h - 98f * s, w, s, data, fonts,
            "BOUNZE! Cartoon Replay ${data.yearLabel} | ${data.totalMinutes}m | ${data.personaTitle}",
            GOLD
        )
    }

    private fun drawBentoTile(
        canvas: Canvas,
        rect: RectF,
        bgColor: Int,
        kicker: String,
        value: String,
        sub: String,
        s: Float,
        fonts: ReplayExportFonts
    ) {
        drawBrutalBox(canvas, rect, 26f * s, bgColor, INK, 7f * s, 12f * s)
        drawBrutalPill(canvas, rect.left + 22f * s, rect.top + 22f * s, kicker, INK, CREAM, fonts.mono, s, 18f)
        val valPaint = fitTextPaint(value, rect.width() - 48f * s, fonts.display, 64f * s, 32f * s, INK)
        drawClippedText(canvas, value, rect.left + 24f * s, rect.top + 184f * s, rect.width() - 48f * s, valPaint)
        drawClippedText(canvas, sub, rect.left + 24f * s, rect.bottom - 28f * s, rect.width() - 48f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = AColor.parseColor("#1E293B"); textSize = 20f * s
        })
    }

    // LAYOUT 3: DESIGNER RECORD-SHOP RECEIPT (Jagged Paper + Cool Shades Bounzy + Ink Stamp!)
    private fun drawReceiptStory(
        canvas: Canvas,
        data: BounzeReplayData,
        animPhase: Float,
        w: Float,
        h: Float,
        s: Float,
        fonts: ReplayExportFonts,
        art: ReplayArtworkBundle
    ) {
        val left = 82f * s
        val right = w - 82f * s
        val top = 98f * s
        val bottom = h - 108f * s
        val paperW = right - left
        val toothW = 28f * s
        val toothH = 18f * s

        fun buildZigZagPaper(dx: Float, dy: Float): Path = Path().apply {
            moveTo(left + dx, top + toothH + dy)
            var x = left
            var up = true
            while (x < right - toothW * 0.5f) {
                val nx = (x + toothW).coerceAtMost(right)
                lineTo(nx + dx, (if (up) top else top + toothH) + dy)
                up = !up
                x = nx
            }
            lineTo(right + dx, top + toothH + dy)
            lineTo(right + dx, bottom - toothH + dy)
            x = right
            up = true
            while (x > left + toothW * 0.5f) {
                val nx = (x - toothW).coerceAtLeast(left)
                lineTo(nx + dx, (if (up) bottom else bottom - toothH) + dy)
                up = !up
                x = nx
            }
            lineTo(left + dx, bottom - toothH + dy)
            close()
        }

        // Decorative pop-art stars around receipt edges
        drawBurstStar(canvas, 46f * s, 260f * s, 32f * s, PINK, INK, 4f * s)
        drawBurstStar(canvas, w - 46f * s, 520f * s, 36f * s, CYAN, INK, 4f * s)
        drawBurstStar(canvas, 48f * s, h - 340f * s, 30f * s, GOLD, INK, 4f * s)

        // Hard drop shadow + crisp cream receipt paper
        canvas.drawPath(buildZigZagPaper(18f * s, 18f * s), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK })
        canvas.drawPath(buildZigZagPaper(0f, 0f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM })
        canvas.drawPath(buildZigZagPaper(0f, 0f), Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK; style = Paint.Style.STROKE; strokeWidth = 7f * s; strokeJoin = Paint.Join.MITER
        })

        val cx = w * 0.5f
        val monoCenter = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = fonts.mono; color = INK; textSize = 22f * s; textAlign = Paint.Align.CENTER }
        val monoLeft = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = fonts.mono; color = INK; textSize = 24f * s }
        val monoSub = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = fonts.body; color = AColor.parseColor("#475569"); textSize = 21f * s }

        fun drawDashedRule(yLine: Float) {
            val dp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; strokeWidth = 3.5f * s; strokeCap = Paint.Cap.ROUND }
            var x = left + 40f * s
            while (x < right - 44f * s) {
                canvas.drawLine(x, yLine, (x + 14f * s).coerceAtMost(right - 40f * s), yLine, dp)
                x += 26f * s
            }
        }

        // Cool Shades Cartoon Bounzy Mascot + Bold Record-Shop Header
        drawCanvasBounzy(canvas, left + 150f * s, top + 148f * s, 210f * s, animPhase, LIME, PINK, pose = CanvasBounzyPose.SHADES)
        drawBrutalPill(canvas, left + 270f * s, top + 66f * s, "HI-RES RECORD SHOP", INK, LIME, fonts.mono, s, 19f)
        val shopTitle = "BOUNZE! RECEIPT"
        val shopP = fitTextPaint(shopTitle, right - left - 308f * s, fonts.display, 54f * s, 32f * s, INK)
        canvas.drawText(shopTitle, left + 270f * s, top + 188f * s, shopP)
        canvas.drawText("ORDER #${data.yearLabel}  ·  ${data.periodLabel.uppercase(Locale.US)}", left + 270f * s, top + 230f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = AColor.parseColor("#475569"); textSize = 21f * s
        })

        drawDashedRule(top + 276f * s)

        var y = top + 324f * s
        canvas.drawText("ITEM  TRACK / ARTIST", left + 42f * s, y, monoLeft)
        val pLabel = "SPINS"
        canvas.drawText(pLabel, right - 42f * s - monoLeft.measureText(pLabel), y, monoLeft)
        y += 28f * s
        drawDashedRule(y)
        y += 42f * s

        val items = data.topTracks.take(5)
        if (items.isEmpty()) {
            canvas.drawText("01   LISTEN TO SONGS TO PRINT YOUR RECEIPT", left + 42f * s, y + 20f * s, monoLeft)
            y += 96f * s
        } else {
            items.forEachIndexed { idx, (tr, cnt) ->
                val thumbRect = RectF(left + 42f * s, y - 6f * s, left + 114f * s, y + 66f * s)
                drawFramedAlbumCover(canvas, art.trackArtById[tr.id], thumbRect, 12f * s, s * 0.55f, listOf(LIME, SOFT_PINK, CYAN, GOLD, LILAC)[idx], tr.title.take(1), fonts.display)
                val cntStr = "${cnt}×"
                val cw = monoLeft.measureText(cntStr)
                val avail = paperW - 224f * s - cw
                drawClippedText(canvas, "0${idx + 1}  ${tr.title.uppercase(Locale.US)}", left + 132f * s, y + 28f * s, avail, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = fonts.headline; color = INK; textSize = 26f * s
                })
                drawClippedText(canvas, tr.artist, left + 132f * s, y + 60f * s, avail, monoSub)
                canvas.drawText(cntStr, right - 42f * s - cw, y + 40f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = fonts.display; color = INK; textSize = 27f * s
                })
                y += 104f * s
            }
        }

        drawDashedRule(y + 4f * s)
        y += 58f * s

        fun drawTotalLine(label: String, value: String, highlight: Boolean = false) {
            val lp = TextPaint(monoLeft).apply {
                typeface = if (highlight) fonts.display else fonts.mono
                textSize = if (highlight) 32f * s else 23f * s
            }
            val vp = TextPaint(lp)
            val vw = vp.measureText(value)
            canvas.drawText(label, left + 42f * s, y, lp)
            drawClippedText(canvas, value, (right - 42f * s - vw).coerceAtLeast(left + 350f * s), y, paperW - 392f * s, vp)
            y += if (highlight) 58f * s else 48f * s
        }

        drawTotalLine("TOTAL TIME:", "${data.totalMinutes} MIN", highlight = true)
        drawTotalLine("TOP ARTIST:", (data.topArtists.firstOrNull()?.first ?: "BOUNZE!").uppercase(Locale.US))
        drawTotalLine("PERSONA:", data.personaTitle.uppercase(Locale.US))
        val bpmStr = if (data.avgBpm > 0) "${data.avgBpm} BPM" else "HI-FI"
        drawTotalLine("FIDELITY:", "${data.losslessPercent}% HI-RES · $bpmStr")

        val barTop = bottom - 224f * s
        // Angled "100% CERTIFIED!" Ink Stamp centered neatly in whitespace between totals and barcode (zero overlap!)
        val stampY = ((y + barTop) * 0.5f - 28f * s).coerceIn(y + 16f * s, barTop - 88f * s)
        val stampCol = runCatching { AColor.parseColor(data.themeSecondaryHex) }.getOrDefault(PINK)
        drawComicBubble(canvas, right - 340f * s, stampY, "100% CERTIFIED!", stampCol, CREAM, fonts.display, s, rotationDeg = -7f)
        RealBarcodeEncoder.drawCode128OnAndroidCanvas(
            canvas, "RCPT-${data.yearLabel}-${data.totalMinutes}M",
            left + 44f * s, barTop, paperW - 236f * s, 114f * s, INK, CREAM
        )
        RealBarcodeEncoder.drawQrOnAndroidCanvas(
            canvas, "BOUNZE! Receipt ${data.yearLabel}: ${data.totalMinutes}m | #1 ${items.firstOrNull()?.first?.title ?: "Music"}",
            right - 178f * s, barTop - 6f * s, 134f * s, INK, CREAM
        )
        canvas.drawText("★ THANK YOU FOR BOUNZING IN HI-RES ★", cx, bottom - 56f * s, monoCenter)
    }

    // LAYOUT 4: AUDIO DNA CONCERT POSTER (DJ Cartoon Bounzy + Neon 24H Wave!)
    private fun drawAudioDnaStory(
        canvas: Canvas,
        data: BounzeReplayData,
        animPhase: Float,
        w: Float,
        h: Float,
        s: Float,
        fonts: ReplayExportFonts,
        art: ReplayArtworkBundle,
        isStaticExport: Boolean
    ) {
        val pad = 56f * s
        drawPosterTapeBanner(
            canvas, 86f * s, w,
            "SONIC AUDIO DNA  ·  ${data.yearLabel} LIVE TELEMETRY  ·  ${data.losslessPercent}% HI-RES",
            LIME, INK, fonts.mono, s, rotationDeg = -1.5f, animShift = animPhase
        )

        // Hero DJ Cartoon Bounzy + Bold White Display Persona Title
        drawBrutalPill(canvas, pad, 148f * s, "AUDIO DNA // ${data.periodLabel.uppercase(Locale.US)}", PINK, CREAM, fonts.mono, s, 20f)
        val pTitle = data.personaTitle.uppercase(Locale.US)
        val titleP = fitTextPaint(pTitle, w - pad * 2f - 236f * s, fonts.display, 62f * s, 36f * s, AColor.WHITE)
        canvas.drawText(pTitle, pad, 286f * s, titleP)
        val dnaBpmLbl = if (data.avgBpm > 0) "${data.avgBpm} AVG BPM" else "${data.losslessPercent}% HI-RES"
        drawClippedText(canvas, "${data.totalMinutes} MIN  ·  $dnaBpmLbl  ·  ${data.uniqueArtists} ARTISTS", pad, 332f * s, w - pad * 2f - 236f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = CYAN; textSize = 22f * s
        })
        drawCanvasBounzy(canvas, w - pad - 108f * s, 248f * s, 232f * s, animPhase, LIME, CYAN, lightRim = true, pose = CanvasBounzyPose.DJ)

        // 24-Hour Neon Studio Spectrum Wave Card
        val waveRect = RectF(pad, 376f * s, w - pad, 916f * s)
        drawBrutalBox(canvas, waveRect, 30f * s, AColor.parseColor("#161B2B"), LIME, 6.5f * s, 14f * s, shadowColor = LIME)
        drawBrutalPill(canvas, waveRect.left + 28f * s, waveRect.top + 26f * s, "24-HOUR SONIC ACTIVITY CLOCK", LIME, INK, fonts.mono, s, 20f)
        drawComicBubble(canvas, waveRect.right - 344f * s, waveRect.top + 22f * s, "PEAK: ${data.peakHourLabel.substringBefore(" ·").uppercase(Locale.US)}", GOLD, INK, fonts.display, s, rotationDeg = 3f)

        val maxH = (data.hourlyDistribution.maxOrNull() ?: 1).coerceAtLeast(1)
        val barAreaW = waveRect.width() - 60f * s
        val barW = barAreaW / 24f
        val barBaseY = waveRect.bottom - 62f * s
        val barFill = Paint(Paint.ANTI_ALIAS_FLAG)
        val barStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 2.8f * s }
        val peakCap = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM }
        val grow = if (isStaticExport) 1f else (animPhase * 2.0f).coerceIn(0.22f, 1f)

        for (hr in 0 until 24) {
            val v = data.hourlyDistribution.getOrElse(hr) { 0 }
            val frac = (v.toFloat() / maxH.toFloat()).coerceIn(0.12f, 1f)
            val pulse = 0.92f + 0.08f * sin(animPhase * 6.28f + hr * 0.45f)
            val bh = frac * 318f * s * grow * pulse
            barFill.color = when {
                frac >= 0.72f -> LIME
                frac >= 0.45f -> SOFT_PINK
                frac >= 0.25f -> CYAN
                else -> LILAC
            }
            val bx = waveRect.left + 30f * s + hr * barW
            val br = RectF(bx + 3.5f * s, barBaseY - bh, bx + barW - 3.5f * s, barBaseY)
            canvas.drawRoundRect(br, 6f * s, 6f * s, barFill)
            canvas.drawRoundRect(br, 6f * s, 6f * s, barStroke)
            canvas.drawRoundRect(RectF(br.left, br.top - 10f * s, br.right, br.top - 3f * s), 3f * s, 3f * s, peakCap)
        }
        val tickLabels = listOf("12AM", "6AM", "12PM", "6PM", "11PM")
        val tickP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = fonts.mono; color = AColor.parseColor("#CBD5E1"); textSize = 19f * s }
        tickLabels.forEachIndexed { idx, lbl ->
            val tx = waveRect.left + 30f * s + idx * ((barAreaW - 54f * s) / 4f)
            canvas.drawText(lbl, tx, waveRect.bottom - 20f * s, tickP)
        }

        // Vibrant Cream Headliner Artists Card with Bold Ink-Outlined Neon Bars
        val artCard = RectF(pad, 954f * s, w - pad, 1656f * s)
        drawBrutalBox(canvas, artCard, 30f * s, CREAM, INK, 8f * s, 14f * s, shadowColor = PINK)
        drawBrutalPill(canvas, artCard.left + 30f * s, artCard.top + 28f * s, "★ HEADLINER ARTISTS", INK, LIME, fonts.mono, s, 21f)
        drawBurstStar(canvas, artCard.right - 56f * s, artCard.top + 56f * s, 34f * s, GOLD, INK, 4f * s)

        val topArtMax = (data.topArtists.firstOrNull()?.second ?: 1).coerceAtLeast(1)
        val barColors = listOf(LIME, SOFT_PINK, CYAN, GOLD, LILAC)
        data.topArtists.take(5).forEachIndexed { idx, (artist, cnt) ->
            val ry = artCard.top + 138f * s + idx * 108f * s
            val cStr = "$cnt PLAYS"
            val cPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = fonts.mono; color = INK; textSize = 22f * s }
            val cw = cPaint.measureText(cStr)
            drawClippedText(canvas, "0${idx + 1}  ${artist.uppercase(Locale.US)}", artCard.left + 32f * s, ry, artCard.width() - cw - 86f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.headline; color = INK; textSize = 31f * s
            })
            canvas.drawText(cStr, artCard.right - 32f * s - cw, ry, cPaint)

            val barFull = artCard.width() - 64f * s
            val fillFrac = (cnt.toFloat() / topArtMax.toFloat()).coerceIn(0.18f, 1f) * grow
            val trackBg = RectF(artCard.left + 32f * s, ry + 18f * s, artCard.left + 32f * s + barFull, ry + 48f * s)
            val fillRect = RectF(trackBg.left, trackBg.top, trackBg.left + barFull * fillFrac, trackBg.bottom)
            canvas.drawRoundRect(trackBg, 12f * s, 12f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.parseColor("#E6E2D5") })
            canvas.drawRoundRect(fillRect, 12f * s, 12f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = barColors[idx % barColors.size] })
            canvas.drawRoundRect(trackBg, 12f * s, 12f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 4.5f * s })
        }

        // Compact Neon Collector Footer Strip
        drawCompactCollectorFooter(
            canvas, pad, h - 98f * s, w, s, data, fonts,
            "BOUNZE! DNA ${data.yearLabel} | ${data.avgBpm}BPM | ${data.personaTitle}",
            LIME
        )
    }

    /**
     * Saves high-res 1080×1920 PNG directly to Gallery (`Pictures/BOUNZE`) with atomic IS_PENDING
     * MediaStore commit (no share sheet popup).
     */
    suspend fun saveImageToGalleryOnly(
        context: Context,
        data: BounzeReplayData,
        layout: ReplayShareLayout,
        cardIndex: Int = -1
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = renderStoryBitmap(data, layout, cardIndex, width = 1080, height = 1920, context = context)
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(dir, "bounze_replay_${layout.id.lowercase(Locale.US)}_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            bmp.recycle()
            val saved = savePngToGallery(context, outFile)
            if (saved) {
                "Saved 1080×1920 Replay PNG to Gallery (Pictures/BOUNZE)!"
            } else {
                "Saved Replay PNG to app exports folder!"
            }
        }
    }

    /**
     * Generates a silky-smooth 10-second 30fps cinematic MP4 Story clip and saves it directly
     * to Gallery (`Movies/BOUNZE`) without opening a share dialog.
     */
    suspend fun saveAnimatedClipToGalleryOnly(
        context: Context,
        data: BounzeReplayData
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val mp4File = File(dir, "bounze_replay_${data.periodLabel.lowercase(Locale.US)}_${System.currentTimeMillis()}.mp4")
            val encoded = runCatching {
                encodeAnimatedStoryMp4(context, data, mp4File, width = 1080, height = 1920, fps = 30, durationSec = 15)
            }.getOrDefault(false) || runCatching {
                mp4File.delete()
                encodeAnimatedStoryMp4(context, data, mp4File, width = 720, height = 1280, fps = 30, durationSec = 15)
            }.getOrDefault(false)

            if (encoded && mp4File.exists() && mp4File.length() > 8192L) {
                val saved = saveMp4ToGallery(context, mp4File)
                if (saved) {
                    "Saved 1080p 30fps Replay Story MP4 to Gallery (Movies/BOUNZE)!"
                } else {
                    "Saved 1080p 30fps Replay Story MP4 to app exports folder!"
                }
            } else {
                runCatching { mp4File.delete() }
                // Graceful fallback so user still gets a crisp savable 1080x1920 poster
                saveImageToGalleryOnly(context, data, ReplayShareLayout.HOLO_CARD, cardIndex = 0).getOrThrow()
            }
        }
    }

    /**
     * Saves high-res 1080×1920 PNG to BOTH Gallery (`Pictures/BOUNZE`) and share cache,
     * then opens Instagram Stories or Android Share Sheet.
     */
    suspend fun shareImageToInstagramStory(
        context: Context,
        data: BounzeReplayData,
        layout: ReplayShareLayout,
        cardIndex: Int = -1,
        preferInstagram: Boolean = true
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = renderStoryBitmap(data, layout, cardIndex, width = 1080, height = 1920, context = context)
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(dir, "bounze_replay_${layout.id.lowercase(Locale.US)}_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            bmp.recycle()
            runCatching { savePngToGallery(context, outFile) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            withContext(Dispatchers.Main) {
                launchStoryIntent(context, uri, "image/png", preferInstagram)
            }
        }
    }

    /**
     * Generates a silky-smooth 10-second 30fps cinematic MP4 Story clip cycling through all 4
     * redesigned Neo-Brutalist Replay chapters with real fonts, real album art, live animated stats,
     * and bouncing Bounzy mascot, saves to `Movies/BOUNZE`, and launches Instagram Stories / Share Sheet
     */
    suspend fun shareAnimatedClipToInstagramStory(
        context: Context,
        data: BounzeReplayData,
        preferInstagram: Boolean = true
    ): Result<String> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val mp4File = File(dir, "bounze_replay_${data.periodLabel.lowercase(Locale.US)}_${System.currentTimeMillis()}.mp4")
        val encoded = runCatching {
            encodeAnimatedStoryMp4(context, data, mp4File, width = 1080, height = 1920, fps = 30, durationSec = 15)
        }.getOrDefault(false) || runCatching {
            mp4File.delete()
            encodeAnimatedStoryMp4(context, data, mp4File, width = 720, height = 1280, fps = 30, durationSec = 15)
        }.getOrDefault(false)

        if (encoded && mp4File.exists() && mp4File.length() > 8192L) {
            runCatching { saveMp4ToGallery(context, mp4File) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", mp4File)
            withContext(Dispatchers.Main) {
                Result.success(launchStoryIntent(context, uri, "video/mp4", preferInstagram))
            }
        } else {
            runCatching { mp4File.delete() }
            shareImageToInstagramStory(context, data, ReplayShareLayout.HOLO_CARD, cardIndex = 0, preferInstagram = preferInstagram)
        }
    }

    private fun savePngToGallery(context: Context, pngFile: File): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, pngFile.name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/BOUNZE")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
            try {
                resolver.openOutputStream(itemUri)?.use { out ->
                    pngFile.inputStream().use { inp -> inp.copyTo(out) }
                } ?: run {
                    resolver.delete(itemUri, null, null)
                    return@runCatching false
                }
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                true
            } catch (t: Throwable) {
                runCatching { resolver.delete(itemUri, null, null) }
                false
            }
        } else {
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: return@runCatching false
            val targetDir = File(baseDir, "BOUNZE").apply { mkdirs() }
            val dst = File(targetDir, pngFile.name)
            pngFile.copyTo(dst, overwrite = true)
            runCatching { MediaScannerConnection.scanFile(context, arrayOf(dst.absolutePath), arrayOf("image/png"), null) }
            dst.exists() && dst.length() > 1024L
        }
    }.getOrDefault(false)

    private fun saveMp4ToGallery(context: Context, mp4File: File): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, mp4File.name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/BOUNZE")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
            try {
                resolver.openOutputStream(itemUri)?.use { out ->
                    mp4File.inputStream().use { inp -> inp.copyTo(out) }
                } ?: run {
                    resolver.delete(itemUri, null, null)
                    return@runCatching false
                }
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                true
            } catch (t: Throwable) {
                runCatching { resolver.delete(itemUri, null, null) }
                false
            }
        } else {
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: return@runCatching false
            val targetDir = File(baseDir, "BOUNZE").apply { mkdirs() }
            val dst = File(targetDir, mp4File.name)
            mp4File.copyTo(dst, overwrite = true)
            runCatching { MediaScannerConnection.scanFile(context, arrayOf(dst.absolutePath), arrayOf("video/mp4"), null) }
            dst.exists() && dst.length() > 8192L
        }
    }.getOrDefault(false)

    private fun encodeAnimatedStoryMp4(
        context: Context,
        data: BounzeReplayData,
        outFile: File,
        width: Int,
        height: Int,
        fps: Int,
        durationSec: Int
    ): Boolean {
        val mime = MediaFormat.MIMETYPE_VIDEO_AVC
        val targetBitrate = if (width >= 1080) 11_000_000 else 7_200_000
        val format = MediaFormat.createVideoFormat(mime, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, targetBitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                setInteger(MediaFormat.KEY_COLOR_STANDARD, MediaFormat.COLOR_STANDARD_BT709)
                setInteger(MediaFormat.KEY_COLOR_TRANSFER, MediaFormat.COLOR_TRANSFER_SDR_VIDEO)
                setInteger(MediaFormat.KEY_COLOR_RANGE, MediaFormat.COLOR_RANGE_LIMITED)
            }
        }
        val encoder = MediaCodec.createEncoderByType(mime)
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1

        val fonts = loadFonts(context)
        val artBundle = loadArtworkBundle(context, data)

        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()
            val totalFrames = fps * durationSec
            val frameUs = 1_000_000L / fps
            var writtenFrameIndex = 0L
            val layouts = listOf(
                ReplayShareLayout.VINYL_MAGAZINE,
                ReplayShareLayout.HOLO_CARD,
                ReplayShareLayout.BENTO_GRID,
                ReplayShareLayout.AUDIO_DNA,
                ReplayShareLayout.RECEIPT_STRIP
            )

            fun drain(endOfStream: Boolean) {
                if (endOfStream) encoder.signalEndOfInputStream()
                var eosTries = 0
                while (true) {
                    val outIdx = encoder.dequeueOutputBuffer(bufferInfo, 12_000L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                            if (++eosTries > 220) break
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = muxer!!.addTrack(encoder.outputFormat)
                                muxer!!.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val encodedData = encoder.getOutputBuffer(outIdx)
                            if (encodedData != null && bufferInfo.size > 0 && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && muxerStarted) {
                                val fixedInfo = MediaCodec.BufferInfo().apply {
                                    set(bufferInfo.offset, bufferInfo.size, writtenFrameIndex * frameUs, bufferInfo.flags)
                                }
                                writtenFrameIndex++
                                encodedData.position(fixedInfo.offset)
                                encodedData.limit(fixedInfo.offset + fixedInfo.size)
                                muxer!!.writeSampleData(trackIndex, encodedData, fixedInfo)
                            }
                            encoder.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            val framesPerSlide = (totalFrames / layouts.size).coerceAtLeast(1)
            val transitionFrames = (fps * 0.42f).toInt().coerceIn(8, framesPerSlide / 3)
            val sc = width / 1080f
            val barBgP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.argb(135, 17, 17, 17) }
            val barFillP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = runCatching { AColor.parseColor(data.themePackHex) }.getOrDefault(LIME)
            }
            val barStrokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 2.5f * sc }
            val edgeBorderP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK }

            for (f in 0 until totalFrames) {
                val c = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    inputSurface.lockHardwareCanvas()
                } else {
                    inputSurface.lockCanvas(null)
                }
                try {
                    val slideIdx = min(layouts.lastIndex, f / framesPerSlide)
                    val frameInSlide = f % framesPerSlide
                    val localT = (frameInSlide.toFloat() / framesPerSlide.toFloat()).coerceIn(0f, 1f)

                    // Seamless Neo-Brutalist Overlapping Card-Swipe Transition (zero jarring black cut!)
                    if (slideIdx > 0 && frameInSlide < transitionFrames) {
                        val tr = (frameInSlide.toFloat() / transitionFrames.toFloat()).coerceIn(0f, 1f)
                        val ease = 1f - (1f - tr).pow(3)
                        // Outgoing chapter glides smoothly left with subtle depth scale
                        c.save()
                        val outScale = 1f - 0.05f * ease
                        c.translate(-width * 0.28f * ease, 0f)
                        c.scale(outScale, outScale, width * 0.5f, height * 0.5f)
                        drawStoryFrame(
                            canvas = c,
                            data = data,
                            layout = layouts[slideIdx - 1],
                            cardIndex = slideIdx - 1,
                            animPhase = 1f,
                            w = width.toFloat(),
                            h = height.toFloat(),
                            fonts = fonts,
                            art = artBundle,
                            isStaticExport = false
                        )
                        c.restore()

                        // Incoming chapter sweeps smoothly in from the right with crisp neo-brutal divider spine
                        val inX = width * (1f - ease)
                        c.drawRect(inX - 10f * sc, 0f, inX, height.toFloat(), edgeBorderP)
                        c.save()
                        c.translate(inX, 0f)
                        drawStoryFrame(
                            canvas = c,
                            data = data,
                            layout = layouts[slideIdx],
                            cardIndex = slideIdx,
                            animPhase = localT,
                            w = width.toFloat(),
                            h = height.toFloat(),
                            fonts = fonts,
                            art = artBundle,
                            isStaticExport = false
                        )
                        c.restore()
                    } else {
                        // Gentle cinematic slow breathing drift across each 3-second chapter
                        val driftScale = 1f + 0.015f * kotlin.math.sin(localT * Math.PI).toFloat()
                        c.save()
                        c.scale(driftScale, driftScale, width * 0.5f, height * 0.5f)
                        drawStoryFrame(
                            canvas = c,
                            data = data,
                            layout = layouts[slideIdx],
                            cardIndex = slideIdx,
                            animPhase = localT,
                            w = width.toFloat(),
                            h = height.toFloat(),
                            fonts = fonts,
                            art = artBundle,
                            isStaticExport = false
                        )
                        c.restore()
                    }

                    // Crisp Neo-Brutal 5-Chapter Story Progress Rail at Top
                    val barY = 30f * sc
                    val barPad = 42f * sc
                    val gap = 12f * sc
                    val segW = (width - barPad * 2f - gap * (layouts.size - 1)) / layouts.size
                    for (seg in layouts.indices) {
                        val sx = barPad + seg * (segW + gap)
                        val segRect = RectF(sx, barY, sx + segW, barY + 11f * sc)
                        c.drawRoundRect(segRect, 6f * sc, 6f * sc, barBgP)
                        val fill = when {
                            seg < slideIdx -> 1f
                            seg == slideIdx -> localT
                            else -> 0f
                        }
                        if (fill > 0f) {
                            c.drawRoundRect(RectF(sx, barY, sx + segW * fill, barY + 11f * sc), 6f * sc, 6f * sc, barFillP)
                        }
                        c.drawRoundRect(segRect, 6f * sc, 6f * sc, barStrokeP)
                    }
                } finally {
                    inputSurface.unlockCanvasAndPost(c)
                }
                drain(false)
            }
            drain(true)
            inputSurface.release()
            return muxerStarted && writtenFrameIndex > 20L
        } finally {
            artBundle.recycleAll()
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            runCatching {
                if (muxerStarted) muxer?.stop()
                muxer?.release()
            }
        }
    }

    private fun launchStoryIntent(
        context: Context,
        uri: Uri,
        mimeType: String,
        preferInstagram: Boolean
    ): String {
        if (preferInstagram) {
            val igIntent = Intent(IG_STORY_ACTION).apply {
                setDataAndType(uri, mimeType)
                putExtra("top_background_color", "#0D0F1A")
                putExtra("bottom_background_color", "#1D1333")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val resolved = context.packageManager.resolveActivity(igIntent, 0)
            if (resolved != null) {
                context.grantUriPermission(IG_PACKAGE, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(igIntent)
                return "Saved to Gallery & opened in Instagram Stories!"
            }
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share BOUNZE! Replay Story").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        return if (preferInstagram) "Saved to Gallery & opened Share Sheet!" else "Saved to Gallery & ready to share!"
    }
}
