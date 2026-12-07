package com.example.orng

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.orng.lyrics.LyricsTranslator
import com.example.ui.theme.OrngThemePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class LyricCardPrintLayout(val id: String, val label: String) {
    SWISS_POSTER("swiss_poster", "Swiss Print Poster"),
    RISO_ZINE("riso_zine", "Risograph Zine Sheet"),
    RECEIPT_STUB("receipt_stub", "Gig Ticket Stub")
}

data class LyricCardExportConfig(
    val widthPx: Int = 1080,
    val heightPx: Int = 1350,
    val layout: LyricCardPrintLayout = LyricCardPrintLayout.SWISS_POSTER,
    val showGridPaper: Boolean = true,
    val showRegistrationMarks: Boolean = true,
    val showBarcodeFooter: Boolean = true,
    val editionStamp: String = "BOUNZE! ARCHIVE"
)

/**
 * High-DPI Neo-Brutalist Lyric Card Renderer & PNG Exporter.
 * Supports 1-line, 2-line, and atomic ` ||| ` 3-line lyrics (Original + Pronunciation/Native Script/Baybayin +
 * Translation) with crisp contrast adaptation for both Dark and Light [OrngThemePalette] themes.
 */
internal object LyricCardExporter {

    private const val CARD_WIDTH_PX = 1080
    private const val CARD_HEIGHT_PX = 1350

    fun renderLyricCardBitmap(
        lines: List<String>,
        title: String,
        artist: String,
        palette: OrngThemePalette,
        gridPaper: Boolean = true
    ): Bitmap = renderLyricCardBitmapWithConfig(
        context = null,
        lines = lines,
        title = title,
        artist = artist,
        palette = palette,
        config = LyricCardExportConfig(showGridPaper = gridPaper)
    )

    fun renderLyricCardBitmapWithConfig(
        context: Context?,
        lines: List<String>,
        title: String,
        artist: String,
        palette: OrngThemePalette,
        config: LyricCardExportConfig = LyricCardExportConfig()
    ): Bitmap {
        val w = config.widthPx.coerceIn(720, 2160)
        val h = config.heightPx.coerceIn(720, 2700)
        val bmp = Bitmap.createBitmap((w).coerceAtLeast(1), (h).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val displayTf = loadFontOrDefault(context, R.font.archivo_black, Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD))
        val bodyTf = loadFontOrDefault(context, R.font.space_grotesk, Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD))
        val monoTf = loadFontOrDefault(context, R.font.jetbrains_mono, Typeface.create(Typeface.MONOSPACE, Typeface.BOLD))

        val bgArgb = palette.bg.toArgb()
        val surfaceArgb = palette.surface.toArgb()
        val borderArgb = palette.borderColor.toArgb()
        val accentArgb = palette.accent.toArgb()
        val accent2Argb = palette.accent2.toArgb()
        val inkOnSurface = readableInkArgb(palette.ink, palette.surface)
        val inkOnAccent = readableInkArgb(Color(0xFF111111), palette.accent)
        val mutedOnSurface = Color(inkOnSurface).copy(alpha = 0.68f).toArgb()
        val hardBlack = 0xFF111111.toInt()
        val acidLime = 0xFFCCFF00.toInt()
        val cyberCyan = 0xFF7CD4FF.toInt()
        val risoLilac = 0xFFC7B8FF.toInt()

        // 1. Base Paper / Canvas Fill
        canvas.drawColor(bgArgb)

