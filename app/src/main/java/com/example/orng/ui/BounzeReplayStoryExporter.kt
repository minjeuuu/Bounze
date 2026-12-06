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
    HOLO_CARD("HOLO_CARD", "HOLO TCG", "COLLECTOR"),
    BENTO_GRID("BENTO_GRID", "BENTO GRID", "STATS"),
    RECEIPT_STRIP("RECEIPT_STRIP", "RECEIPT", "SCAN"),
    AUDIO_DNA("AUDIO_DNA", "AUDIO DNA", "POSTER")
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
                val bmp = decodeTrackBitmap(context, track.artUri, maxDim = if (idx == 0) 540 else 220)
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
                ReplayPeriod.WEEKLY -> Triple(AColor.parseColor("#FFFDF5"), AColor.parseColor("#FFFDF5"), true)
                ReplayPeriod.MONTHLY -> Triple(AColor.parseColor("#FFF5E4"), AColor.parseColor("#FFF5E4"), true)
                ReplayPeriod.QUARTERLY -> Triple(AColor.parseColor("#EDF6FF"), AColor.parseColor("#EDF6FF"), true)
                ReplayPeriod.YEARLY, ReplayPeriod.ALL_TIME -> Triple(AColor.parseColor("#FFFDF2"), AColor.parseColor("#FFFDF2"), true)
            }
            ReplayShareLayout.HOLO_CARD -> when (data.period) {
                ReplayPeriod.WEEKLY -> Triple(AColor.parseColor("#CCFF00"), AColor.parseColor("#CCFF00"), true)
                ReplayPeriod.MONTHLY -> Triple(AColor.parseColor("#FF8A3D"), AColor.parseColor("#FF8A3D"), true)
                ReplayPeriod.QUARTERLY -> Triple(AColor.parseColor("#5C9BFF"), AColor.parseColor("#5C9BFF"), true)
                ReplayPeriod.YEARLY, ReplayPeriod.ALL_TIME -> Triple(AColor.parseColor("#FFD23F"), AColor.parseColor("#FFD23F"), true)
            }
            ReplayShareLayout.BENTO_GRID -> when (data.period) {
                ReplayPeriod.WEEKLY -> Triple(AColor.parseColor("#FFFBF0"), AColor.parseColor("#FFFBF0"), true)
                ReplayPeriod.MONTHLY -> Triple(AColor.parseColor("#FFF6E5"), AColor.parseColor("#FFF6E5"), true)
                ReplayPeriod.QUARTERLY -> Triple(AColor.parseColor("#F0F7FF"), AColor.parseColor("#F0F7FF"), true)
                ReplayPeriod.YEARLY, ReplayPeriod.ALL_TIME -> Triple(AColor.parseColor("#FFF8DC"), AColor.parseColor("#FFF8DC"), true)
            }
            ReplayShareLayout.RECEIPT_STRIP -> Triple(periodPrimary, periodPrimary, true)
            ReplayShareLayout.AUDIO_DNA -> Triple(AColor.parseColor("#111111"), AColor.parseColor("#111111"), false)
        }
        canvas.drawRect(0f, 0f, w, h, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgTop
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
     * Hand-crafted Neo-Brutalist Bounzy Mascot rendered natively onto Android Canvas!
     * Gives every saved Replay PNG & MP4 genuine brand personality with bold ink & headphones.
     */
    private fun drawCanvasBounzy(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        sizePx: Float,
        animPhase: Float,
        bodyColor: Int = LIME,
        earcupColor: Int = PINK,
        lightRim: Boolean = false
    ) {
        val u = sizePx
        val bob = -abs(sin(animPhase * 2f * PI.toFloat())) * u * 0.08f
        val y = cy + bob
        val strokeW = (u * 0.055f).coerceAtLeast(3f)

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
        }

        // Ground shadow
        canvas.drawOval(
            RectF(cx - u * 0.28f, cy + u * 0.34f, cx + u * 0.28f, cy + u * 0.44f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.argb(85, 17, 17, 17) }
        )

        // Cartoon legs
        val lStart = cx - u * 0.12f
        val rStart = cx + u * 0.12f
        val legTop = y + u * 0.20f
        val legBot = cy + u * 0.37f
        if (lightRim) {
            canvas.drawLine(lStart, legTop, lStart - u * 0.04f, legBot, rimStroke)
            canvas.drawLine(rStart, legTop, rStart + u * 0.04f, legBot, rimStroke)
        }
        canvas.drawLine(lStart, legTop, lStart - u * 0.04f, legBot, inkStroke)
        canvas.drawLine(rStart, legTop, rStart + u * 0.04f, legBot, inkStroke)

        // Headphone arch
        val bw = u * 0.58f
        val bh = u * 0.48f
        val bodyRect = RectF(cx - bw * 0.5f, y - bh * 0.5f, cx + bw * 0.5f, y + bh * 0.5f)
        val archRect = RectF(cx - bw * 0.60f, bodyRect.top - bh * 0.26f, cx + bw * 0.60f, bodyRect.bottom + bh * 0.14f)
        if (lightRim) canvas.drawArc(archRect, 190f, 160f, false, rimStroke)
        canvas.drawArc(archRect, 190f, 160f, false, inkStroke)

        // Body with hard shadow
        val rCorner = u * 0.17f
        canvas.drawRoundRect(
            RectF(bodyRect.left + u * 0.05f, bodyRect.top + u * 0.05f, bodyRect.right + u * 0.05f, bodyRect.bottom + u * 0.05f),
            rCorner, rCorner, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK }
        )
        canvas.drawRoundRect(bodyRect, rCorner, rCorner, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bodyColor })
        canvas.drawRoundRect(bodyRect, rCorner, rCorner, inkStroke)

        // Earcups
        val cupW = u * 0.14f
        val cupH = u * 0.24f
        val leftCup = RectF(bodyRect.left - cupW * 0.72f, y - cupH * 0.5f, bodyRect.left + cupW * 0.28f, y + cupH * 0.5f)
        val rightCup = RectF(bodyRect.right - cupW * 0.28f, y - cupH * 0.5f, bodyRect.right + cupW * 0.72f, y + cupH * 0.5f)
        val cupFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = earcupColor }
        canvas.drawRoundRect(leftCup, u * 0.06f, u * 0.06f, cupFill)
        canvas.drawRoundRect(leftCup, u * 0.06f, u * 0.06f, inkStroke)
        canvas.drawRoundRect(rightCup, u * 0.06f, u * 0.06f, cupFill)
        canvas.drawRoundRect(rightCup, u * 0.06f, u * 0.06f, inkStroke)

        // Joyful eyes + white highlights + big grin
        val eyeY = y - bh * 0.07f
        val eyeR = u * 0.056f
        val eyeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK }
        val glintFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.WHITE }
        canvas.drawCircle(cx - bw * 0.20f, eyeY, eyeR, eyeFill)
        canvas.drawCircle(cx + bw * 0.20f, eyeY, eyeR, eyeFill)
        canvas.drawCircle(cx - bw * 0.20f - eyeR * 0.3f, eyeY - eyeR * 0.3f, eyeR * 0.34f, glintFill)
        canvas.drawCircle(cx + bw * 0.20f - eyeR * 0.3f, eyeY - eyeR * 0.3f, eyeR * 0.34f, glintFill)

        // Rosy blush + happy smile
        val blush = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SOFT_PINK }
        canvas.drawCircle(cx - bw * 0.31f, y + bh * 0.08f, u * 0.042f, blush)
        canvas.drawCircle(cx + bw * 0.31f, y + bh * 0.08f, u * 0.042f, blush)
        canvas.drawArc(
            RectF(cx - bw * 0.16f, y - bh * 0.02f, cx + bw * 0.16f, y + bh * 0.22f),
            16f, 148f, false, inkStroke
        )
    }

    // =========================================================================
    // LAYOUT 0: VINYL MAGAZINE COVER (Spotify Wrapped × Apple Music Replay × Neo-Brutalism)
    // =========================================================================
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
        val pad = 56f * s
        val periodPrimary = runCatching { AColor.parseColor(data.themePackHex) }.getOrDefault(LIME)
        val periodSecondary = runCatching { AColor.parseColor(data.themeSecondaryHex) }.getOrDefault(PINK)
        val countFrac = if (isStaticExport) 1f else (animPhase * 2.2f).coerceIn(0.18f, 1f)
        val shownMins = (data.totalMinutes * countFrac).toInt()

        // Bold Magazine Masthead Banner
        val mastRect = RectF(pad, 78f * s, w - pad, 268f * s)
        drawBrutalBox(canvas, mastRect, 26f * s, INK, INK, 6f * s, 14f * s, shadowColor = periodPrimary)
        drawBrutalPill(canvas, mastRect.left + 26f * s, mastRect.top + 22f * s, "ISSUE ${data.yearLabel} // ${data.periodLabel.uppercase(Locale.US)}", periodPrimary, INK, fonts.mono, s, 20f)
        val volTag = "★ HI-FI PRESS"
        val volP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = fonts.mono; color = GOLD; textSize = 21f * s }
        canvas.drawText(volTag, mastRect.right - 28f * s - volP.measureText(volTag), mastRect.top + 56f * s, volP)
        val mastTitle = "BOUNZE! REPLAY"
        val mastP = fitTextPaint(mastTitle, mastRect.width() - 56f * s, fonts.display, 84f * s, 50f * s, CREAM)
        canvas.drawText(mastTitle, mastRect.left + 26f * s, mastRect.bottom - 26f * s, mastP)

        // Centerpiece Editorial Stage: Giant #1 Album Sleeve + Glossy 180g Spinning Black Vinyl Peeking Right!
        val heroCard = RectF(pad, 304f * s, w - pad, 922f * s)
        drawBrutalBox(canvas, heroCard, 30f * s, periodPrimary, INK, 8f * s, 14f * s)

        val topTrack = data.topTracks.firstOrNull()
        val topArtist = data.topArtists.firstOrNull()
        val sleeveSize = 390f * s
        val sleeveLeft = heroCard.left + 38f * s
        val sleeveTop = heroCard.top + 42f * s
        val discCx = sleeveLeft + sleeveSize + 72f * s
        val discCy = sleeveTop + sleeveSize * 0.5f
        val discR = sleeveSize * 0.47f

        // Authentic 180g Jet-Black Vinyl Disc with realistic concentric micro-grooves & stationary studio sheen!
        canvas.drawCircle(discCx + 10f * s, discCy + 10f * s, discR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.argb(120, 0, 0, 0) })
        canvas.drawCircle(discCx, discCy, discR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.parseColor("#0B0C10") })
        val grooveP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AColor.argb(34, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 2.2f * s
        }
        for (g in 1..11) {
            val gf = 0.44f + g * 0.046f
            canvas.drawCircle(discCx, discCy, discR * gf, grooveP)
        }
        // Stationary diagonal vinyl sheen (like real studio light reflecting across lacquer!)
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                discCx - discR, discCy - discR,
                discCx + discR, discCy + discR,
                intArrayOf(AColor.TRANSPARENT, AColor.argb(72, 255, 255, 255), AColor.TRANSPARENT, AColor.argb(54, 255, 255, 255), AColor.TRANSPARENT),
                floatArrayOf(0f, 0.28f, 0.50f, 0.74f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(discCx, discCy, discR * 0.96f, sheenPaint)
        canvas.drawCircle(discCx, discCy, discR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 6f * s })
        // Circular Center Label + Spindle
        canvas.drawCircle(discCx, discCy, discR * 0.36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = periodSecondary })
        canvas.drawCircle(discCx, discCy, discR * 0.36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 4f * s })
        canvas.drawCircle(discCx, discCy, discR * 0.10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM })
        canvas.drawCircle(discCx, discCy, discR * 0.05f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK })

        // Real #1 Album Cover Sleeve on Left (Overlapping the vinyl cleanly)
        drawFramedAlbumCover(
            canvas = canvas,
            bmp = topTrack?.first?.id?.let { art.trackArtById[it] },
            rect = RectF(sleeveLeft, sleeveTop, sleeveLeft + sleeveSize, sleeveTop + sleeveSize),
            radius = 22f * s,
            s = s,
            fallbackColor = periodSecondary,
            fallbackInitial = topTrack?.first?.title?.take(1) ?: "B",
            displayTypeface = fonts.display
        )
        // Collector Sticker Stamp on Corner of Sleeve
        drawBrutalPill(canvas, sleeveLeft + 16f * s, sleeveTop + 16f * s, "#1 ANTHEM", INK, LIME, fonts.mono, s, 20f)

        // Anthem Title & Artist Strip at Bottom of Hero Card
        val captionTop = sleeveTop + sleeveSize + 34f * s
        val capRect = RectF(heroCard.left + 28f * s, captionTop, heroCard.right - 28f * s, heroCard.bottom - 26f * s)
        drawBrutalBox(canvas, capRect, 20f * s, CREAM, INK, 5.5f * s, 8f * s)
        val songTitle = (topTrack?.first?.title ?: "PLAY SONGS TO UNLOCK").uppercase(Locale.US)
        val songP = fitTextPaint(songTitle, capRect.width() - 160f * s, fonts.display, 42f * s, 24f * s, INK)
        drawClippedText(canvas, songTitle, capRect.left + 26f * s, capRect.top + 58f * s, capRect.width() - 160f * s, songP)
        val artStr = "${topTrack?.first?.artist ?: topArtist?.first ?: "BOUNZE!"}  ·  ${topTrack?.second ?: data.totalPlays} PLAYS"
        drawClippedText(canvas, artStr.uppercase(Locale.US), capRect.left + 26f * s, capRect.top + 104f * s, capRect.width() - 160f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = AColor.parseColor("#334155"); textSize = 22f * s
        })
        drawCanvasBounzy(canvas, capRect.right - 72f * s, capRect.centerY() + 2f * s, 96f * s, animPhase, LIME, PINK)

        // Middle Split Editorial Row: Giant Minutes Tile (Left) + Top 4 Album Cover Collage (Right)
        val midTop = heroCard.bottom + 32f * s
        val midBot = midTop + 382f * s
        val leftW = (w - pad * 2f - 24f * s) * 0.54f
        val leftCard = RectF(pad, midTop, pad + leftW, midBot)
        drawBrutalBox(canvas, leftCard, 26f * s, INK, INK, 6f * s, 12f * s, shadowColor = SOFT_PINK)
        canvas.drawText("TOTAL LISTENING", leftCard.left + 28f * s, leftCard.top + 52f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = LIME; textSize = 21f * s
        })
        val minText = "$shownMins"
        val minP = fitTextPaint(minText, leftCard.width() - 56f * s, fonts.display, 114f * s, 60f * s, CREAM)
        canvas.drawText(minText, leftCard.left + 26f * s, leftCard.top + 186f * s, minP)
        canvas.drawText("MINUTES  ·  ${data.totalPlays} PLAYS", leftCard.left + 28f * s, leftCard.top + 234f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = CYAN; textSize = 21f * s
        })
        val pText = data.personaTitle.uppercase(Locale.US)
        drawClippedText(canvas, pText, leftCard.left + 28f * s, leftCard.bottom - 76f * s, leftCard.width() - 56f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.headline; color = GOLD; textSize = 26f * s
        })
        drawClippedText(canvas, "TOP ARTIST: ${(topArtist?.first ?: "YOUR LIBRARY").uppercase(Locale.US)}", leftCard.left + 28f * s, leftCard.bottom - 34f * s, leftCard.width() - 56f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = SOFT_PINK; textSize = 20f * s
        })

        // Right: 2×2 Album Cover Collage Card (Apple Music / YouTube Recap style!)
        val rightCard = RectF(leftCard.right + 24f * s, midTop, w - pad, midBot)
        drawBrutalBox(canvas, rightCard, 26f * s, CREAM, INK, 7f * s, 12f * s)
        canvas.drawText("HEAVY ROTATION", rightCard.left + 22f * s, rightCard.top + 42f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = INK; textSize = 19f * s
        })
        val cellGap = 14f * s
        val gridPad = 20f * s
        val cellSize = ((rightCard.width() - gridPad * 2f - cellGap) * 0.5f).coerceAtMost((rightCard.height() - 78f * s - cellGap) * 0.5f)
        val collageColors = listOf(LIME, SOFT_PINK, CYAN, GOLD)
        for (i in 0 until 4) {
            val col = i % 2
            val row = i / 2
            val cx0 = rightCard.left + gridPad + col * (cellSize + cellGap)
            val cy0 = rightCard.top + 58f * s + row * (cellSize + cellGap)
            val tr = data.topTracks.getOrNull(i)?.first
            drawFramedAlbumCover(
                canvas = canvas,
                bmp = tr?.id?.let { art.trackArtById[it] },
                rect = RectF(cx0, cy0, cx0 + cellSize, cy0 + cellSize),
                radius = 14f * s,
                s = s * 0.65f,
                fallbackColor = collageColors[i],
                fallbackInitial = tr?.title?.take(1) ?: "${i + 1}",
                displayTypeface = fonts.display
            )
        }

        // Bottom 3-Pill Stats Ribbon + Scannable Barcode & QR Strip
        val ribbonTop = midBot + 28f * s
        val pillW = (w - pad * 2f - 28f * s) / 3f
        val pills = listOf(
            Triple("${data.uniqueArtists}", "ARTISTS", SOFT_PINK),
            Triple(if (data.avgBpm > 0) "${data.avgBpm}" else "HI-FI", "AVG BPM", CYAN),
            Triple("${data.losslessPercent}%", "LOSSLESS", GOLD)
        )
        pills.forEachIndexed { idx, (v, lbl, col) ->
            val pr = RectF(pad + idx * (pillW + 14f * s), ribbonTop, pad + idx * (pillW + 14f * s) + pillW, ribbonTop + 142f * s)
            drawBrutalBox(canvas, pr, 20f * s, col, INK, 6f * s, 9f * s)
            val vp = fitTextPaint(v, pr.width() - 28f * s, fonts.display, 50f * s, 28f * s, INK)
            vp.textAlign = Paint.Align.CENTER
            canvas.drawText(v, pr.centerX(), pr.top + 78f * s, vp)
            canvas.drawText(lbl, pr.centerX(), pr.bottom - 24f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.mono; color = INK; textSize = 19f * s; textAlign = Paint.Align.CENTER
            })
        }

        val foot = RectF(pad, ribbonTop + 174f * s, w - pad, h - 104f * s)
        drawBrutalBox(canvas, foot, 24f * s, AColor.WHITE, INK, 7f * s, 12f * s)
        RealBarcodeEncoder.drawCode128OnAndroidCanvas(
            canvas, "BOUNZE-ZINE-${data.yearLabel}-${data.totalMinutes}M",
            foot.left + 28f * s, foot.top + 36f * s, foot.width() - 242f * s, (foot.height() - 72f * s).coerceAtLeast(80f * s), INK, AColor.WHITE
        )
        val qrSize = (foot.height() - 56f * s).coerceIn(110f * s, 174f * s)
        RealBarcodeEncoder.drawQrOnAndroidCanvas(
            canvas, "BOUNZE! Replay ${data.yearLabel} | ${data.totalMinutes}m | #1 ${topTrack?.first?.title ?: "Hi-Fi"}",
            foot.right - qrSize - 24f * s, foot.centerY() - qrSize * 0.5f, qrSize, INK, AColor.WHITE
        )
    }

    // =========================================================================
    // LAYOUT 1: HOLO COLLECTOR EDITION (Spotify-Wrapped × Holo TCG Magazine)
    // =========================================================================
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

        // Outer Holo Gold Foil Frame with Heavy Ink Shadow
        val outer = RectF(64f * s, 96f * s, w - 64f * s, h - 108f * s)
        drawBrutalBox(canvas, outer, 42f * s, GOLD, AColor.parseColor("#080910"), 10f * s, 18f * s)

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

        // Top Row: Rarity Stamp + HP Badge
        val rarityText = if (data.totalMinutes >= 300 || data.losslessPercent >= 40) "★ SECRET HOLO EX" else "★ COLLECTOR HOLO"
        drawBrutalPill(canvas, inner.left + 32f * s, inner.top + 30f * s, rarityText, INK, LIME, fonts.mono, s, 22f)

        val hpText = "${data.totalMinutes.coerceAtLeast(1)} MIN"
        val hpPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.display
            color = AColor.parseColor("#D90429")
            textSize = 40f * s
        }
        val hpW = hpPaint.measureText(hpText)
        canvas.drawText(hpText, inner.right - 34f * s - hpW, inner.top + 74f * s, hpPaint)

        // Editorial Display Persona Title (auto-fitted, zero truncation ugliness!)
        val personaTitle = data.personaTitle.uppercase(Locale.US)
        val personaPaint = fitTextPaint(personaTitle, inner.width() - 68f * s, fonts.display, 58f * s, 34f * s, INK)
        canvas.drawText(personaTitle, inner.left + 34f * s, inner.top + 158f * s, personaPaint)

        // Hero Stage Window (Dark Obsidian with Animated Diagonal Prism + Album Art + Peeking Vinyl + Minutes!)
        val stageRect = RectF(inner.left + 32f * s, inner.top + 190f * s, inner.right - 32f * s, inner.top + 796f * s)
        drawBrutalBox(canvas, stageRect, 26f * s, AColor.parseColor("#111320"), INK, 7f * s, 10f * s)

        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(stageRect, 26f * s, 26f * s, Path.Direction.CW) })
        val prismPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AColor.argb(38, 204, 255, 0)
            strokeWidth = 34f * s
        }
        for (i in -2..6) {
            val ox = (i * 150f + animPhase * 240f) * s
            canvas.drawLine(stageRect.left + ox, stageRect.top, stageRect.left + ox - 240f * s, stageRect.bottom, prismPaint)
        }
        canvas.restore()

        val monoCyan = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono
            color = CYAN
            textSize = 23f * s
            letterSpacing = 0.06f
        }
        canvas.drawText("BOUNZE! REPLAY ${data.yearLabel} // CARD #0${(cardIndex.coerceIn(0, 7)) + 1}", stageRect.left + 32f * s, stageRect.top + 56f * s, monoCyan)

        // Left side of stage: Giant Minutes Hero + Bounzy Mascot
        val numStr = shownMins.toString()
        val bigNumPaint = fitTextPaint(numStr, 360f * s, fonts.display, 128f * s, 74f * s, LIME)
        canvas.drawText(numStr, stageRect.left + 32f * s, stageRect.top + 206f * s, bigNumPaint)
        canvas.drawText("MINUTES LISTENED", stageRect.left + 36f * s, stageRect.top + 252f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono
            color = AColor.WHITE
            textSize = 24f * s
        })

        // Right side of stage: Spinning Vinyl peeking behind Real Framed #1 Album Art!
        val topTrack = data.topTracks.firstOrNull()
        val topArtist = data.topArtists.firstOrNull()
        val coverSize = 248f * s
        val coverLeft = stageRect.right - coverSize - 64f * s
        val coverTop = stageRect.top + 82f * s
        // Peeking vinyl disc
        val discCx = coverLeft + coverSize - 24f * s
        val discCy = coverTop + coverSize * 0.5f
        val discR = coverSize * 0.45f
        canvas.drawCircle(discCx, discCy, discR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.parseColor("#1D1F2D") })
        canvas.drawCircle(discCx, discCy, discR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = LIME; style = Paint.Style.STROKE; strokeWidth = 5f * s })
        canvas.drawCircle(discCx, discCy, discR * 0.36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PINK })
        canvas.drawCircle(discCx, discCy, discR * 0.12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM })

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

        // #1 Anthem Banner Card inside stage
        val anthemRect = RectF(stageRect.left + 28f * s, stageRect.top + 372f * s, stageRect.right - 28f * s, stageRect.bottom - 28f * s)
        drawBrutalBox(canvas, anthemRect, 20f * s, AColor.parseColor("#1B1E31"), LIME, 4.5f * s, 0f)
        canvas.drawText("★ #1 ANTHEM OF THE ${data.periodLabel.uppercase(Locale.US)}", anthemRect.left + 26f * s, anthemRect.top + 46f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono
            color = GOLD
            textSize = 21f * s
        })
        val anthemTitle = (topTrack?.first?.title ?: "PLAY SONGS TO UNLOCK").uppercase(Locale.US)
        val anthemTitlePaint = fitTextPaint(anthemTitle, anthemRect.width() - 150f * s, fonts.headline, 38f * s, 24f * s, AColor.WHITE)
        drawClippedText(canvas, anthemTitle, anthemRect.left + 26f * s, anthemRect.top + 102f * s, anthemRect.width() - 150f * s, anthemTitlePaint)
        val artistLine = "${topArtist?.first ?: (topTrack?.first?.artist ?: "BOUNZE! COLLECTOR")}  ·  ${topTrack?.second ?: data.totalPlays} PLAYS"
        drawClippedText(canvas, artistLine, anthemRect.left + 26f * s, anthemRect.top + 150f * s, anthemRect.width() - 150f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono
            color = SOFT_PINK
            textSize = 23f * s
        })
        // Bounzy mascot vibing on right of #1 Anthem banner
        drawCanvasBounzy(canvas, anthemRect.right - 68f * s, anthemRect.centerY() + 6f * s, 94f * s, animPhase, LIME, PINK, lightRim = true)

        // 3 Crisp Stat Pill Rows
        val rowTop = stageRect.bottom + 36f * s
        drawEditorialStatRow(canvas, inner.left + 32f * s, rowTop, inner.width() - 64f * s, LIME, "TOP ROTATION", "${data.uniqueTracks} UNIQUE TRACKS", "${data.totalPlays} PLAYS", s, fonts)
        drawEditorialStatRow(canvas, inner.left + 32f * s, rowTop + 114f * s, inner.width() - 64f * s, CYAN, "SONIC TEMPO", if (data.avgBpm > 0) "${data.avgBpm} AVG BPM" else "PURE GROOVE", "${data.losslessPercent}% HI-RES", s, fonts)
        drawEditorialStatRow(canvas, inner.left + 32f * s, rowTop + 228f * s, inner.width() - 64f * s, SOFT_PINK, "PEAK WINDOW", data.peakHourLabel.uppercase(Locale.US), "${data.uniqueArtists} ARTISTS", s, fonts)

        // Top 3 Mini Chart Strip with Real Thumbnails
        val listTop = rowTop + 356f * s
        data.topTracks.take(3).forEachIndexed { idx, (tr, cnt) ->
            val yRow = listTop + idx * 78f * s
            val thumbRect = RectF(inner.left + 34f * s, yRow, inner.left + 94f * s, yRow + 60f * s)
            drawFramedAlbumCover(canvas, art.trackArtById[tr.id], thumbRect, 12f * s, s * 0.65f, listOf(LIME, CYAN, SOFT_PINK)[idx], tr.title.take(1), fonts.display)
            drawClippedText(canvas, "0${idx + 1}  ${tr.title}", inner.left + 114f * s, yRow + 28f * s, inner.width() - 256f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.headline
                color = INK
                textSize = 25f * s
            })
            drawClippedText(canvas, tr.artist, inner.left + 114f * s, yRow + 56f * s, inner.width() - 256f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.body
                color = AColor.parseColor("#3E4357")
                textSize = 21f * s
            })
            val cLbl = "${cnt}×"
            val cPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = fonts.mono; color = INK; textSize = 26f * s }
            canvas.drawText(cLbl, inner.right - 38f * s - cPaint.measureText(cLbl), yRow + 40f * s, cPaint)
        }

        // Scannable Code-128B Barcode + Real QR Code Footer
        val footY = inner.bottom - 178f * s
        RealBarcodeEncoder.drawCode128OnAndroidCanvas(
            canvas, "BOUNZE-${data.yearLabel}-${data.totalMinutes}M",
            inner.left + 34f * s, footY + 26f * s, inner.width() - 246f * s, 108f * s, INK, AColor.WHITE, maxChars = 22
        )
        RealBarcodeEncoder.drawQrOnAndroidCanvas(
            canvas, "BOUNZE! Replay ${data.yearLabel} | ${data.personaTitle} | ${data.totalMinutes}m | #1 ${topTrack?.first?.title ?: "Hi-Fi"}",
            inner.right - 180f * s, footY + 10f * s, 144f * s, INK, AColor.WHITE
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
        drawBrutalBox(canvas, rect, 18f * s, AColor.WHITE, INK, 4.5f * s, 7f * s)
        // Left accent color bar
        canvas.drawRoundRect(
            RectF(x + 12f * s, top + 14f * s, x + 28f * s, top + 78f * s),
            6f * s, 6f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        )
        val powP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono
            color = AColor.parseColor("#D90429")
            textSize = 27f * s
        }
        val powW = powP.measureText(power)
        val maxTextW = width - powW - 76f * s
        drawClippedText(canvas, kicker, x + 44f * s, top + 40f * s, maxTextW, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.display
            color = INK
            textSize = 27f * s
        })
        drawClippedText(canvas, subtitle, x + 44f * s, top + 74f * s, maxTextW, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono
            color = AColor.parseColor("#475569")
            textSize = 21f * s
        })
        canvas.drawText(power, x + width - 24f * s - powW, top + 56f * s, powP)
    }

    // =========================================================================
    // LAYOUT 2: EDITORIAL BENTO POSTER (Bold Blocks + Real Cover Art Top-5)
    // =========================================================================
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
        val pad = 64f * s
        val countFrac = if (isStaticExport) 1f else (animPhase * 2.2f).coerceIn(0.15f, 1f)
        val shownMins = (data.totalMinutes * countFrac).toInt()
        val shownPlays = (data.totalPlays * countFrac).toInt()

        // Top Brand Header + Bounzy Sticker
        drawBrutalPill(canvas, pad, 86f * s, "BOUNZE! REPLAY ${data.yearLabel}", INK, LIME, fonts.mono, s, 23f)
        drawCanvasBounzy(canvas, w - pad - 54f * s, 146f * s, 112f * s, animPhase, LIME, PINK)

        val headTitle = data.personaTitle.uppercase(Locale.US)
        val headPaint = fitTextPaint(headTitle, w - pad * 2f - 130f * s, fonts.display, 58f * s, 34f * s, INK)
        canvas.drawText(headTitle, pad, 214f * s, headPaint)

        val colW = (w - pad * 2f - 26f * s) * 0.5f
        drawBentoTile(canvas, RectF(pad, 250f * s, pad + colW, 536f * s), LIME, "MINUTES LISTENED", "$shownMins", "${data.periodLabel.uppercase(Locale.US)} TOTAL", s, fonts)
        drawBentoTile(canvas, RectF(pad + colW + 26f * s, 250f * s, w - pad, 536f * s), SOFT_PINK, "PLAY SESSIONS", "$shownPlays", "${data.uniqueArtists} ARTISTS", s, fonts)

        // Full-Width Obsidian Top 5 Tracks Card WITH REAL COVER ART THUMBNAILS!
        val tracksRect = RectF(pad, 568f * s, w - pad, 1218f * s)
        drawBrutalBox(canvas, tracksRect, 28f * s, AColor.parseColor("#121420"), INK, 8f * s, 14f * s)
        drawBrutalPill(canvas, tracksRect.left + 30f * s, tracksRect.top + 28f * s, "★ TOP 5 TRACKS ON REPEAT", LIME, INK, fonts.mono, s, 22f)

        val tracksToShow = data.topTracks.take(5)
        val maxPlays = (tracksToShow.firstOrNull()?.second ?: 1).coerceAtLeast(1)
        if (tracksToShow.isEmpty()) {
            canvas.drawText("SPIN TRACKS IN BOUNZE! TO BUILD YOUR TOP 5", tracksRect.left + 34f * s, tracksRect.top + 180f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.mono; color = AColor.WHITE; textSize = 24f * s
            })
        } else {
            val rankColors = listOf(LIME, SOFT_PINK, CYAN, GOLD, LILAC)
            tracksToShow.forEachIndexed { idx, (tr, cnt) ->
                val rowTop = tracksRect.top + 114f * s + idx * 102f * s
                val rkColor = rankColors[idx % rankColors.size]
                // Rank pill
                val rkRect = RectF(tracksRect.left + 30f * s, rowTop + 12f * s, tracksRect.left + 90f * s, rowTop + 72f * s)
                drawBrutalBox(canvas, rkRect, 12f * s, rkColor, INK, 3.5f * s, 4f * s)
                val rkP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = fonts.display; color = INK; textSize = 28f * s; textAlign = Paint.Align.CENTER
                }
                val fm = rkP.fontMetrics
                canvas.drawText("0${idx + 1}", rkRect.centerX(), rkRect.centerY() - (fm.ascent + fm.descent) * 0.5f, rkP)

                // Album Art Thumbnail
                val thumbRect = RectF(tracksRect.left + 108f * s, rowTop + 6f * s, tracksRect.left + 180f * s, rowTop + 78f * s)
                drawFramedAlbumCover(canvas, art.trackArtById[tr.id], thumbRect, 14f * s, s * 0.65f, rkColor, tr.title.take(1), fonts.display)

                val textLeft = tracksRect.left + 202f * s
                val playText = "${cnt}×"
                val playPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = fonts.mono; color = rkColor; textSize = 26f * s }
                val pw = playPaint.measureText(playText)
                val availW = tracksRect.right - textLeft - pw - 42f * s

                drawClippedText(canvas, tr.title, textLeft, rowTop + 34f * s, availW, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = fonts.headline; color = AColor.WHITE; textSize = 28f * s
                })
                drawClippedText(canvas, tr.artist, textLeft, rowTop + 66f * s, availW, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = fonts.body; color = AColor.parseColor("#CBD5E1"); textSize = 21f * s
                })
                canvas.drawText(playText, tracksRect.right - 32f * s - pw, rowTop + 44f * s, playPaint)

                // Proportional mini play-bar under each track
                val barW = (tracksRect.right - textLeft - 32f * s) * (cnt.toFloat() / maxPlays.toFloat()).coerceIn(0.16f, 1f)
                canvas.drawRoundRect(
                    RectF(textLeft, rowTop + 80f * s, textLeft + barW, rowTop + 88f * s),
                    4f * s, 4f * s,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = rkColor }
                )
            }
        }

        // Row 3: Tempo + Peak Vibe Bento Tiles
        drawBentoTile(canvas, RectF(pad, 1250f * s, pad + colW, 1528f * s), CYAN, "AVG TEMPO", if (data.avgBpm > 0) "${data.avgBpm}" else "—", "BPM · ${data.losslessPercent}% HI-RES", s, fonts)
        drawBentoTile(canvas, RectF(pad + colW + 26f * s, 1250f * s, w - pad, 1528f * s), GOLD, "PEAK HOUR", data.peakHourLabel.substringBefore(" ·").uppercase(Locale.US), "${data.uniqueTracks} UNIQUE SONGS", s, fonts)

        // Row 4: Scannable Barcode & QR Footer
        val footRect = RectF(pad, 1560f * s, w - pad, 1806f * s)
        drawBrutalBox(canvas, footRect, 24f * s, AColor.WHITE, INK, 7f * s, 12f * s)
        RealBarcodeEncoder.drawCode128OnAndroidCanvas(
            canvas, "BOUNZE-BENTO-${data.totalMinutes}M",
            footRect.left + 28f * s, footRect.top + 38f * s, footRect.width() - 246f * s, 138f * s, INK, AColor.WHITE
        )
        RealBarcodeEncoder.drawQrOnAndroidCanvas(
            canvas, "BOUNZE! Replay ${data.yearLabel} | ${data.totalMinutes}m | ${data.personaTitle}",
            footRect.right - 196f * s, footRect.top + 34f * s, 172f * s, INK, AColor.WHITE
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
        canvas.drawText(kicker, rect.left + 26f * s, rect.top + 52f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = INK; textSize = 21f * s
        })
        val valPaint = fitTextPaint(value, rect.width() - 52f * s, fonts.display, 84f * s, 40f * s, INK)
        canvas.drawText(value, rect.left + 26f * s, rect.top + 174f * s, valPaint)
        drawClippedText(canvas, sub, rect.left + 26f * s, rect.bottom - 30f * s, rect.width() - 52f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = AColor.parseColor("#232533"); textSize = 21f * s
        })
    }

    // =========================================================================
    // LAYOUT 3: DESIGNER THERMAL RECEIPT (Jagged Paper Cut + Brand Mono + Art)
    // =========================================================================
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
        val left = 96f * s
        val right = w - 96f * s
        val top = 112f * s
        val bottom = h - 120f * s
        val paperW = right - left
        val toothW = 26f * s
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

        // Hard drop shadow + crisp thermal paper with jagged cuts
        canvas.drawPath(buildZigZagPaper(18f * s, 18f * s), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK })
        canvas.drawPath(buildZigZagPaper(0f, 0f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM })
        canvas.drawPath(buildZigZagPaper(0f, 0f), Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK; style = Paint.Style.STROKE; strokeWidth = 7f * s; strokeJoin = Paint.Join.MITER
        })

        val cx = w * 0.5f
        val headP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.display; color = INK; textSize = 54f * s; textAlign = Paint.Align.CENTER
        }
        val monoCenter = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = INK; textSize = 23f * s; textAlign = Paint.Align.CENTER
        }
        val monoLeft = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = INK; textSize = 25f * s
        }
        val monoSub = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.body; color = AColor.parseColor("#475569"); textSize = 22f * s
        }

        drawCanvasBounzy(canvas, cx, top + 90f * s, 96f * s, animPhase, LIME, PINK)
        canvas.drawText("BOUNZE! RECEIPT", cx, top + 194f * s, headP)
        canvas.drawText("HI-RES AUDIO STORE  ·  REPLAY ${data.yearLabel}", cx, top + 236f * s, monoCenter)
        canvas.drawText("=========================================", cx, top + 280f * s, monoCenter)

        var y = top + 332f * s
        canvas.drawText("QTY  TRACK / ARTIST", left + 44f * s, y, monoLeft)
        val pLabel = "PLAYS"
        canvas.drawText(pLabel, right - 44f * s - monoLeft.measureText(pLabel), y, monoLeft)
        y += 32f * s
        canvas.drawText("-----------------------------------------", cx, y, monoCenter)
        y += 46f * s

        val items = data.topTracks.take(5)
        if (items.isEmpty()) {
            canvas.drawText("01   LISTEN TO SONGS TO PRINT", left + 44f * s, y + 20f * s, monoLeft)
            y += 90f * s
        } else {
            items.forEachIndexed { idx, (tr, cnt) ->
                val thumbRect = RectF(left + 42f * s, y - 6f * s, left + 106f * s, y + 58f * s)
                drawFramedAlbumCover(canvas, art.trackArtById[tr.id], thumbRect, 10f * s, s * 0.55f, listOf(LIME, SOFT_PINK, CYAN, GOLD, LILAC)[idx], tr.title.take(1), fonts.display)
                val cntStr = "${cnt}×"
                val cw = monoLeft.measureText(cntStr)
                val avail = paperW - 210f * s - cw
                drawClippedText(canvas, "0${idx + 1} ${tr.title.uppercase(Locale.US)}", left + 124f * s, y + 24f * s, avail, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = fonts.headline; color = INK; textSize = 25f * s
                })
                drawClippedText(canvas, tr.artist, left + 124f * s, y + 54f * s, avail, monoSub)
                canvas.drawText(cntStr, right - 44f * s - cw, y + 36f * s, monoLeft)
                y += 96f * s
            }
        }

        canvas.drawText("-----------------------------------------", cx, y + 6f * s, monoCenter)
        y += 58f * s

        fun drawTotalLine(label: String, value: String, highlight: Boolean = false) {
            val lp = TextPaint(monoLeft).apply {
                typeface = if (highlight) fonts.display else fonts.mono
                textSize = if (highlight) 30f * s else 24f * s
            }
            val vp = TextPaint(lp)
            val vw = vp.measureText(value)
            canvas.drawText(label, left + 44f * s, y, lp)
            drawClippedText(canvas, value, (right - 44f * s - vw).coerceAtLeast(left + 360f * s), y, paperW - 404f * s, vp)
            y += if (highlight) 56f * s else 46f * s
        }

        drawTotalLine("TOTAL TIME:", "${data.totalMinutes} MIN", highlight = true)
        drawTotalLine("TOP ARTIST:", (data.topArtists.firstOrNull()?.first ?: "BOUNZE!").uppercase(Locale.US))
        drawTotalLine("PERSONA:", data.personaTitle.uppercase(Locale.US))
        drawTotalLine("FIDELITY:", "${data.losslessPercent}% HI-RES · ${data.avgBpm.coerceAtLeast(90)} BPM")

        val barTop = bottom - 284f * s
        RealBarcodeEncoder.drawCode128OnAndroidCanvas(
            canvas, "RCPT-${data.yearLabel}-${data.totalMinutes}M-${data.totalPlays}P",
            left + 46f * s, barTop, paperW - 270f * s, 150f * s, INK, CREAM
        )
        RealBarcodeEncoder.drawQrOnAndroidCanvas(
            canvas, "BOUNZE! Receipt ${data.yearLabel}: ${data.totalMinutes}m | #1 ${items.firstOrNull()?.first?.title ?: "Music"}",
            right - 210f * s, barTop, 162f * s, INK, CREAM
        )
        canvas.drawText("★ THANK YOU FOR BOUNZING IN HI-RES ★", cx, bottom - 68f * s, monoCenter)
    }

    // =========================================================================
    // LAYOUT 4: AUDIO DNA SONIC POSTER (24-Hour Brutal EQ + Headliner Ranks)
    // =========================================================================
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
        val pad = 64f * s
        drawBrutalPill(canvas, pad, 92f * s, "AUDIO DNA  //  ${data.yearLabel}", LIME, INK, fonts.mono, s, 23f)
        drawCanvasBounzy(canvas, w - pad - 54f * s, 152f * s, 112f * s, animPhase, LIME, CYAN, lightRim = true)

        val pTitle = data.personaTitle.uppercase(Locale.US)
        val titleP = fitTextPaint(pTitle, w - pad * 2f - 130f * s, fonts.display, 60f * s, 34f * s, AColor.WHITE)
        canvas.drawText(pTitle, pad, 224f * s, titleP)

        // 24-Hour Neo-Brutal EQ Spectrum Card
        val waveRect = RectF(pad, 266f * s, w - pad, 826f * s)
        drawBrutalBox(canvas, waveRect, 28f * s, AColor.parseColor("#131826"), LIME, 6f * s, 14f * s, shadowColor = LIME)
        canvas.drawText("24-HOUR SONIC ACTIVITY CLOCK", waveRect.left + 32f * s, waveRect.top + 56f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = LIME; textSize = 24f * s
        })

        val maxH = (data.hourlyDistribution.maxOrNull() ?: 1).coerceAtLeast(1)
        val barAreaW = waveRect.width() - 64f * s
        val barW = barAreaW / 24f
        val barBaseY = waveRect.bottom - 76f * s
        val barFill = Paint(Paint.ANTI_ALIAS_FLAG)
        val barStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 3f * s }
        val peakCap = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM }
        val grow = if (isStaticExport) 1f else (animPhase * 2.0f).coerceIn(0.20f, 1f)

        for (hr in 0 until 24) {
            val v = data.hourlyDistribution.getOrElse(hr) { 0 }
            val frac = (v.toFloat() / maxH.toFloat()).coerceIn(0.10f, 1f)
            val pulse = 0.93f + 0.07f * sin(animPhase * 6.28f + hr * 0.45f)
            val bh = frac * 340f * s * grow * pulse
            barFill.color = when {
                frac >= 0.72f -> LIME
                frac >= 0.45f -> SOFT_PINK
                frac >= 0.25f -> CYAN
                else -> LILAC
            }
            val bx = waveRect.left + 32f * s + hr * barW
            val br = RectF(bx + 3.5f * s, barBaseY - bh, bx + barW - 3.5f * s, barBaseY)
            canvas.drawRoundRect(br, 6f * s, 6f * s, barFill)
            canvas.drawRoundRect(br, 6f * s, 6f * s, barStroke)
            canvas.drawRoundRect(RectF(br.left, br.top - 10f * s, br.right, br.top - 3f * s), 3f * s, 3f * s, peakCap)
        }
        canvas.drawText("PEAK ENERGY: ${data.peakHourLabel.uppercase(Locale.US)}  ·  ${data.avgBpm.coerceAtLeast(95)} AVG BPM", waveRect.left + 32f * s, waveRect.bottom - 24f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono; color = GOLD; textSize = 23f * s
        })

        // Headliner Artists Card with Bold Ink-Outlined Progress Bars
        val artCard = RectF(pad, 864f * s, w - pad, 1510f * s)
        drawBrutalBox(canvas, artCard, 28f * s, CREAM, INK, 8f * s, 14f * s)
        drawBrutalPill(canvas, artCard.left + 32f * s, artCard.top + 28f * s, "★ HEADLINER ARTISTS", INK, LIME, fonts.mono, s, 22f)

        val topArtMax = (data.topArtists.firstOrNull()?.second ?: 1).coerceAtLeast(1)
        val barColors = listOf(LIME, SOFT_PINK, CYAN, GOLD, LILAC)
        data.topArtists.take(5).forEachIndexed { idx, (artist, cnt) ->
            val ry = artCard.top + 136f * s + idx * 100f * s
            val cStr = "$cnt PLAYS"
            val cPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = fonts.mono; color = INK; textSize = 22f * s }
            val cw = cPaint.measureText(cStr)
            drawClippedText(canvas, "0${idx + 1}  ${artist.uppercase(Locale.US)}", artCard.left + 34f * s, ry, artCard.width() - cw - 88f * s, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.headline; color = INK; textSize = 30f * s
            })
            canvas.drawText(cStr, artCard.right - 34f * s - cw, ry, cPaint)

            val barFull = artCard.width() - 68f * s
            val fillFrac = (cnt.toFloat() / topArtMax.toFloat()).coerceIn(0.18f, 1f) * grow
            val trackBg = RectF(artCard.left + 34f * s, ry + 16f * s, artCard.left + 34f * s + barFull, ry + 42f * s)
            val fillRect = RectF(trackBg.left, trackBg.top, trackBg.left + barFull * fillFrac, trackBg.bottom)
            canvas.drawRoundRect(trackBg, 10f * s, 10f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.parseColor("#E6E2D5") })
            canvas.drawRoundRect(fillRect, 10f * s, 10f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = barColors[idx % barColors.size] })
            canvas.drawRoundRect(trackBg, 10f * s, 10f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 4f * s })
        }

        // Bottom Scannable DNA Footer
        val foot = RectF(pad, 1546f * s, w - pad, 1802f * s)
        drawBrutalBox(canvas, foot, 24f * s, AColor.WHITE, INK, 7f * s, 12f * s)
        RealBarcodeEncoder.drawCode128OnAndroidCanvas(canvas, "DNA-${data.avgBpm}BPM-${data.losslessPercent}PCT", foot.left + 28f * s, foot.top + 42f * s, foot.width() - 246f * s, 134f * s, INK, AColor.WHITE)
        RealBarcodeEncoder.drawQrOnAndroidCanvas(canvas, "BOUNZE! DNA ${data.yearLabel} | ${data.avgBpm}BPM | ${data.personaTitle}", foot.right - 196f * s, foot.top + 38f * s, 168f * s, INK, AColor.WHITE)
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
                encodeAnimatedStoryMp4(context, data, mp4File, width = 720, height = 1280, fps = 30, durationSec = 10)
            }.getOrDefault(false)

            if (encoded && mp4File.exists() && mp4File.length() > 8192L) {
                val saved = saveMp4ToGallery(context, mp4File)
                if (saved) {
                    "Saved 30fps Replay MP4 to Gallery (Movies/BOUNZE)!"
                } else {
                    "Saved 30fps Replay MP4 to app exports folder!"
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
     * and bouncing Bounzy mascot, saves to `Movies/BOUNZE`, and launches Instagram Stories / Share Sheet!
     */
    suspend fun shareAnimatedClipToInstagramStory(
        context: Context,
        data: BounzeReplayData,
        preferInstagram: Boolean = true
    ): Result<String> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val mp4File = File(dir, "bounze_replay_${data.periodLabel.lowercase(Locale.US)}_${System.currentTimeMillis()}.mp4")
        val encoded = runCatching {
            encodeAnimatedStoryMp4(context, data, mp4File, width = 720, height = 1280, fps = 30, durationSec = 10)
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
        val format = MediaFormat.createVideoFormat(mime, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 7_500_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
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
            for (f in 0 until totalFrames) {
                val c = inputSurface.lockCanvas(null)
                try {
                    val slideIdx = min(layouts.lastIndex, f / framesPerSlide)
                    val localT = ((f % framesPerSlide).toFloat() / framesPerSlide.toFloat()).coerceIn(0f, 1f)
                    // Smooth cubic ease-out pop-in + gentle editorial pan-zoom!
                    val inv = (1f - (localT * 5.0f).coerceIn(0f, 1f))
                    val easeIn = 1f - inv.pow(3)
                    val zoomScale = 0.94f + 0.06f * easeIn + 0.014f * localT
                    val slideY = (1f - easeIn) * height * 0.035f

                    c.save()
                    c.translate(0f, slideY)
                    c.scale(zoomScale, zoomScale, width * 0.5f, height * 0.5f)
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

                    // Crisp Neo-Brutal 4-Chapter Story Progress Rail at Top
                    val sc = width / 1080f
                    val barY = 30f * sc
                    val barPad = 42f * sc
                    val gap = 12f * sc
                    val segW = (width - barPad * 2f - gap * (layouts.size - 1)) / layouts.size
                    val barBgP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.argb(120, 17, 17, 17) }
                    val barFillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = LIME }
                    val barStrokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 2.5f * sc }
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
