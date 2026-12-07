package com.example.orng.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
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
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class ReplayShareLayout(val id: String, val label: String, val tag: String) {
    VINYL_MAGAZINE("VINYL_MAGAZINE", "VINYL ZINE", "EDITORIAL"),
    BENTO_GRID("BENTO_GRID", "SWISS BENTO", "BOLD"),
    HOLO_CARD("HOLO_CARD", "HOLO FOIL", "COLLECTOR"),
    RECEIPT_STRIP("RECEIPT_STRIP", "STUDIO TICKET", "ARCHIVE"),
    AUDIO_DNA("AUDIO_DNA", "SONIC POSTER", "GALLERY")
}

private data class ExportFonts(
    val display: Typeface,
    val headline: Typeface,
    val mono: Typeface,
    val body: Typeface
)

private data class ExportArtwork(
    val topTrackArt: Bitmap? = null,
    val secondArt: Bitmap? = null
) {
    fun recycle() {
        runCatching { topTrackArt?.recycle() }
        runCatching { secondArt?.recycle() }
    }
}

object BounzeReplayStoryExporter {

    private const val INK = 0xFF111111.toInt()
    private const val CREAM = 0xFFFFFBF0.toInt()
    private const val ACID = 0xFFCCFF00.toInt()
    private const val PINK = 0xFFFF4D9E.toInt()
    private const val CYAN = 0xFF7CD4FF.toInt()
    private const val GOLD = 0xFFFFD84D.toInt()
    private const val LAV = 0xFFC7B8FF.toInt()
    private const val OBSIDIAN = 0xFF131520.toInt()

    private fun loadFonts(context: Context?): ExportFonts {
        if (context == null) {
            return ExportFonts(Typeface.DEFAULT_BOLD, Typeface.DEFAULT_BOLD, Typeface.MONOSPACE, Typeface.SANS_SERIF)
        }
        fun font(resId: Int, fallback: Typeface): Typeface =
            runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull() ?: fallback
        return ExportFonts(
            display = font(R.font.archivo_black, Typeface.DEFAULT_BOLD),
            headline = font(R.font.space_grotesk, Typeface.DEFAULT_BOLD),
            mono = font(R.font.jetbrains_mono, Typeface.MONOSPACE),
            body = font(R.font.plus_jakarta_sans, Typeface.SANS_SERIF)
        )
    }

    private fun decodeArtBitmap(context: Context, uriStr: String?): Bitmap? {
        if (uriStr.isNullOrBlank()) return null
        return runCatching {
            val uri = Uri.parse(uriStr)
            val stream = when (uri.scheme?.lowercase(Locale.US)) {
                "content", "file" -> context.contentResolver.openInputStream(uri)
                else -> if (File(uriStr).exists()) File(uriStr).inputStream() else null
            } ?: return null
            stream.use {
                val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
                val raw = BitmapFactory.decodeStream(it, null, opts) ?: return null
                cropSquare(raw, 520).also { if (it !== raw) raw.recycle() }
            }
        }.getOrNull()
    }

    private fun cropSquare(src: Bitmap, size: Int): Bitmap {
        val side = min(src.width, src.height).coerceAtLeast(1)
        val x = (src.width - side) / 2
        val y = (src.height - side) / 2
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(src, Rect(x, y, x + side, y + side), Rect(0, 0, size, size), Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }

    private fun loadArtwork(context: Context?, data: BounzeReplayData): ExportArtwork {
        if (context == null) return ExportArtwork()
        val first = decodeArtBitmap(context, data.topTracks.firstOrNull()?.first?.artUri)
        val second = decodeArtBitmap(context, data.topTracks.getOrNull(1)?.first?.artUri)
        return ExportArtwork(first, second)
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
        val art = loadArtwork(context, data)
        try {
            val bmp = Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawPosterFrame(canvas, data, layout, 0.5f, width.toFloat(), height.toFloat(), fonts, art)
            return bmp
        } finally {
            art.recycle()
        }
    }

    private fun drawPosterFrame(
        canvas: Canvas,
        data: BounzeReplayData,
        layout: ReplayShareLayout,
        phase: Float,
        w: Float,
        h: Float,
        fonts: ExportFonts,
        art: ExportArtwork
    ) {
        when (layout) {
            ReplayShareLayout.VINYL_MAGAZINE -> drawVinylEditorialPoster(canvas, data, phase, w, h, fonts, art)
            ReplayShareLayout.BENTO_GRID -> drawSwissBentoPoster(canvas, data, phase, w, h, fonts, art)
            ReplayShareLayout.HOLO_CARD -> drawHoloCollectorPoster(canvas, data, phase, w, h, fonts, art)
            ReplayShareLayout.RECEIPT_STRIP -> drawStudioTicketPoster(canvas, data, phase, w, h, fonts, art)
            ReplayShareLayout.AUDIO_DNA -> drawSonicGalleryPoster(canvas, data, phase, w, h, fonts, art)
        }
    }

    private fun drawHalftone(canvas: Canvas, w: Float, h: Float, color: Int, spacing: Float = 38f, r: Float = 3.2f) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        var y = spacing * 0.5f
        var row = 0
        while (y < h) {
            var x = if (row % 2 == 0) spacing * 0.5f else spacing
            while (x < w) {
                canvas.drawCircle(x, y, r, p)
                x += spacing
            }
            y += spacing
            row++
        }
    }