        // 2. Optional Architectural Grid Paper + Risograph Micro Dots
        if (config.showGridPaper) {
            val gridStep = (w / 24f).coerceAtLeast(32f)
            val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color(inkOnSurface).copy(alpha = if (palette.isDark) 0.08f else 0.09f).toArgb()
                strokeWidth = 2f
            }
            var gx = gridStep
            while (gx < w) {
                canvas.drawLine(gx, 0f, gx, h.toFloat(), gridPaint)
                gx += gridStep
            }
            var gy = gridStep
            while (gy < h) {
                canvas.drawLine(0f, gy, w.toFloat(), gy, gridPaint)
                gy += gridStep
            }
        }

        // 3. Swiss Print-Shop Corner Registration Crop Marks
        if (config.showRegistrationMarks) {
            drawCornerCropMarks(
                canvas = canvas,
                w = w.toFloat(),
                h = h.toFloat(),
                markColor = Color(borderArgb).copy(alpha = 0.55f).toArgb(),
                accentDot = accentArgb
            )
        }

        // 4. Main Neo-Brutalist Frame Card with Hard Offset Drop Shadow
        val outerPad = w * 0.068f
        val shadowOff = 18f
        val cardRadius = 36f
        val cardRect = RectF(outerPad, outerPad, w - outerPad - shadowOff, h - outerPad - shadowOff)

        drawBrutalRect(
            canvas = canvas,
            rect = cardRect,
            radius = cardRadius,
            fillArgb = surfaceArgb,
            borderArgb = borderArgb,
            strokeW = 7f,
            shadowOff = shadowOff,
            shadowArgb = hardBlack
        )

        // 5. Top Editorial Banner Strip (clipped inside card top)
        val headerH = 128f
        val headerRect = RectF(cardRect.left, cardRect.top, cardRect.right, cardRect.top + headerH)
        canvas.save()
        val cardClip = Path().apply { addRoundRect(cardRect, cardRadius, cardRadius, Path.Direction.CW) }
        canvas.clipPath(cardClip)
        canvas.drawRect(headerRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb })
        canvas.drawLine(
            cardRect.left,
            headerRect.bottom,
            cardRect.right,
            headerRect.bottom,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = hardBlack; strokeWidth = 6f }
        )
        canvas.restore()
        canvas.drawRoundRect(
            cardRect,
            cardRadius,
            cardRadius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = borderArgb
                style = Paint.Style.STROKE
                strokeWidth = 7f
            }
        )

        val hdrMonoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoTf
            textSize = 26f
            color = inkOnAccent
        }
        val dateTag = SimpleDateFormat("yyyy.MM.dd", Locale.US).format(Date())
        canvas.drawText(
            config.editionStamp.uppercase(Locale.US),
            cardRect.left + 40f,
            headerRect.centerY() + 9f,
            hdrMonoPaint
        )
        val dateW = hdrMonoPaint.measureText(dateTag)
        canvas.drawText(
            dateTag,
            cardRect.right - 40f - dateW,
            headerRect.centerY() + 9f,
            hdrMonoPaint
        )

        // 6. Track Title & Artist Metadata Block
        val contentLeft = cardRect.left + 44f
        val contentRight = cardRect.right - 44f
        val contentW = (contentRight - contentLeft).toInt().coerceAtLeast(240)
        var cursorY = headerRect.bottom + 42f

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayTf
            textSize = 48f
            color = inkOnSurface
        }
        val safeTitle = title.trim().ifBlank { "Untitled Track" }.uppercase(Locale.US)
        cursorY = drawMultilineStaticText(
            canvas = canvas,
            text = safeTitle,
            left = contentLeft,
            top = cursorY,
            width = contentW,
            paint = titlePaint,
            maxLines = 2,
            lineSpacingMult = 1.08f
        ) + 10f

        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoTf
            textSize = 26f
            color = mutedOnSurface
        }
        val safeArtist = artist.trim().ifBlank { "BOUNZE! Studio" }
        cursorY = drawMultilineStaticText(
            canvas = canvas,
            text = "BY $safeArtist",
            left = contentLeft,
            top = cursorY,
            width = contentW,
            paint = artistPaint,
            maxLines = 1,
            lineSpacingMult = 1.0f
        ) + 28f

        // 7. Brutalist Architectural Accent Divider Bar
        val divRect = RectF(contentLeft, cursorY, contentRight, cursorY + 12f)
        canvas.drawRect(divRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent2Argb })
        canvas.drawRect(divRect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderArgb
            style = Paint.Style.STROKE
            strokeWidth = 3f
        })
        cursorY += 42f

        // 8. Lyrics Body — Supports 1-Line, 2-Line, AND Atomic ` ||| ` 3-Line Stanzas
        val footerTop = cardRect.bottom - 148f
        val cleanLines = lines.map { it.trim() }.filter { it.isNotBlank() }.ifEmpty {
            listOf("“Music sounds louder in Neo-Brutalist ink.”")
        }

        val lineCount = cleanLines.size
        val primarySize = when {
            lineCount <= 2 -> 50f
            lineCount <= 4 -> 42f
            lineCount <= 6 -> 36f
            else -> 30f
        }
        val secondarySize = (primarySize * 0.62f).coerceIn(20f, 30f)
        val transSize = (primarySize * 0.60f).coerceIn(19f, 28f)

        val l1Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayTf
            textSize = primarySize
            color = inkOnSurface
        }
        val l2Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoTf
            textSize = secondarySize
            color = if (palette.isDark) risoLilac else 0xFF4C28B8.toInt()
        }
        val l3Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyTf
            textSize = transSize
            color = if (palette.isDark) cyberCyan else 0xFF1A4B7A.toInt()
        }

        val maxBodyBottom = footerTop - 24f
        for (rawLine in cleanLines) {
            if (cursorY >= maxBodyBottom - 36f) break
            val (line1, rest) = if (rawLine.contains("|||")) {
                val parts = rawLine.split("|||", limit = 2)
                parts[0].trim() to parts.getOrNull(1).orEmpty().trim()
            } else {
                rawLine to ""
            }
            val (line2, line3) = if (rest.isNotBlank()) LyricsTranslator.splitDualTranslation(rest) else ("" to "")

            // Vertical accent bar alongside each lyric block
            val blockStartY = cursorY
            cursorY = drawMultilineStaticText(
                canvas = canvas,
                text = line1,
                left = contentLeft + 22f,
                top = cursorY,
                width = contentW - 22,
                paint = l1Paint,
                maxLines = 3,
                lineSpacingMult = 1.12f
            )

            if (line2.isNotBlank() && cursorY < maxBodyBottom - 20f) {
                cursorY += 6f
                cursorY = drawMultilineStaticText(
                    canvas = canvas,
                    text = line2,
                    left = contentLeft + 22f,
                    top = cursorY,
                    width = contentW - 22,
                    paint = l2Paint,
                    maxLines = 2,
                    lineSpacingMult = 1.1f
                )
            }
            if (line3.isNotBlank() && cursorY < maxBodyBottom - 20f) {
                cursorY += 4f
                cursorY = drawMultilineStaticText(
                    canvas = canvas,
                    text = line3,
                    left = contentLeft + 22f,
                    top = cursorY,
                    width = contentW - 22,
                    paint = l3Paint,
                    maxLines = 2,
                    lineSpacingMult = 1.1f
                )
            }

            val barRect = RectF(contentLeft, blockStartY + 6f, contentLeft + 9f, max(blockStartY + 24f, cursorY - 4f))
            canvas.drawRoundRect(barRect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb })

            cursorY += 24f
        }

        // 9. Footer Strip with Generative Barcode + Edition Seal
        val footLineY = footerTop
        canvas.drawLine(
            contentLeft,
            footLineY,
            contentRight,
            footLineY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderArgb; strokeWidth = 4f }
        )

        if (config.showBarcodeFooter) {
            val barcodeRect = RectF(contentLeft, footLineY + 26f, contentLeft + 260f, cardRect.bottom - 34f)
            drawBrutalRect(
                canvas = canvas,
                rect = barcodeRect,
                radius = 10f,
                fillArgb = 0xFFFFFDF7.toInt(),
                borderArgb = hardBlack,
                strokeW = 3.5f,
                shadowOff = 5f,
                shadowArgb = hardBlack
            )
            com.example.orng.ui.RealBarcodeEncoder.drawCode128OnAndroidCanvas(
                canvas = canvas,
                payload = "${artist.take(9)}-${title.take(11)}",
                left = barcodeRect.left + 10f,
                top = barcodeRect.top + 8f,
                width = barcodeRect.width() - 20f,
                height = barcodeRect.height() - 16f,
                barColor = hardBlack,
                bgColor = 0xFFFFFDF7.toInt(),
                maxChars = 20
            )
        }

        // Right-aligned scalloped 12-point BOUNZE! press stamp
        val sealR = 46f
        val sealCx = contentRight - sealR - 6f
        val sealCy = footLineY + (cardRect.bottom - footLineY) * 0.52f
        drawScallopedSeal(canvas, sealCx, sealCy, sealR, acidLime, hardBlack)
        val sealTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoTf
            textSize = 18f
            color = hardBlack
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("HI-RES", sealCx, sealCy + 6f, sealTp)

        return bmp
    }

    /**
     * Writes the rendered [bitmap] as a lossless PNG to [destUri] on [Dispatchers.IO].
     */
    suspend fun exportPng(
        context: Context,
        destUri: Uri,
        bitmap: Bitmap
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                val ok = bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                if (!ok) error("PNG compression failed")
                out.flush()
            } ?: error("Cannot open destination URI for writing")
            "Exported Neo-Brutalist Lyric Card PNG!"
        }.also {
            runCatching {
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }

    private fun loadFontOrDefault(context: Context?, fontResId: Int, fallback: Typeface): Typeface {
        if (context == null) return fallback
        return runCatching { ResourcesCompat.getFont(context, fontResId) }.getOrNull() ?: fallback
    }

    private fun readableInkArgb(candidate: Color, bg: Color): Int {
        val bgLum = bg.luminance()
        val candLum = candidate.luminance()
        val ratio = (max(bgLum, candLum) + 0.05f) / (min(bgLum, candLum) + 0.05f)
        if (ratio >= 4.2f) return candidate.toArgb()
        return if (bgLum < 0.36f) 0xFFF8F9FC.toInt() else 0xFF111111.toInt()
    }

    private fun drawBrutalRect(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        fillArgb: Int,
        borderArgb: Int,
        strokeW: Float,
        shadowOff: Float,
        shadowArgb: Int
    ) {
        if (shadowOff > 0f) {
            val sr = RectF(rect.left + shadowOff, rect.top + shadowOff, rect.right + shadowOff, rect.bottom + shadowOff)
            canvas.drawRoundRect(sr, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shadowArgb })
        }
        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillArgb })
        if (strokeW > 0f) {
            canvas.drawRoundRect(
                rect,
                radius,
                radius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = borderArgb
                    style = Paint.Style.STROKE
                    strokeWidth = strokeW
                }
            )
        }
    }

    private fun drawCornerCropMarks(
        canvas: Canvas,
        w: Float,
        h: Float,
        markColor: Int,
        accentDot: Int
    ) {
        val m = 28f
        val arm = 26f
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = markColor
            strokeWidth = 4f
            strokeCap = Paint.Cap.SQUARE
        }
        canvas.drawLine(m, m, m + arm, m, p)
        canvas.drawLine(m, m, m, m + arm, p)
        canvas.drawLine(w - m, m, w - m - arm, m, p)
        canvas.drawLine(w - m, m, w - m, m + arm, p)
        canvas.drawLine(m, h - m, m + arm, h - m, p)
        canvas.drawLine(m, h - m, m, h - m - arm, p)
        canvas.drawLine(w - m, h - m, w - m - arm, h - m, p)
        canvas.drawLine(w - m, h - m, w - m, h - m - arm, p)
        canvas.drawCircle(w - m - 8f, m + 8f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentDot })
    }

    private fun drawScallopedSeal(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outerR: Float,
        fillArgb: Int,
        outlineArgb: Int
    ) {
        val innerR = outerR * 0.82f
        val path = Path()
        for (i in 0 until 24) {
            val rad = if (i % 2 == 0) outerR else innerR
            val ang = (i * PI / 12.0).toFloat()
            val px = cx + cos(ang) * rad
            val py = cy + sin(ang) * rad
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        val shadowPath = Path().apply { addPath(path, 5f, 5f) }
        canvas.drawPath(shadowPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = outlineArgb })
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillArgb })
        canvas.drawPath(
            path,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = outlineArgb
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
        )
    }

    private fun drawMultilineStaticText(
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        width: Int,
        paint: TextPaint,
        maxLines: Int,
        lineSpacingMult: Float
    ): Float {
        if (text.isBlank()) return top
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.coerceAtLeast(60))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, lineSpacingMult)
            .setIncludePad(false)
            .setMaxLines(maxLines)
            .build()
        canvas.save()
        canvas.translate(left, top)
        layout.draw(canvas)
        canvas.restore()
        return top + layout.height
    }


    fun shareBitmapToInstagramStory(
        context: android.content.Context,
        bitmap: android.graphics.Bitmap,
        topHex: String = "#FFF6E5",
        bottomHex: String = "#CCFF00"
    ) {
        val dir = java.io.File(context.cacheDir, "lyric_cards").apply { mkdirs() }
        val file = java.io.File(dir, "lyric_story_${System.currentTimeMillis()}.png")
        java.io.FileOutputStream(file).use { out ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val igIntent = android.content.Intent("com.instagram.share.ADD_TO_STORY").apply {
            setDataAndType(uri, "image/png")
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            putExtra("top_background_color", topHex)
            putExtra("bottom_background_color", bottomHex)
        }
        if (context.packageManager.resolveActivity(igIntent, 0) != null) {
            context.grantUriPermission(
                "com.instagram.android",
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            context.startActivity(igIntent)
        } else {
            val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(android.content.Intent.createChooser(shareIntent, "Share Lyric Card"))
        }
    }

}
