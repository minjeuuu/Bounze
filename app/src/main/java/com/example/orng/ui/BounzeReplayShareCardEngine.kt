package com.example.orng.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object BounzeReplayShareCardEngine {

    private const val STORY_W = 1080
    private const val STORY_H = 1920

    fun renderCollectorStoryBitmap(
        summary: ReplayCollectorSummaryData,
        edition: ReplayPosterEdition = ReplayPosterEdition.VINYL_ZINE,
        topCoverArt: Bitmap? = null,
        width: Int = STORY_W,
        height: Int = STORY_H
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val palette = BounzeReplayCreativeBrain.paletteForSlide(edition.ordinal, summary.seedHash)
        val persona = BounzeReplayCreativeBrain.analyzePersona(summary)

        val bgInt = when (edition) {
            ReplayPosterEdition.VINYL_ZINE -> AndroidColor.parseColor("#F7F2E8")
            ReplayPosterEdition.CARTOON_POP -> AndroidColor.parseColor("#FFD84D")
            ReplayPosterEdition.HOLO_TCG -> AndroidColor.parseColor("#121024")
            ReplayPosterEdition.ZINE_RECEIPT -> AndroidColor.parseColor("#FAF8F2")
            ReplayPosterEdition.AUDIO_DNA -> AndroidColor.parseColor("#0B0E16")
        }
        val inkBlack = AndroidColor.parseColor("#08080C")
        val cardInt = if (isBright(bgInt)) AndroidColor.WHITE else AndroidColor.parseColor("#171C2B")
        val inkBg = if (isBright(bgInt)) inkBlack else AndroidColor.parseColor("#FAF7F0")
        val inkCard = if (isBright(cardInt)) inkBlack else AndroidColor.parseColor("#FAF7F0")
        val accentA = toArgbInt(palette.primaryAccent)
        val accentB = toArgbInt(palette.secondaryAccent)
        val accentC = toArgbInt(palette.tertiaryAccent)

        val pFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val pStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = inkBlack
            strokeWidth = 6f
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        val pText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val pMono = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        canvas.drawColor(bgInt)
        pFill.color = withAlpha(if (isBright(bgInt)) inkBlack else accentA, 22)
        var dy = 28f
        while (dy < height) {
            var dx = 28f
            while (dx < width) {
                canvas.drawCircle(dx, dy, 4.5f, pFill)
                dx += 46f
            }
            dy += 46f
        }

        canvas.save()
        canvas.rotate(-1.8f, width / 2f, 112f)
        pFill.color = accentA
        canvas.drawRect(-60f, 70f, width + 60f, 150f, pFill)
        canvas.drawRect(-60f, 70f, width + 60f, 150f, pStroke)
        pMono.color = inkBlack
        pMono.textSize = 30f
        canvas.drawText(
            "★ BOUNZE! ${edition.label} ★ ${summary.editionTitle.uppercase()} ★ ZERO SKIPS ★",
            42f,
            122f,
            pMono
        )
        canvas.restore()

        val margin = 60f
        val contentW = width - margin * 2f

        pText.color = inkBg
        pText.textSize = 84f
        canvas.drawText(persona.rotatingHeadlines.first(), margin, 286f, pText)

        pMono.color = if (isBright(bgInt)) inkBlack else accentA
        pMono.textSize = 28f
        canvas.drawText("${summary.periodSubtitle.uppercase()}  •  ${persona.badgeCode}", margin, 340f, pMono)

        drawVectorMascotStamp(canvas, RectF(width - margin - 168f, 196f, width - margin, 364f), accentA, accentB, accentC, inkBlack)

        val heroRect = RectF(margin, 400f, width - margin, 668f)
        drawBrutalCard(canvas, heroRect, cardInt, inkBlack, 28f, 14f)

        val textLeft: Float
        if (topCoverArt != null) {
            val artRect = RectF(heroRect.left + 30f, heroRect.top + 32f, heroRect.left + 230f, heroRect.top + 232f)
            drawBrutalCard(canvas, artRect, accentB, inkBlack, 18f, 8f)
            canvas.save()
            val clipPath = Path().apply { addRoundRect(artRect, 18f, 18f, Path.Direction.CW) }
            canvas.clipPath(clipPath)
            canvas.drawBitmap(topCoverArt, null, artRect, null)
            canvas.restore()
            canvas.drawRoundRect(artRect, 18f, 18f, pStroke)
            textLeft = artRect.right + 30f
        } else {
            textLeft = heroRect.left + 34f
        }

        val pillRect = RectF(textLeft, heroRect.top + 34f, textLeft + 390f, heroRect.top + 88f)
        pFill.color = accentC
        canvas.drawRoundRect(pillRect, 12f, 12f, pFill)
        canvas.drawRoundRect(pillRect, 12f, 12f, pStroke)
        pMono.color = inkBlack
        pMono.textSize = 24f
        canvas.drawText(persona.archetypeTitle.take(22), pillRect.left + 18f, pillRect.top + 36f, pMono)

        pText.color = inkCard
        pText.textSize = 33f
        drawWrappedText(canvas, "“${persona.wittyMascotQuote}”", textLeft, heroRect.top + 144f, heroRect.right - 30f - textLeft, 44f, 3, pText)

        val statTop = 710f
        val statBottom = 895f
        val statGap = 24f
        val statW = (contentW - statGap * 2f) / 3f
        listOf(
            Triple("MINUTES", summary.totalMinutes.toString(), accentA),
            Triple("AVG BPM", "${summary.avgBpm}", accentB),
            Triple("HI-RES", "${summary.hiResPercent}%", accentC)
        ).forEachIndexed { idx, (lbl, value, col) ->
            val left = margin + idx * (statW + statGap)
            val r = RectF(left, statTop, left + statW, statBottom)
            drawBrutalCard(canvas, r, col, inkBlack, 24f, 12f)
            pMono.color = withAlpha(inkBlack, 200)
            pMono.textSize = 24f
            canvas.drawText(lbl, r.left + 24f, r.top + 54f, pMono)
            pText.color = inkBlack
            pText.textSize = 54f
            canvas.drawText(truncateText(value, r.width() - 40f, pText), r.left + 24f, r.top + 138f, pText)
        }

        val rosterTop = 940f
        val rosterBottom = 1600f
        if (edition == ReplayPosterEdition.AUDIO_DNA) {
            val dnaRect = RectF(margin, rosterTop, width - margin, rosterBottom)
            drawBrutalCard(canvas, dnaRect, cardInt, inkBlack, 26f, 12f)
            pMono.color = accentA
            pMono.textSize = 28f
            canvas.drawText("AUDIO DNA SPECTRUM  •  ${summary.topGenre.uppercase()}", dnaRect.left + 32f, dnaRect.top + 64f, pMono)

            val bars = floatArrayOf(0.45f, 0.88f, 0.62f, 1.0f, 0.78f, 0.56f, 0.94f, 0.72f, 0.86f, 0.50f, 0.80f, 0.65f, 0.90f, 0.58f)
            val barColors = intArrayOf(accentA, accentB, accentC)
            val areaL = dnaRect.left + 36f
            val areaR = dnaRect.right - 36f
            val baseBottom = dnaRect.top + 360f
            val maxBarH = 240f
            val gap = 14f
            val barW = (areaR - areaL - gap * (bars.size - 1)) / bars.size
            bars.forEachIndexed { i, f ->
                val x = areaL + i * (barW + gap)
                val h = maxBarH * f
                val br = RectF(x, baseBottom - h, x + barW, baseBottom)
                pFill.color = barColors[i % barColors.size]
                canvas.drawRoundRect(br, 10f, 10f, pFill)
                canvas.drawRoundRect(br, 10f, 10f, pStroke)
            }

            val top3 = summary.topTracks.take(3).ifEmpty { listOf("Start Spinning" to "BOUNZE!") }
            var y = baseBottom + 78f
            top3.forEachIndexed { idx, (t, a) ->
                pMono.color = accentA
                pMono.textSize = 34f
                canvas.drawText("0${idx + 1}", dnaRect.left + 36f, y, pMono)
                pText.color = inkCard
                pText.textSize = 32f
                canvas.drawText(truncateText("$t — $a", dnaRect.width() - 140f, pText), dnaRect.left + 104f, y, pText)
                y += 74f
            }
        } else {
            val colGap = 28f
            val colW = (contentW - colGap) / 2f
            drawRosterList(
                canvas, RectF(margin, rosterTop, margin + colW, rosterBottom),
                "TOP 5 TRACKS", accentA, cardInt, inkCard, inkBlack,
                summary.topTracks.take(5), pFill, pStroke, pText, pMono
            )
            drawRosterList(
                canvas, RectF(margin + colW + colGap, rosterTop, width - margin, rosterBottom),
                "TOP 5 ARTISTS", accentB, cardInt, inkCard, inkBlack,
                summary.topArtists.take(5), pFill, pStroke, pText, pMono
            )
        }

        val footRect = RectF(margin, 1648f, width - margin, 1838f)
        drawBrutalCard(canvas, footRect, cardInt, inkBlack, 22f, 10f)

        pText.color = if (isBright(cardInt)) inkBlack else accentA
        pText.textSize = 44f
        canvas.drawText("BOUNZE!", footRect.left + 32f, footRect.top + 78f, pText)

        pMono.color = inkCard
        pMono.textSize = 24f
        canvas.drawText(
            "${persona.auraTag}  •  ${summary.peakHourLabel}  •  ${summary.streakDays}D STREAK",
            footRect.left + 32f,
            footRect.top + 132f,
            pMono
        )

        pFill.color = inkCard
        val widths = intArrayOf(8, 3, 6, 12, 4, 8, 5, 3, 11, 6, 4, 9, 3, 7, 10)
        var bx = footRect.right - 220f
        for (bw in widths) {
            canvas.drawRect(bx, footRect.top + 38f, bx + bw, footRect.bottom - 38f, pFill)
            bx += bw + 6f
        }

        return bmp
    }

    fun savePosterToGallery(context: Context, bitmap: Bitmap, filenamePrefix: String = "BOUNZE_Replay"): Uri? {
        val fileName = "${filenamePrefix}_${System.currentTimeMillis()}.png"
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/BOUNZE")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching null
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "BOUNZE").apply { mkdirs() }
                val file = File(dir, fileName)
                FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
        }.getOrNull()
    }

    fun sharePosterToInstagramOrSheet(context: Context, bitmap: Bitmap, caption: String = "My BOUNZE! Replay") {
        val cacheDir = File(context.cacheDir, "shared_replays").apply { mkdirs() }
        val file = File(cacheDir, "bounze_story_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        val igIntent = Intent("com.instagram.share.ADD_TO_STORY").apply {
            setDataAndType(uri, "image/png")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra("top_background_color", "#0A0B10")
            putExtra("bottom_background_color", "#151824")
        }
        val launchedIg = runCatching {
            if (igIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(igIntent)
                true
            } else false
        }.getOrDefault(false)

        if (!launchedIg) {
            val generic = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(generic, "Share BOUNZE! Replay").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    private fun drawBrutalCard(
        canvas: Canvas,
        rect: RectF,
        fillColor: Int,
        borderColor: Int,
        radius: Float,
        shadowOffset: Float
    ) {
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = borderColor }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = fillColor }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = borderColor; strokeWidth = 6f }
        val shadowRect = RectF(rect.left + shadowOffset, rect.top + shadowOffset, rect.right + shadowOffset, rect.bottom + shadowOffset)
        canvas.drawRoundRect(shadowRect, radius, radius, shadowPaint)
        canvas.drawRoundRect(rect, radius, radius, fillPaint)
        canvas.drawRoundRect(rect, radius, radius, strokePaint)
    }

    private fun drawRosterList(
        canvas: Canvas,
        rect: RectF,
        badgeTitle: String,
        badgeColor: Int,
        cardColor: Int,
        inkCard: Int,
        inkBlack: Int,
        items: List<Pair<String, String>>,
        pFill: Paint,
        pStroke: Paint,
        pText: Paint,
        pMono: Paint
    ) {
        drawBrutalCard(canvas, rect, cardColor, inkBlack, 26f, 12f)
        val badgeRect = RectF(rect.left + 26f, rect.top + 26f, rect.left + 276f, rect.top + 78f)
        pFill.color = badgeColor
        canvas.drawRoundRect(badgeRect, 12f, 12f, pFill)
        canvas.drawRoundRect(badgeRect, 12f, 12f, pStroke)
        pMono.color = inkBlack
        pMono.textSize = 23f
        canvas.drawText(badgeTitle, badgeRect.left + 16f, badgeRect.top + 35f, pMono)

        val safeItems = if (items.isEmpty()) listOf("Keep Spinning" to "BOUNZE!") else items
        var rowY = rect.top + 148f
        val maxTextW = rect.width() - 102f
        safeItems.forEachIndexed { idx, (primary, secondary) ->
            pMono.color = if (isBright(cardColor)) inkBlack else badgeColor
            pMono.textSize = 38f
            canvas.drawText("${idx + 1}", rect.left + 28f, rowY, pMono)

            pText.color = inkCard
            pText.textSize = 30f
            canvas.drawText(truncateText(primary, maxTextW, pText), rect.left + 74f, rowY - 4f, pText)

            pMono.color = withAlpha(inkCard, 175)
            pMono.textSize = 22f
            canvas.drawText(truncateText(secondary, maxTextW, pMono), rect.left + 74f, rowY + 30f, pMono)
            rowY += 98f
        }
    }

    private fun drawVectorMascotStamp(
        canvas: Canvas,
        rect: RectF,
        accentA: Int,
        accentB: Int,
        accentC: Int,
        inkBlack: Int
    ) {
        drawBrutalCard(canvas, rect, accentA, inkBlack, 34f, 10f)
        val cx = rect.centerX()
        val cy = rect.centerY()
        val w = rect.width()
        val h = rect.height()

        val pFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = inkBlack }
        val pStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = inkBlack
            strokeWidth = 9f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        canvas.drawOval(RectF(cx - w * 0.25f, cy - h * 0.16f, cx - w * 0.08f, cy + h * 0.06f), pFill)
        pFill.color = AndroidColor.WHITE
        canvas.drawCircle(cx - w * 0.18f, cy - h * 0.09f, 6f, pFill)

        val wink = Path().apply {
            moveTo(cx + w * 0.08f, cy - h * 0.13f)
            lineTo(cx + w * 0.24f, cy - h * 0.04f)
            lineTo(cx + w * 0.08f, cy + h * 0.05f)
        }
        canvas.drawPath(wink, pStroke)

        pFill.color = accentB
        canvas.drawOval(RectF(cx - w * 0.34f, cy + h * 0.07f, cx - w * 0.18f, cy + h * 0.16f), pFill)
        canvas.drawOval(RectF(cx + w * 0.18f, cy + h * 0.07f, cx + w * 0.34f, cy + h * 0.16f), pFill)

        pFill.color = inkBlack
        val smile = Path().apply {
            moveTo(cx - w * 0.20f, cy + h * 0.16f)
            quadTo(cx, cy + h * 0.38f, cx + w * 0.20f, cy + h * 0.16f)
            close()
        }
        canvas.drawPath(smile, pFill)

        pFill.color = accentC
        canvas.drawCircle(rect.right - 22f, rect.top + 22f, 10f, pFill)
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxW: Float,
        lineHeight: Float,
        maxLines: Int,
        paint: Paint
    ) {
        val words = text.split(" ")
        var line = ""
        var y = startY
        var count = 0
        for (word in words) {
            val test = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(test) <= maxW) {
                line = test
            } else {
                count++
                if (count >= maxLines) {
                    canvas.drawText(truncateText(line, maxW, paint), x, y, paint)
                    return
                }
                canvas.drawText(line, x, y, paint)
                y += lineHeight
                line = word
            }
        }
        if (line.isNotEmpty() && count < maxLines) {
            canvas.drawText(truncateText(line, maxW, paint), x, y, paint)
        }
    }

    private fun truncateText(text: String, maxW: Float, paint: Paint): String {
        if (paint.measureText(text) <= maxW) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxW) end--
        return text.substring(0, end) + "…"
    }

    private fun toArgbInt(c: androidx.compose.ui.graphics.Color): Int {
        return AndroidColor.argb(
            (c.alpha * 255f).toInt().coerceIn(0, 255),
            (c.red * 255f).toInt().coerceIn(0, 255),
            (c.green * 255f).toInt().coerceIn(0, 255),
            (c.blue * 255f).toInt().coerceIn(0, 255)
        )
    }

    private fun withAlpha(argb: Int, alpha: Int): Int {
        return AndroidColor.argb(alpha.coerceIn(0, 255), AndroidColor.red(argb), AndroidColor.green(argb), AndroidColor.blue(argb))
    }

    private fun isBright(argb: Int): Boolean {
        val r = AndroidColor.red(argb) / 255f
        val g = AndroidColor.green(argb) / 255f
        val b = AndroidColor.blue(argb) / 255f
        return (0.299f * r + 0.587f * g + 0.114f * b) > 0.45f
    }
}