    private fun drawBrutalCard(
        canvas: Canvas,
        rect: RectF,
        fillColor: Int,
        radius: Float = 34f,
        shadowShift: Float = 14f,
        strokeWidth: Float = 7f,
        shadowColor: Int = INK,
        strokeColor: Int = INK
    ) {
        val shPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shadowColor }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor }
        val stPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColor
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
        }
        val shRect = RectF(rect.left + shadowShift, rect.top + shadowShift, rect.right + shadowShift, rect.bottom + shadowShift)
        canvas.drawRoundRect(shRect, radius, radius, shPaint)
        canvas.drawRoundRect(rect, radius, radius, fillPaint)
        canvas.drawRoundRect(rect, radius, radius, stPaint)
    }

    private fun drawPill(
        canvas: Canvas,
        x: Float,
        y: Float,
        text: String,
        bg: Int,
        fg: Int,
        fonts: ExportFonts,
        textSize: Float = 26f
    ): Float {
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fg
            typeface = fonts.mono
            this.textSize = textSize
            isFakeBoldText = true
        }
        val tw = tp.measureText(text)
        val padX = 24f
        val h = textSize + 26f
        val rect = RectF(x, y, x + tw + padX * 2f, y + h)
        val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg }
        val stP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 5f }
        canvas.drawRoundRect(rect, 14f, 14f, fillP)
        canvas.drawRoundRect(rect, 14f, 14f, stP)
        canvas.drawText(text, x + padX, y + h - 16f, tp)
        return rect.right
    }

    private fun drawCornerBounzy(canvas: Canvas, cx: Float, cy: Float, radius: Float, bodyColor: Int) {
        val stroke = radius * 0.085f
        val inkP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK }
        val stP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK; style = Paint.Style.STROKE; strokeWidth = stroke; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }
        val arcRect = RectF(cx - radius * 0.85f, cy - radius * 0.92f, cx + radius * 0.85f, cy + radius * 0.35f)
        canvas.drawArc(arcRect, 185f, 170f, false, Paint(stP).apply { strokeWidth = stroke * 1.8f })
        val lCup = RectF(cx - radius * 1.02f, cy - radius * 0.20f, cx - radius * 0.68f, cy + radius * 0.38f)
        val rCup = RectF(cx + radius * 0.68f, cy - radius * 0.20f, cx + radius * 1.02f, cy + radius * 0.38f)
        canvas.drawRoundRect(lCup, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PINK })
        canvas.drawRoundRect(lCup, 14f, 14f, stP)
        canvas.drawRoundRect(rCup, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CYAN })
        canvas.drawRoundRect(rCup, 14f, 14f, stP)

        val body = RectF(cx - radius * 0.78f, cy - radius * 0.52f, cx + radius * 0.78f, cy + radius * 0.72f)
        canvas.drawRoundRect(RectF(body.left + 8f, body.top + 8f, body.right + 8f, body.bottom + 8f), radius * 0.36f, radius * 0.36f, inkP)
        canvas.drawRoundRect(body, radius * 0.36f, radius * 0.36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bodyColor })
        canvas.drawRoundRect(body, radius * 0.36f, radius * 0.36f, stP)

        canvas.drawCircle(cx - radius * 0.28f, cy + radius * 0.02f, radius * 0.12f, inkP)
        canvas.drawCircle(cx - radius * 0.32f, cy - radius * 0.03f, radius * 0.045f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        val wink = Path().apply {
            moveTo(cx + radius * 0.14f, cy + radius * 0.06f)
            quadTo(cx + radius * 0.29f, cy - radius * 0.12f, cx + radius * 0.44f, cy + radius * 0.06f)
        }
        canvas.drawPath(wink, Paint(stP).apply { strokeWidth = stroke * 1.1f })

        val smile = Path().apply {
            moveTo(cx - radius * 0.22f, cy + radius * 0.26f)
            lineTo(cx + radius * 0.22f, cy + radius * 0.26f)
            quadTo(cx, cy + radius * 0.58f, cx - radius * 0.22f, cy + radius * 0.26f)
            close()
        }
        canvas.drawPath(smile, inkP)
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "...") > maxWidth) {
            end--
        }
        return text.substring(0, end).trimEnd() + "..."
    }

    private fun drawCoverOrVinyl(canvas: Canvas, rect: RectF, bmp: Bitmap?, accent: Int) {
        drawBrutalCard(canvas, rect, accent, radius = 26f, shadowShift = 12f, strokeWidth = 7f)
        if (bmp != null && !bmp.isRecycled) {
            val save = canvas.save()
            val clip = Path().apply { addRoundRect(RectF(rect.left + 4f, rect.top + 4f, rect.right - 4f, rect.bottom - 4f), 22f, 22f, Path.Direction.CW) }
            canvas.clipPath(clip)
            canvas.drawBitmap(bmp, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restoreToCount(save)
            canvas.drawRoundRect(rect, 26f, 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 7f })
        } else {
            val cx = rect.centerX()
            val cy = rect.centerY()
            val r = rect.width() * 0.36f
            canvas.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK })
            canvas.drawCircle(cx, cy, r * 0.40f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PINK })
            canvas.drawCircle(cx, cy, r * 0.12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM })
        }
    }

    private fun drawVinylEditorialPoster(
        canvas: Canvas,
        data: BounzeReplayData,
        phase: Float,
        w: Float,
        h: Float,
        fonts: ExportFonts,
        art: ExportArtwork
    ) {
        canvas.drawColor(CREAM)
        drawHalftone(canvas, w, h, Color.argb(24, 17, 17, 17), 38f, 3.2f)

        // Top editorial masthead band
        canvas.drawRect(0f, 0f, w, 134f, Paint().apply { color = INK })
        val mastP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ACID; typeface = fonts.display; textSize = 54f }
        canvas.drawText("BOUNZE! REPLAY", 60f, 88f, mastP)
        val yrP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM; typeface = fonts.mono; textSize = 34f; textAlign = Paint.Align.RIGHT }
        canvas.drawText(data.yearLabel, w - 60f, 84f, yrP)

        // Hero vinyl + album art composite
        val artRect = RectF(74f, 198f, 610f, 734f)
        val vinylCx = 740f
        val vinylCy = 466f
        val vinylR = 250f
        canvas.drawCircle(vinylCx + 12f, vinylCy + 12f, vinylR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK })
        canvas.drawCircle(vinylCx, vinylCy, vinylR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = OBSIDIAN })
        canvas.drawCircle(vinylCx, vinylCy, vinylR * 0.78f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(45, 255, 255, 255); style = Paint.Style.STROKE; strokeWidth = 3f })
        canvas.drawCircle(vinylCx, vinylCy, vinylR * 0.42f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PINK })
        canvas.drawCircle(vinylCx, vinylCy, vinylR * 0.13f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM })
        drawCoverOrVinyl(canvas, artRect, art.topTrackArt, ACID)

        // Top Anthem headline card
        val topTrack = data.topTracks.firstOrNull()?.first
        val anthemCard = RectF(60f, 790f, w - 60f, 1085f)
        drawBrutalCard(canvas, anthemCard, ACID, radius = 32f, shadowShift = 14f)
        drawPill(canvas, anthemCard.left + 32f, anthemCard.top + 28f, "#1 MOST PLAYED", INK, ACID, fonts, 24f)

        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.display; textSize = 54f }
        val artP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.headline; textSize = 36f }
        val trackTitle = topTrack?.title?.uppercase(Locale.US) ?: "YOUR TOP ANTHEM"
        val trackArtist = topTrack?.artist ?: (data.topArtists.firstOrNull()?.first ?: "BOUNZE")
        canvas.drawText(ellipsize(trackTitle, titleP, anthemCard.width() - 68f), anthemCard.left + 34f, anthemCard.top + 168f, titleP)
        canvas.drawText(ellipsize(trackArtist, artP, anthemCard.width() - 68f), anthemCard.left + 34f, anthemCard.top + 228f, artP)

        // Top 5 Rotation List Card
        val listCard = RectF(60f, 1130f, w - 60f, 1595f)
        drawBrutalCard(canvas, listCard, CREAM, radius = 32f, shadowShift = 14f)
        val secP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.mono; textSize = 26f; isFakeBoldText = true }
        canvas.drawText("HEAVY ROTATION TOP 5", listCard.left + 34f, listCard.top + 56f, secP)
        canvas.drawLine(listCard.left + 34f, listCard.top + 76f, listCard.right - 34f, listCard.top + 76f, Paint().apply { color = INK; strokeWidth = 5f })

        val rowTitleP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.headline; textSize = 34f; isFakeBoldText = true }
        val rowCountP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.mono; textSize = 28f; isFakeBoldText = true; textAlign = Paint.Align.RIGHT }
        val top5 = data.topTracks.take(5)
        top5.forEachIndexed { idx, (trk, cnt) ->
            val yRow = listCard.top + 134f + idx * 72f
            val badgeBg = listOf(ACID, PINK, CYAN, GOLD, LAV)[idx % 5]
            val bRect = RectF(listCard.left + 34f, yRow - 36f, listCard.left + 94f, yRow + 12f)
            canvas.drawRoundRect(bRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeBg })
            canvas.drawRoundRect(bRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 4f })
            canvas.drawText("${idx + 1}", bRect.centerX() - 10f, yRow - 2f, Paint(secP).apply { textSize = 28f })
            canvas.drawText(ellipsize(trk.title, rowTitleP, listCard.width() - 250f), listCard.left + 114f, yRow, rowTitleP)
            canvas.drawText("${cnt}x", listCard.right - 36f, yRow, rowCountP)
        }

        // Bottom 3 stat tiles
        val statY = 1640f
        val statH = 190f
        val gap = 22f
        val colW = (w - 120f - gap * 2f) / 3f
        val stats = listOf(
            Triple("${data.totalMinutes}", "MINUTES", PINK),
            Triple("${data.totalPlays}", "PLAYS", CYAN),
            Triple("${data.uniqueArtists}", "ARTISTS", GOLD)
        )
        stats.forEachIndexed { i, (num, lbl, col) ->
            val x0 = 60f + i * (colW + gap)
            val r = RectF(x0, statY, x0 + colW, statY + statH)
            drawBrutalCard(canvas, r, col, radius = 24f, shadowShift = 10f)
            val nP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.display; textSize = 58f }
            val lP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.mono; textSize = 24f; isFakeBoldText = true }
            canvas.drawText(num, r.left + 26f, r.top + 96f, nP)
            canvas.drawText(lbl, r.left + 26f, r.top + 148f, lP)
        }
        drawCornerBounzy(canvas, w - 134f, 1018f, 74f, CREAM)
    }

    private fun drawSwissBentoPoster(
        canvas: Canvas,
        data: BounzeReplayData,
        phase: Float,
        w: Float,
        h: Float,
        fonts: ExportFonts,
        art: ExportArtwork
    ) {
        canvas.drawColor(ACID)
        drawHalftone(canvas, w, h, Color.argb(26, 17, 17, 17), 34f, 3.0f)

        val headerCard = RectF(56f, 72f, w - 56f, 250f)
        drawBrutalCard(canvas, headerCard, INK, radius = 28f, shadowShift = 12f, shadowColor = PINK)
        canvas.drawText("BOUNZE! ${data.yearLabel}", headerCard.left + 38f, headerCard.top + 96f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ACID; typeface = fonts.display; textSize = 64f })
        canvas.drawText(data.personaTitle.uppercase(Locale.US), headerCard.left + 38f, headerCard.top + 148f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM; typeface = fonts.mono; textSize = 30f; isFakeBoldText = true })

        // Bento Row 1: Giant Minutes + Album Art
        val leftHero = RectF(56f, 294f, 558f, 796f)
        drawBrutalCard(canvas, leftHero, CREAM, radius = 32f, shadowShift = 14f)
        drawPill(canvas, leftHero.left + 28f, leftHero.top + 28f, "LISTENING TIME", PINK, INK, fonts, 22f)
        canvas.drawText("${data.totalMinutes}", leftHero.left + 30f, leftHero.top + 265f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.display; textSize = 132f })
        canvas.drawText("MINUTES SPUN", leftHero.left + 32f, leftHero.top + 332f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.headline; textSize = 36f; isFakeBoldText = true })
        canvas.drawText("PEAK HOUR · ${data.peakHourLabel}", leftHero.left + 32f, leftHero.top + 432f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.mono; textSize = 25f; isFakeBoldText = true })

        val rightArt = RectF(586f, 294f, w - 56f, 796f)
        drawCoverOrVinyl(canvas, rightArt, art.topTrackArt, CYAN)

        // Bento Row 2: Top Artist + BPM/Audio Spec
        val artistCard = RectF(56f, 838f, w - 56f, 1110f)
        drawBrutalCard(canvas, artistCard, PINK, radius = 32f, shadowShift = 14f)
        drawPill(canvas, artistCard.left + 32f, artistCard.top + 28f, "HEADLINER ARTIST", INK, GOLD, fonts, 24f)
        val artistName = data.topArtists.firstOrNull()?.first?.uppercase(Locale.US) ?: "TOP ARTIST"
        val aP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.display; textSize = 62f }
        canvas.drawText(ellipsize(artistName, aP, artistCard.width() - 210f), artistCard.left + 34f, artistCard.top + 180f, aP)
        canvas.drawText("${data.topArtists.firstOrNull()?.second ?: data.totalPlays} PLAYS LOGGED", artistCard.left + 34f, artistCard.top + 236f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.mono; textSize = 28f; isFakeBoldText = true })
        drawCornerBounzy(canvas, artistCard.right - 108f, artistCard.centerY() + 10f, 72f, GOLD)

        // Bento Row 3: Top Songs Grid
        val songsCard = RectF(56f, 1152f, w - 56f, 1650f)
        drawBrutalCard(canvas, songsCard, CREAM, radius = 32f, shadowShift = 14f)
        canvas.drawText("TOP SONGS", songsCard.left + 34f, songsCard.top + 62f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.display; textSize = 40f })
        val itemP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.headline; textSize = 34f; isFakeBoldText = true }
        val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(185, 17, 17, 17); typeface = fonts.body; textSize = 26f }
        data.topTracks.take(4).forEachIndexed { idx, (trk, cnt) ->
            val y0 = songsCard.top + 126f + idx * 92f
            canvas.drawText("0${idx + 1}", songsCard.left + 34f, y0, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PINK; typeface = fonts.display; textSize = 38f })
            canvas.drawText(ellipsize(trk.title, itemP, songsCard.width() - 220f), songsCard.left + 116f, y0 - 4f, itemP)
            canvas.drawText(ellipsize(trk.artist, subP, songsCard.width() - 220f), songsCard.left + 116f, y0 + 30f, subP)
            canvas.drawText("${cnt}x", songsCard.right - 36f, y0, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.mono; textSize = 30f; isFakeBoldText = true; textAlign = Paint.Align.RIGHT })
        }

        // Bottom Accent Banner
        val footCard = RectF(56f, 1692f, w - 56f, 1838f)
        drawBrutalCard(canvas, footCard, CYAN, radius = 24f, shadowShift = 10f)
        canvas.drawText("${data.avgBpm.coerceAtLeast(96)} AVG BPM  ·  ${data.losslessPercent}% HI-RES  ·  ${data.uniqueTracks} TRACKS", footCard.left + 32f, footCard.centerY() + 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.mono; textSize = 28f; isFakeBoldText = true })
    }

    private fun drawHoloCollectorPoster(
        canvas: Canvas,
        data: BounzeReplayData,
        phase: Float,
        w: Float,
        h: Float,
        fonts: ExportFonts,
        art: ExportArtwork
    ) {
        val grad = Paint().apply {
            shader = LinearGradient(0f, 0f, w, h, intArrayOf(ACID, CYAN, PINK, GOLD), floatArrayOf(0f, 0.35f, 0.70f, 1f), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w, h, grad)
        drawHalftone(canvas, w, h, Color.argb(28, 17, 17, 17), 32f, 3.0f)

        val outerCard = RectF(64f, 84f, w - 64f, h - 84f)
        drawBrutalCard(canvas, outerCard, OBSIDIAN, radius = 42f, shadowShift = 18f, strokeWidth = 9f, strokeColor = INK)

        drawPill(canvas, outerCard.left + 40f, outerCard.top + 42f, "FOIL COLLECTOR · ${data.yearLabel}", ACID, INK, fonts, 24f)
        canvas.drawText("BOUNZE!", outerCard.right - 44f, outerCard.top + 84f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM; typeface = fonts.display; textSize = 42f; textAlign = Paint.Align.RIGHT })

        val artFrame = RectF(outerCard.left + 64f, outerCard.top + 148f, outerCard.right - 64f, outerCard.top + 920f)
        drawCoverOrVinyl(canvas, artFrame, art.topTrackArt, PINK)

        val topTrack = data.topTracks.firstOrNull()?.first
        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM; typeface = fonts.display; textSize = 54f }
        canvas.drawText(ellipsize(topTrack?.title?.uppercase(Locale.US) ?: "MAIN ANTHEM", titleP, outerCard.width() - 88f), outerCard.left + 44f, artFrame.bottom + 84f, titleP)
        canvas.drawText(ellipsize(topTrack?.artist ?: "TOP ARTIST", Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CYAN; typeface = fonts.headline; textSize = 36f }, outerCard.width() - 88f), outerCard.left + 44f, artFrame.bottom + 142f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CYAN; typeface = fonts.headline; textSize = 36f })

        val statStrip = RectF(outerCard.left + 40f, artFrame.bottom + 190f, outerCard.right - 40f, artFrame.bottom + 410f)
        drawBrutalCard(canvas, statStrip, ACID, radius = 26f, shadowShift = 10f, shadowColor = PINK)
        val colW = statStrip.width() / 3f
        listOf("${data.totalMinutes}" to "MINS", "${data.totalPlays}" to "PLAYS", "${data.avgBpm.coerceAtLeast(96)}" to "BPM").forEachIndexed { idx, (v, k) ->
            val cx = statStrip.left + colW * idx + 30f
            canvas.drawText(v, cx, statStrip.top + 114f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.display; textSize = 62f })
            canvas.drawText(k, cx, statStrip.top + 168f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.mono; textSize = 26f; isFakeBoldText = true })
        }

        val personaBox = RectF(outerCard.left + 40f, statStrip.bottom + 36f, outerCard.right - 40f, outerCard.bottom - 44f)
        drawBrutalCard(canvas, personaBox, CREAM, radius = 26f, shadowShift = 10f, shadowColor = CYAN)
        canvas.drawText("ARCHETYPE", personaBox.left + 32f, personaBox.top + 54f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PINK; typeface = fonts.mono; textSize = 24f; isFakeBoldText = true })
        canvas.drawText(ellipsize(data.personaTitle.uppercase(Locale.US), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.display; textSize = 42f }, personaBox.width() - 210f), personaBox.left + 32f, personaBox.top + 122f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.display; textSize = 42f })
        canvas.drawText(ellipsize(data.personaTagline, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.body; textSize = 26f }, personaBox.width() - 210f), personaBox.left + 32f, personaBox.top + 174f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.body; textSize = 26f })
        drawCornerBounzy(canvas, personaBox.right - 102f, personaBox.centerY() + 8f, 68f, ACID)
    }

    private fun drawStudioTicketPoster(
        canvas: Canvas,
        data: BounzeReplayData,
        phase: Float,
        w: Float,
        h: Float,
        fonts: ExportFonts,
        art: ExportArtwork
    ) {
        canvas.drawColor(PINK)
        drawHalftone(canvas, w, h, Color.argb(30, 17, 17, 17), 34f, 3.2f)

        val ticket = RectF(72f, 84f, w - 72f, h - 84f)
        drawBrutalCard(canvas, ticket, CREAM, radius = 36f, shadowShift = 18f, strokeWidth = 8f)

        // Ticket header band
        canvas.drawRoundRect(RectF(ticket.left + 26f, ticket.top + 26f, ticket.right - 26f, ticket.top + 204f), 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK })
        canvas.drawText("STUDIO ADMIT ONE", ticket.left + 58f, ticket.top + 104f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ACID; typeface = fonts.display; textSize = 52f })
        canvas.drawText("BOUNZE! REPLAY ${data.yearLabel} · ${data.periodLabel}", ticket.left + 58f, ticket.top + 162f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM; typeface = fonts.mono; textSize = 28f; isFakeBoldText = true })

        // Featured Album + Quick Stats
        val artBox = RectF(ticket.left + 40f, ticket.top + 246f, ticket.left + 330f, ticket.top + 536f)
        drawCoverOrVinyl(canvas, artBox, art.topTrackArt, GOLD)
        val sx = artBox.right + 34f
        canvas.drawText("${data.totalMinutes} MIN", sx, artBox.top + 88f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.display; textSize = 64f })
        canvas.drawText("${data.totalPlays} TOTAL PLAYS", sx, artBox.top + 150f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.mono; textSize = 30f; isFakeBoldText = true })
        canvas.drawText("${data.uniqueArtists} ARTISTS", sx, artBox.top + 206f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.mono; textSize = 30f; isFakeBoldText = true })
        canvas.drawText("PEAK: ${data.peakHourLabel}", sx, artBox.top + 262f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PINK; typeface = fonts.mono; textSize = 28f; isFakeBoldText = true })

        // Perforated divider
        val perfY = artBox.bottom + 54f
        val dashP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; strokeWidth = 5f }
        var dx = ticket.left + 40f
        while (dx < ticket.right - 56f) {
            canvas.drawLine(dx, perfY, dx + 22f, perfY, dashP)
            dx += 36f
        }

        // Full setlist table
        canvas.drawText("SETLIST / TOP TRACKS", ticket.left + 44f, perfY + 66f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.mono; textSize = 28f; isFakeBoldText = true })
        val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.headline; textSize = 36f; isFakeBoldText = true }
        val metaP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(180, 17, 17, 17); typeface = fonts.body; textSize = 27f }
        val cntP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.mono; textSize = 32f; isFakeBoldText = true; textAlign = Paint.Align.RIGHT }

        data.topTracks.take(5).forEachIndexed { idx, (trk, cnt) ->
            val y = perfY + 136f + idx * 116f
            canvas.drawText("0${idx + 1}", ticket.left + 44f, y, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PINK; typeface = fonts.display; textSize = 40f })
            canvas.drawText(ellipsize(trk.title, lineP, ticket.width() - 250f), ticket.left + 128f, y - 4f, lineP)
            canvas.drawText(ellipsize(trk.artist, metaP, ticket.width() - 250f), ticket.left + 128f, y + 34f, metaP)
            canvas.drawText("${cnt}x", ticket.right - 44f, y, cntP)
        }

        // Crisp barcode footer + Bounzy
        val barTop = ticket.bottom - 220f
        val barBot = ticket.bottom - 94f
        val bars = RealBarcodeEncoder.encodeCode128B("BOUNZE-${data.yearLabel}-${data.totalPlays}")
        val barAreaW = ticket.width() - 260f
        val modW = (barAreaW / bars.size.coerceAtLeast(1)).coerceAtLeast(2f)
        val barPaint = Paint().apply { color = INK }
        bars.forEachIndexed { idx, on ->
            if (on) {
                val bx = ticket.left + 44f + idx * modW
                if (bx + modW <= ticket.left + 44f + barAreaW) {
                    canvas.drawRect(bx, barTop, bx + modW, barBot, barPaint)
                }
            }
        }
        canvas.drawText("VERIFIED BY BOUNZE! STUDIO", ticket.left + 44f, ticket.bottom - 44f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.mono; textSize = 24f; isFakeBoldText = true })
        drawCornerBounzy(canvas, ticket.right - 114f, ticket.bottom - 148f, 70f, ACID)
    }

    private fun drawSonicGalleryPoster(
        canvas: Canvas,
        data: BounzeReplayData,
        phase: Float,
        w: Float,
        h: Float,
        fonts: ExportFonts,
        art: ExportArtwork
    ) {
        canvas.drawColor(OBSIDIAN)
        drawHalftone(canvas, w, h, Color.argb(30, 204, 255, 0), 38f, 3.0f)

        val headP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ACID; typeface = fonts.display; textSize = 72f }
        canvas.drawText("SONIC DNA", 66f, 152f, headP)
        canvas.drawText("BOUNZE! ${data.yearLabel}", 66f, 208f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM; typeface = fonts.mono; textSize = 30f; isFakeBoldText = true })

        // Dynamic 24-hour energy bar chart
        val chartCard = RectF(60f, 254f, w - 60f, 770f)
        drawBrutalCard(canvas, chartCard, Color(0xFF1C2032.toInt()), radius = 34f, shadowShift = 14f, shadowColor = ACID, strokeColor = ACID)
        canvas.drawText("LISTENING RHYTHM · PEAK ${data.peakHourLabel}", chartCard.left + 34f, chartCard.top + 58f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CYAN; typeface = fonts.mono; textSize = 26f; isFakeBoldText = true })
        val dist = data.hourlyDistribution.ifEmpty { List(24) { (it * 7 + 5) % 14 + 3 } }
        val maxVal = (dist.maxOrNull() ?: 1).coerceAtLeast(1)
        val barAreaL = chartCard.left + 34f
        val barAreaW = chartCard.width() - 68f
        val barStep = barAreaW / 24f
        val barColors = intArrayOf(ACID, CYAN, PINK, GOLD)
        for (i in 0 until 24) {
            val v = dist.getOrElse(i) { 0 }.toFloat() / maxVal.toFloat()
            val bh = max(26f, v * 350f)
            val bx = barAreaL + i * barStep + 4f
            val r = RectF(bx, chartCard.bottom - 52f - bh, bx + barStep - 8f, chartCard.bottom - 52f)
            canvas.drawRoundRect(r, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = barColors[i % barColors.size] })
        }

        // Persona Hero Card
        val pCard = RectF(60f, 818f, w - 60f, 1180f)
        drawBrutalCard(canvas, pCard, GOLD, radius = 34f, shadowShift = 14f, shadowColor = PINK)
        drawPill(canvas, pCard.left + 34f, pCard.top + 30f, "YOUR AUDIO IDENTITY", INK, GOLD, fonts, 24f)
        val perP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.display; textSize = 54f }
        canvas.drawText(ellipsize(data.personaTitle.uppercase(Locale.US), perP, pCard.width() - 220f), pCard.left + 34f, pCard.top + 174f, perP)
        canvas.drawText(ellipsize(data.personaTagline, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.headline; textSize = 32f }, pCard.width() - 220f), pCard.left + 34f, pCard.top + 236f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.headline; textSize = 32f })
        canvas.drawText("AVG ${data.avgBpm.coerceAtLeast(96)} BPM  ·  ${data.losslessPercent}% HI-RES", pCard.left + 34f, pCard.top + 314f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.mono; textSize = 26f; isFakeBoldText = true })
        drawCornerBounzy(canvas, pCard.right - 110f, pCard.centerY() + 14f, 74f, ACID)

        // Top Track + Art Footer
        val botCard = RectF(60f, 1228f, w - 60f, 1790f)
        drawBrutalCard(canvas, botCard, CREAM, radius = 34f, shadowShift = 14f, shadowColor = CYAN)
        val covR = RectF(botCard.left + 36f, botCard.top + 36f, botCard.left + 346f, botCard.top + 346f)
        drawCoverOrVinyl(canvas, covR, art.topTrackArt, PINK)
        val topT = data.topTracks.firstOrNull()?.first
        val tx = covR.right + 34f
        val maxW = botCard.right - tx - 32f
        drawPill(canvas, tx, covR.top + 6f, "#1 ANTHEM", PINK, INK, fonts, 22f)
        canvas.drawText(ellipsize(topT?.title ?: "Top Track", Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.display; textSize = 44f }, maxW), tx, covR.top + 148f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.display; textSize = 44f })
        canvas.drawText(ellipsize(topT?.artist ?: "Top Artist", Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.headline; textSize = 34f }, maxW), tx, covR.top + 208f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.headline; textSize = 34f })
        canvas.drawText("${data.totalMinutes} MINS  ·  ${data.totalPlays} PLAYS", tx, covR.top + 286f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.mono; textSize = 26f; isFakeBoldText = true })
        canvas.drawText("BOUNZE! AUDIO STUDIO", botCard.left + 38f, botCard.bottom - 52f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; typeface = fonts.mono; textSize = 28f; isFakeBoldText = true })
    }

    private fun encodeAnimatedStoryMp4(
        context: Context,
        data: BounzeReplayData,
        outFile: File,
        width: Int = 1080,
        height: Int = 1920,
        fps: Int = 30,
        durationSec: Int = 12
    ): Boolean {
        val fonts = loadFonts(context)
        val art = loadArtwork(context, data)
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var surface: android.view.Surface? = null
        var muxerStarted = false
        try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, if (width >= 1080) 5_500_000 else 3_200_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            surface = codec.createInputSurface()
            codec.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()
            var trackIndex = -1
            val layouts = listOf(
                ReplayShareLayout.VINYL_MAGAZINE,
                ReplayShareLayout.BENTO_GRID,
                ReplayShareLayout.HOLO_CARD,
                ReplayShareLayout.AUDIO_DNA
            )
            val totalFrames = fps * durationSec

            fun drain(endOfStream: Boolean) {
                if (endOfStream) codec.signalEndOfInputStream()
                while (true) {
                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                    if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        if (!endOfStream) break
                    } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        trackIndex = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    } else if (outIdx >= 0) {
                        val encoded = codec.getOutputBuffer(outIdx)
                        if (encoded != null && bufferInfo.size > 0 && muxerStarted) {
                            encoded.position(bufferInfo.offset)
                            encoded.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, encoded, bufferInfo)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    }
                }
            }

            for (frame in 0 until totalFrames) {
                drain(false)
                val canvas = surface.lockHardwareCanvas()
                try {
                    val secIdx = (frame * layouts.size / totalFrames).coerceIn(0, layouts.lastIndex)
                    val localPhase = ((frame % (totalFrames / layouts.size)).toFloat() / (totalFrames / layouts.size).toFloat())
                    drawPosterFrame(canvas, data, layouts[secIdx], localPhase, width.toFloat(), height.toFloat(), fonts, art)
                } finally {
                    surface.unlockCanvasAndPost(canvas)
                }
            }
            drain(true)
            return outFile.exists() && outFile.length() > 8192L
        } catch (_: Throwable) {
            return false
        } finally {
            art.recycle()
            runCatching { surface?.release() }
            runCatching { codec?.stop(); codec?.release() }
            runCatching { if (muxerStarted) muxer?.stop(); muxer?.release() }
        }
    }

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
            FileOutputStream(outFile).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 100, fos) }
            bmp.recycle()
            val saved = savePngToGallery(context, outFile)
            if (saved) "Saved 1080x1920 Replay Poster to Gallery!" else "Saved Replay Poster!"
        }
    }

    suspend fun saveAnimatedClipToGalleryOnly(
        context: Context,
        data: BounzeReplayData
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val mp4File = File(dir, "bounze_replay_${data.periodLabel.lowercase(Locale.US)}_${System.currentTimeMillis()}.mp4")
            val encoded = runCatching {
                encodeAnimatedStoryMp4(context, data, mp4File, width = 1080, height = 1920, fps = 30, durationSec = 12)
            }.getOrDefault(false) || runCatching {
                mp4File.delete()
                encodeAnimatedStoryMp4(context, data, mp4File, width = 720, height = 1280, fps = 30, durationSec = 12)
            }.getOrDefault(false)

            if (encoded && mp4File.exists() && mp4File.length() > 8192L) {
                val saved = saveMp4ToGallery(context, mp4File)
                if (saved) "Saved 1080p Replay MP4 to Gallery!" else "Saved Replay MP4!"
            } else {
                runCatching { mp4File.delete() }
                saveImageToGalleryOnly(context, data, ReplayShareLayout.HOLO_CARD, cardIndex = 0).getOrThrow()
            }
        }
    }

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
            FileOutputStream(outFile).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 100, fos) }
            bmp.recycle()
            runCatching { savePngToGallery(context, outFile) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            withContext(Dispatchers.Main) {
                launchStoryIntent(context, uri, "image/png", preferInstagram)
            }
        }
    }

    suspend fun shareAnimatedClipToInstagramStory(
        context: Context,
        data: BounzeReplayData,
        preferInstagram: Boolean = true
    ): Result<String> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val mp4File = File(dir, "bounze_replay_${data.periodLabel.lowercase(Locale.US)}_${System.currentTimeMillis()}.mp4")
        val encoded = runCatching {
            encodeAnimatedStoryMp4(context, data, mp4File, width = 1080, height = 1920, fps = 30, durationSec = 12)
        }.getOrDefault(false) || runCatching {
            mp4File.delete()
            encodeAnimatedStoryMp4(context, data, mp4File, width = 720, height = 1280, fps = 30, durationSec = 12)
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
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/BOUNZE")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            context.contentResolver.openOutputStream(uri)?.use { out -> pngFile.inputStream().use { it.copyTo(out) } }
            true
        } else {
            val dstDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "BOUNZE").apply { mkdirs() }
            pngFile.copyTo(File(dstDir, pngFile.name), overwrite = true)
            true
        }
    }.getOrDefault(false)

    private fun saveMp4ToGallery(context: Context, mp4File: File): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, mp4File.name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/BOUNZE")
            }
            val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            context.contentResolver.openOutputStream(uri)?.use { out -> mp4File.inputStream().use { it.copyTo(out) } }
            true
        } else {
            val dstDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "BOUNZE").apply { mkdirs() }
            mp4File.copyTo(File(dstDir, mp4File.name), overwrite = true)
            true
        }
    }.getOrDefault(false)

    private fun launchStoryIntent(context: Context, uri: Uri, mimeType: String, preferInstagram: Boolean): String {
        if (preferInstagram) {
            val ig = Intent("com.instagram.share.ADD_TO_STORY").apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra("top_background_color", "#CCFF00")
                putExtra("bottom_background_color", "#111111")
            }
            if (context.packageManager.resolveActivity(ig, 0) != null) {
                context.grantUriPermission("com.instagram.android", uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(ig)
                return "Opening Instagram Stories..."
            }
        }
        val share = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(share, "Share BOUNZE! Replay").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "Sharing Replay..."
    }
}
