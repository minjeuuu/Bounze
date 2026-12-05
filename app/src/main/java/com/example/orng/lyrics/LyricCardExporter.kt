package com.example.orng.lyrics

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.ui.graphics.toArgb
import com.example.ui.theme.OrngThemePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object LyricCardExporter {

    fun renderLyricCardBitmap(
        lines: List<String>,
        trackTitle: String,
        artist: String,
        palette: OrngThemePalette,
        stationeryGrid: Boolean
    ): Bitmap {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap((w).coerceAtLeast(1), (h).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.bg.toArgb() }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        if (stationeryGrid) {
            val gridPaint = Paint().apply {
                color = palette.ink.copy(alpha = 0.08f).toArgb()
                strokeWidth = 2f
            }
            var x = 0f
            while (x <= w) {
                canvas.drawLine(x, 0f, x, h.toFloat(), gridPaint)
                x += 48f
            }
            var y = 0f
            while (y <= h) {
                canvas.drawLine(0f, y, w.toFloat(), y, gridPaint)
                y += 48f
            }
        }

        val cardRect = RectF(84f, 120f, w - 84f, h - 120f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface.toArgb() }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (stationeryGrid) 5f else 3f
            color = if (stationeryGrid) palette.ink.toArgb() else palette.accent.toArgb()
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, borderPaint)

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent.toArgb() }
        canvas.drawRoundRect(RectF(140f, 180f, 360f, 240f), 30f, 30f, badgePaint)

        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onAccent.toArgb()
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("SYNCED LYRICS", 162f, 221f, badgeText)

        val lyricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb()
            textSize = 54f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        var yPos = 360f
        lines.take(5).forEach { line ->
            val wrapped = wrapText(line, lyricPaint, w - 280f)
            wrapped.forEach { seg ->
                if (yPos < h - 300f) {
                    canvas.drawText(seg, 140f, yPos, lyricPaint)
                    yPos += 76f
                }
            }
            yPos += 24f
        }

        val footerTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb()
            textSize = 38f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val footerArtist = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.inkMuted.toArgb()
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(trackTitle.take(36), 140f, h - 220f, footerTitle)
        canvas.drawText(artist.take(44), 140f, h - 172f, footerArtist)

        return bmp
    }

    suspend fun exportPng(
        context: Context,
        destUri: Uri,
        bitmap: Bitmap
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
            } ?: error("Cannot write PNG")
            "Saved Lyric Card PNG"
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = word
            }
        }
        if (current.isNotEmpty()) lines.add(current)
        return lines
    }
}
