package com.example.orng.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class ReplayShareLayout(val id: String, val label: String, val tag: String) {
    HOLO_CARD("HOLO_CARD", "HOLO TCG CARD", "COLLECTOR"),
    BENTO_GRID("BENTO_GRID", "BENTO GRID", "STATS"),
    RECEIPT_STRIP("RECEIPT_STRIP", "TOP 5 RECEIPT", "SCAN"),
    AUDIO_DNA("AUDIO_DNA", "AUDIO DNA", "POSTER")
}

/**
 * High-Resolution (1080×1920) Instagram Story PNG & Animated MP4 Clip Exporter
 * for BOUNZE! Replay. Supports direct `com.instagram.share.ADD_TO_STORY` launch
 * with FileProvider URI grants and graceful Android Share Sheet fallback.
 */
object BounzeReplayStoryExporter {

    private const val IG_PACKAGE = "com.instagram.android"
    private const val IG_STORY_ACTION = "com.instagram.share.ADD_TO_STORY"

    fun renderStoryBitmap(
        data: BounzeReplayData,
        layout: ReplayShareLayout,
        cardIndex: Int = -1,
        width: Int = 1080,
        height: Int = 1920
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawStoryFrame(canvas, data, layout, cardIndex, animPhase = 0.35f, w = width.toFloat(), h = height.toFloat())
        return bmp
    }

    private fun drawStoryFrame(
        canvas: Canvas,
        data: BounzeReplayData,
        layout: ReplayShareLayout,
        cardIndex: Int,
        animPhase: Float,
        w: Float,
        h: Float
    ) {
        val s = w / 1080f
        val bgTop = when (layout) {
            ReplayShareLayout.HOLO_CARD -> AColor.parseColor("#111322")
            ReplayShareLayout.BENTO_GRID -> AColor.parseColor("#FFF8EA")
            ReplayShareLayout.RECEIPT_STRIP -> AColor.parseColor("#181920")
            ReplayShareLayout.AUDIO_DNA -> AColor.parseColor("#101A14")
        }
        val bgBottom = when (layout) {
            ReplayShareLayout.HOLO_CARD -> AColor.parseColor("#1F1638")
            ReplayShareLayout.BENTO_GRID -> AColor.parseColor("#FFE8C2")
            ReplayShareLayout.RECEIPT_STRIP -> AColor.parseColor("#2A2334")
            ReplayShareLayout.AUDIO_DNA -> AColor.parseColor("#1D132B")
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w, h, bgTop, bgBottom, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // Subtle Neo-Brutal architectural grid
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (layout == ReplayShareLayout.BENTO_GRID) AColor.argb(26, 17, 17, 17) else AColor.argb(26, 255, 255, 255)
            strokeWidth = 2f * s
        }
        val step = 72f * s
        var gx = 0f
        while (gx < w) {
            canvas.drawLine(gx, 0f, gx, h, gridPaint)
            gx += step
        }
        var gy = 0f
        while (gy < h) {
            canvas.drawLine(0f, gy, w, gy, gridPaint)
            gy += step
        }

        // Animated sparkle starbursts
        val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AColor.parseColor("#CCFF00")
            style = Paint.Style.FILL
        }
        for (i in 0 until 10) {
            val ang = animPhase * 6.28318f + i * 0.68f
            val sx = (0.08f + (i * 0.095f) % 0.88f) * w + cos(ang) * 16f * s
            val sy = (0.06f + ((i * 0.13f) % 0.88f)) * h + sin(ang) * 16f * s
            val r = (7f + (i % 3) * 4f) * s
            canvas.drawCircle(sx, sy, r, sparkPaint)
        }

        when (layout) {
            ReplayShareLayout.HOLO_CARD -> drawHoloCardStory(canvas, data, cardIndex, animPhase, w, h, s)
            ReplayShareLayout.BENTO_GRID -> drawBentoGridStory(canvas, data, animPhase, w, h, s)
            ReplayShareLayout.RECEIPT_STRIP -> drawReceiptStory(canvas, data, w, h, s)
            ReplayShareLayout.AUDIO_DNA -> drawAudioDnaStory(canvas, data, animPhase, w, h, s)
        }
    }

    private fun drawBrutalBox(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        fillColor: Int,
        borderColor: Int = AColor.parseColor("#111111"),
        borderWidth: Float = 8f,
        shadowOffset: Float = 14f
    ) {
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(rect.left + shadowOffset, rect.top + shadowOffset, rect.right + shadowOffset, rect.bottom + shadowOffset),
            radius, radius, shadowPaint
        )
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(rect, radius, radius, fillPaint)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = borderWidth
        }
        canvas.drawRoundRect(rect, radius, radius, strokePaint)
    }

    private fun drawClippedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        paint: TextPaint
    ) {
        val ellipsized = TextUtils.ellipsize(text, paint, maxWidth, TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipsized, x, y, paint)
    }

    private fun drawHoloCardStory(
        canvas: Canvas,
        data: BounzeReplayData,
        cardIndex: Int,
        animPhase: Float,
        w: Float,
        h: Float,
        s: Float
    ) {
        val outer = RectF(86f * s, 140f * s, w - 86f * s, h - 150f * s)
        drawBrutalBox(canvas, outer, 44f * s, AColor.parseColor("#FFD84D"), AColor.parseColor("#0B0B0F"), 10f * s, 18f * s)

        // Holographic foil gradient sheen inside card frame
        val inner = RectF(outer.left + 26f * s, outer.top + 26f * s, outer.right - 26f * s, outer.bottom - 26f * s)
        val holoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            val shift = (animPhase * w * 1.4f) % (w * 1.4f)
            shader = LinearGradient(
                inner.left - shift * 0.4f, inner.top,
                inner.right + shift * 0.4f, inner.bottom,
                intArrayOf(
                    AColor.parseColor("#FFFDF5"),
                    AColor.parseColor("#E3FF7A"),
                    AColor.parseColor("#A5E8FF"),
                    AColor.parseColor("#FFB6EA"),
                    AColor.parseColor("#FFFDF5")
                ),
                null,
                Shader.TileMode.MIRROR
            )
        }
        canvas.drawRoundRect(inner, 30f * s, 30f * s, holoPaint)
        canvas.drawRoundRect(inner, 30f * s, 30f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AColor.parseColor("#111111")
            style = Paint.Style.STROKE
            strokeWidth = 6f * s
        })

        val ink = AColor.parseColor("#111111")
        val monoBold = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = ink
            textSize = 28f * s
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = ink
            textSize = 54f * s
        }
        val bigNumPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = AColor.parseColor("#CCFF00")
            textSize = 112f * s
        }

        // Card header: Rarity + Name + HP
        val rarityText = if (data.totalMinutes >= 300 || data.losslessPercent >= 40) "★ SECRET HOLO EX ★" else "★ ULTRA HOLO ★"
        drawBrutalBox(canvas, RectF(inner.left + 32f * s, inner.top + 32f * s, inner.left + 440f * s, inner.top + 96f * s), 16f * s, AColor.parseColor("#111111"), ink, 4f * s, 6f * s)
        val whiteMono = TextPaint(monoBold).apply { color = AColor.parseColor("#CCFF00"); textSize = 26f * s }
        canvas.drawText(rarityText, inner.left + 52f * s, inner.top + 74f * s, whiteMono)

        val hpText = "HP ${data.totalMinutes.coerceAtLeast(1)}m"
        val hpW = titlePaint.measureText(hpText)
        canvas.drawText(hpText, inner.right - 36f * s - hpW, inner.top + 84f * s, TextPaint(titlePaint).apply {
            textSize = 44f * s
            color = AColor.parseColor("#D90429")
        })

        // Card Title
        drawClippedText(
            canvas,
            data.personaTitle.uppercase(Locale.US),
            inner.left + 36f * s,
            inner.top + 168f * s,
            inner.width() - 72f * s,
            titlePaint
        )

        // Center Holo Artwork Window (Dark stage with stats & top anthem)
        val artRect = RectF(inner.left + 36f * s, inner.top + 204f * s, inner.right - 36f * s, inner.top + 760f * s)
        drawBrutalBox(canvas, artRect, 26f * s, AColor.parseColor("#12131F"), ink, 7f * s, 10f * s)

        // Diagonal prism ribbons inside artwork window
        val prismPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AColor.argb(46, 204, 255, 0)
            strokeWidth = 28f * s
        }
        for (i in -2..5) {
            val offset = (i * 150f + animPhase * 220f) * s
            canvas.drawLine(artRect.left + offset, artRect.top, artRect.left + offset - 220f * s, artRect.bottom, prismPaint)
        }

        val subWhite = TextPaint(monoBold).apply { color = AColor.parseColor("#7CD4FF"); textSize = 26f * s }
        canvas.drawText("BOUNZE! REPLAY ${data.yearLabel} // #00${if (cardIndex in 0..7) cardIndex + 1 else 1}", artRect.left + 34f * s, artRect.top + 66f * s, subWhite)

        canvas.drawText("${data.totalMinutes}", artRect.left + 34f * s, artRect.top + 206f * s, bigNumPaint)
        canvas.drawText("MINUTES LISTENED", artRect.left + 34f * s, artRect.top + 256f * s, TextPaint(monoBold).apply {
            color = AColor.WHITE
            textSize = 30f * s
        })

        val topTrack = data.topTracks.firstOrNull()
        val topArtist = data.topArtists.firstOrNull()
        val anthemLabel = topTrack?.first?.title ?: "PLAY SONGS TO UNLOCK"
        val artistLabel = topArtist?.first ?: (topTrack?.first?.artist ?: "BOUNZE! COLLECTOR")

        drawBrutalBox(
            canvas,
            RectF(artRect.left + 30f * s, artRect.top + 304f * s, artRect.right - 30f * s, artRect.bottom - 34f * s),
            18f * s,
            AColor.parseColor("#1D2033"),
            AColor.parseColor("#CCFF00"),
            4f * s,
            0f
        )
        canvas.drawText("#1 ANTHEM ATTACK", artRect.left + 56f * s, artRect.top + 356f * s, TextPaint(monoBold).apply {
            color = AColor.parseColor("#FFD84D")
            textSize = 24f * s
        })
        drawClippedText(
            canvas,
            anthemLabel.uppercase(Locale.US),
            artRect.left + 56f * s,
            artRect.top + 414f * s,
            artRect.width() - 112f * s,
            TextPaint(titlePaint).apply { color = AColor.WHITE; textSize = 40f * s }
        )
        drawClippedText(
            canvas,
            "HEADLINER: $artistLabel · ${topTrack?.second ?: data.totalPlays} PLAYS",
            artRect.left + 56f * s,
            artRect.top + 464f * s,
            artRect.width() - 112f * s,
            TextPaint(monoBold).apply { color = AColor.parseColor("#FF9DE2"); textSize = 26f * s }
        )

        // Pokemon-style Moves / Stats Section
        val move1Y = artRect.bottom + 72f * s
        drawMoveRow(canvas, inner.left + 40f * s, move1Y, inner.width() - 80f * s, "⚡ TOP TRACKS", "${data.uniqueTracks} UNIQUE", "${data.totalPlays}x", s)
        drawMoveRow(canvas, inner.left + 40f * s, move1Y + 118f * s, inner.width() - 80f * s, "🔥 AVG TEMPO", if (data.avgBpm > 0) "${data.avgBpm} BPM" else "PURE GROOVE", "${data.losslessPercent}% HI-RES", s)
        drawMoveRow(canvas, inner.left + 40f * s, move1Y + 236f * s, inner.width() - 80f * s, "🌙 PEAK HOUR", data.peakHourLabel.uppercase(Locale.US), "${data.uniqueArtists} ARTISTS", s)

        // Top 3 Mini Deck Strip
        val deckY = move1Y + 340f * s
        data.topTracks.take(3).forEachIndexed { idx, (tr, cnt) ->
            val rowY = deckY + idx * 54f * s
            drawClippedText(
                canvas,
                "0${idx + 1}. ${tr.title} — ${tr.artist} ($cnt×)",
                inner.left + 44f * s,
                rowY,
                inner.width() - 88f * s,
                TextPaint(monoBold).apply { textSize = 24f * s }
            )
        }

        // Bottom Scannable Code-128B Barcode + Real QR Code
        val footerTop = inner.bottom - 186f * s
        RealBarcodeEncoder.drawCode128OnAndroidCanvas(
            canvas = canvas,
            payload = "BOUNZE-${data.yearLabel}-${data.totalMinutes}M",
            left = inner.left + 38f * s,
            top = footerTop + 26f * s,
            width = inner.width() - 250f * s,
            height = 112f * s,
            barColor = ink,
            bgColor = AColor.WHITE,
            maxChars = 22
        )
        RealBarcodeEncoder.drawQrOnAndroidCanvas(
            canvas = canvas,
            payload = "BOUNZE! Replay ${data.yearLabel} | ${data.personaTitle} | ${data.totalMinutes}m | #1 ${topTrack?.first?.title ?: "Hi-Fi"}",
            left = inner.right - 184f * s,
            top = footerTop + 12f * s,
            sizePx = 146f * s,
            darkColor = ink,
            lightColor = AColor.WHITE
        )
    }

    private fun drawMoveRow(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        title: String,
        subtitle: String,
        power: String,
        s: Float
    ) {
        val ink = AColor.parseColor("#111111")
        val rect = RectF(x, y - 42f * s, x + width, y + 54f * s)
        drawBrutalBox(canvas, rect, 16f * s, AColor.WHITE, ink, 4.5f * s, 7f * s)
        val titleP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = ink
            textSize = 30f * s
        }
        val subP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = AColor.parseColor("#4A4F66")
            textSize = 22f * s
        }
        val powP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = AColor.parseColor("#D90429")
            textSize = 30f * s
        }
        val powW = powP.measureText(power)
        drawClippedText(canvas, title, x + 22f * s, y + 2f * s, width - powW - 56f * s, titleP)
        drawClippedText(canvas, subtitle, x + 22f * s, y + 36f * s, width - powW - 56f * s, subP)
        canvas.drawText(power, x + width - 22f * s - powW, y + 18f * s, powP)
    }

    private fun drawBentoGridStory(canvas: Canvas, data: BounzeReplayData, animPhase: Float, w: Float, h: Float, s: Float) {
        val ink = AColor.parseColor("#111111")
        val pad = 74f * s
        val titleP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = ink
            textSize = 62f * s
        }
        val monoP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = ink
            textSize = 26f * s
        }
        canvas.drawText("BOUNZE! REPLAY ${data.yearLabel}", pad, 160f * s, titleP)
        canvas.drawText("BENTO EDITION // 100% REAL LISTENING DATA", pad, 206f * s, monoP)

        val colW = (w - pad * 2f - 28f * s) * 0.5f
        // Row 1: Minutes + Plays
        drawBentoTile(canvas, RectF(pad, 250f * s, pad + colW, 560f * s), AColor.parseColor("#CCFF00"), "MINUTES", "${data.totalMinutes}", "LISTENING TIME", s)
        drawBentoTile(canvas, RectF(pad + colW + 28f * s, 250f * s, w - pad, 560f * s), AColor.parseColor("#FF9DE2"), "SESSIONS", "${data.totalPlays}", "${data.uniqueArtists} ARTISTS", s)

        // Row 2: Full width Top 5 Tracks card
        val tracksRect = RectF(pad, 594f * s, w - pad, 1170f * s)
        drawBrutalBox(canvas, tracksRect, 28f * s, AColor.parseColor("#14151F"), ink, 8f * s, 14f * s)
        canvas.drawText("TOP 5 TRACKS ON REPEAT", tracksRect.left + 34f * s, tracksRect.top + 66f * s, TextPaint(monoP).apply {
            color = AColor.parseColor("#CCFF00")
            textSize = 28f * s
        })
        val tracksToShow = data.topTracks.take(5)
        if (tracksToShow.isEmpty()) {
            canvas.drawText("Spin tracks in BOUNZE! to build your top 5", tracksRect.left + 34f * s, tracksRect.top + 160f * s, TextPaint(monoP).apply { color = AColor.WHITE })
        } else {
            tracksToShow.forEachIndexed { idx, (tr, cnt) ->
                val ry = tracksRect.top + 144f * s + idx * 86f * s
                canvas.drawText("0${idx + 1}", tracksRect.left + 34f * s, ry, TextPaint(titleP).apply {
                    color = if (idx == 0) AColor.parseColor("#FFD84D") else AColor.parseColor("#7CD4FF")
                    textSize = 42f * s
                })
                drawClippedText(canvas, tr.title, tracksRect.left + 114f * s, ry - 8f * s, tracksRect.width() - 250f * s, TextPaint(titleP).apply {
                    color = AColor.WHITE
                    textSize = 32f * s
                })
                drawClippedText(canvas, tr.artist, tracksRect.left + 114f * s, ry + 26f * s, tracksRect.width() - 250f * s, TextPaint(monoP).apply {
                    color = AColor.parseColor("#CBD5E1")
                    textSize = 22f * s
                })
                val playLabel = "${cnt}×"
                val pw = monoP.measureText(playLabel)
                canvas.drawText(playLabel, tracksRect.right - 34f * s - pw, ry, TextPaint(monoP).apply {
                    color = AColor.parseColor("#CCFF00")
                    textSize = 28f * s
                })
            }
        }

        // Row 3: Persona + Hi-Res / BPM
        drawBentoTile(canvas, RectF(pad, 1206f * s, pad + colW, 1510f * s), AColor.parseColor("#7CD4FF"), "AVG TEMPO", if (data.avgBpm > 0) "${data.avgBpm}" else "—", "BPM · ${data.losslessPercent}% HI-RES", s)
        drawBentoTile(canvas, RectF(pad + colW + 28f * s, 1206f * s, w - pad, 1510f * s), AColor.parseColor("#FFD84D"), "PEAK VIBE", data.peakHourLabel.substringBefore(" ·"), data.personaTitle.take(18), s)

        // Row 4: Real Barcode & QR footer
        val footRect = RectF(pad, 1546f * s, w - pad, 1796f * s)
        drawBrutalBox(canvas, footRect, 24f * s, AColor.WHITE, ink, 7f * s, 12f * s)
        RealBarcodeEncoder.drawCode128OnAndroidCanvas(
            canvas,
            "BOUNZE-BENTO-${data.totalMinutes}M",
            footRect.left + 28f * s,
            footRect.top + 36f * s,
            footRect.width() - 240f * s,
            136f * s,
            ink,
            AColor.WHITE
        )
        RealBarcodeEncoder.drawQrOnAndroidCanvas(
            canvas,
            "BOUNZE! Replay ${data.yearLabel} | ${data.totalMinutes}m | ${data.personaTitle}",
            footRect.right - 196f * s,
            footRect.top + 34f * s,
            172f * s,
            ink,
            AColor.WHITE
        )
    }

    private fun drawBentoTile(
        canvas: Canvas,
        rect: RectF,
        bgColor: Int,
        kicker: String,
        value: String,
        sub: String,
        s: Float
    ) {
        val ink = AColor.parseColor("#111111")
        drawBrutalBox(canvas, rect, 28f * s, bgColor, ink, 7f * s, 12f * s)
        val monoP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = ink
            textSize = 24f * s
        }
        val valP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = ink
            textSize = 84f * s
        }
        canvas.drawText(kicker, rect.left + 28f * s, rect.top + 58f * s, monoP)
        drawClippedText(canvas, value, rect.left + 28f * s, rect.top + 178f * s, rect.width() - 56f * s, valP)
        drawClippedText(canvas, sub, rect.left + 28f * s, rect.bottom - 36f * s, rect.width() - 56f * s, monoP)
    }

    private fun drawReceiptStory(canvas: Canvas, data: BounzeReplayData, w: Float, h: Float, s: Float) {
        val ink = AColor.parseColor("#111111")
        val paper = RectF(110f * s, 120f * s, w - 110f * s, h - 130f * s)
        drawBrutalBox(canvas, paper, 12f * s, AColor.parseColor("#FFFDF6"), ink, 8f * s, 18f * s)

        val mono = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = ink
            textSize = 28f * s
        }
        val header = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = ink
            textSize = 52f * s
            textAlign = Paint.Align.CENTER
        }
        val centerMono = TextPaint(mono).apply { textAlign = Paint.Align.CENTER; textSize = 26f * s }
        val cx = w * 0.5f
        canvas.drawText("BOUNZE! RECEIPT", cx, paper.top + 96f * s, header)
        canvas.drawText("REPLAY ${data.yearLabel} · HI-RES AUDIO STORE", cx, paper.top + 144f * s, centerMono)
        canvas.drawText("=====================================", cx, paper.top + 196f * s, centerMono)

        var y = paper.top + 266f * s
        canvas.drawText("QTY  ITEM (TRACK / ARTIST)", paper.left + 44f * s, y, mono)
        canvas.drawText("PLAYS", paper.right - 150f * s, y, mono)
        y += 38f * s
        canvas.drawText("-------------------------------------", cx, y, centerMono)
        y += 64f * s

        val items = data.topTracks.take(5)
        if (items.isEmpty()) {
            canvas.drawText("01   LISTEN TO SONGS TO PRINT", paper.left + 44f * s, y, mono)
            y += 72f * s
        } else {
            items.forEachIndexed { idx, (tr, cnt) ->
                drawClippedText(canvas, "0${idx + 1}   ${tr.title.uppercase(Locale.US)}", paper.left + 44f * s, y, paper.width() - 220f * s, mono)
                canvas.drawText("${cnt}x", paper.right - 130f * s, y, mono)
                y += 38f * s
                drawClippedText(canvas, "     ${tr.artist}", paper.left + 44f * s, y, paper.width() - 120f * s, TextPaint(mono).apply {
                    color = AColor.parseColor("#555555")
                    textSize = 24f * s
                })
                y += 70f * s
            }
        }

        y += 20f * s
        canvas.drawText("-------------------------------------", cx, y, centerMono)
        y += 66f * s
        canvas.drawText("TOTAL MINUTES:", paper.left + 44f * s, y, mono)
        canvas.drawText("${data.totalMinutes} MIN", paper.right - 220f * s, y, mono)
        y += 54f * s
        canvas.drawText("TOP ARTIST:", paper.left + 44f * s, y, mono)
        drawClippedText(canvas, data.topArtists.firstOrNull()?.first?.uppercase(Locale.US) ?: "BOUNZE", paper.left + 290f * s, y, paper.width() - 334f * s, mono)
        y += 54f * s
        canvas.drawText("SOUND PERSONA:", paper.left + 44f * s, y, mono)
        drawClippedText(canvas, data.personaTitle.take(20), paper.left + 330f * s, y, paper.width() - 374f * s, mono)
        y += 54f * s
        canvas.drawText("HI-RES FIDELITY:", paper.left + 44f * s, y, mono)
        canvas.drawText("${data.losslessPercent}%", paper.right - 140f * s, y, mono)

        // Real scannable Code-128B Barcode + QR
        val barTop = paper.bottom - 290f * s
        RealBarcodeEncoder.drawCode128OnAndroidCanvas(
            canvas,
            "RCPT-${data.yearLabel}-${data.totalMinutes}M-${data.totalPlays}P",
            paper.left + 50f * s,
            barTop,
            paper.width() - 280f * s,
            156f * s,
            ink,
            AColor.parseColor("#FFFDF6")
        )
        RealBarcodeEncoder.drawQrOnAndroidCanvas(
            canvas,
            "BOUNZE! Receipt ${data.yearLabel}: ${data.totalMinutes}m | #1 ${items.firstOrNull()?.first?.title ?: "Music"}",
            paper.right - 216f * s,
            barTop,
            166f * s,
            ink,
            AColor.parseColor("#FFFDF6")
        )
        canvas.drawText("THANK YOU FOR BOUNZING IN HI-RES!", cx, paper.bottom - 62f * s, centerMono)
    }

    private fun drawAudioDnaStory(canvas: Canvas, data: BounzeReplayData, animPhase: Float, w: Float, h: Float, s: Float) {
        val pad = 74f * s
        val lime = AColor.parseColor("#CCFF00")
        val whiteP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = AColor.WHITE
            textSize = 64f * s
        }
        val monoLime = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = lime
            textSize = 28f * s
        }
        canvas.drawText("AUDIO DNA // ${data.yearLabel}", pad, 162f * s, monoLime)
        drawClippedText(canvas, data.personaTitle, pad, 240f * s, w - pad * 2f, whiteP)

        // 24-hour listening spectrum waveform card
        val waveRect = RectF(pad, 300f * s, w - pad, 820f * s)
        drawBrutalBox(canvas, waveRect, 28f * s, AColor.parseColor("#141824"), lime, 6f * s, 12f * s)
        canvas.drawText("24-HOUR SONIC ACTIVITY CLOCK", waveRect.left + 32f * s, waveRect.top + 60f * s, monoLime)
        val maxH = (data.hourlyDistribution.maxOrNull() ?: 1).coerceAtLeast(1)
        val barAreaW = waveRect.width() - 64f * s
        val barW = barAreaW / 24f
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (hr in 0 until 24) {
            val v = data.hourlyDistribution.getOrElse(hr) { 0 }
            val frac = (v.toFloat() / maxH.toFloat()).coerceIn(0.08f, 1f)
            val bh = frac * 310f * s * (0.92f + 0.08f * sin(animPhase * 6.28f + hr * 0.4f))
            barPaint.color = when {
                frac >= 0.75f -> lime
                frac >= 0.40f -> AColor.parseColor("#7CD4FF")
                else -> AColor.parseColor("#C7B8FF")
            }
            val bx = waveRect.left + 32f * s + hr * barW
            canvas.drawRoundRect(
                RectF(bx + 4f * s, waveRect.bottom - 62f * s - bh, bx + barW - 4f * s, waveRect.bottom - 62f * s),
                6f * s, 6f * s, barPaint
            )
        }
        canvas.drawText("PEAK: ${data.peakHourLabel.uppercase(Locale.US)}", waveRect.left + 32f * s, waveRect.bottom - 20f * s, TextPaint(monoLime).apply {
            color = AColor.parseColor("#FFD84D")
            textSize = 24f * s
        })

        // Top Artists + Genres card
        val artCard = RectF(pad, 860f * s, w - pad, 1490f * s)
        drawBrutalBox(canvas, artCard, 28f * s, AColor.parseColor("#FFFDF7"), AColor.parseColor("#111111"), 8f * s, 14f * s)
        val ink = AColor.parseColor("#111111")
        canvas.drawText("HEADLINER ARTISTS", artCard.left + 34f * s, artCard.top + 64f * s, TextPaint(monoLime).apply { color = ink })
        val topArtMax = (data.topArtists.firstOrNull()?.second ?: 1).coerceAtLeast(1)
        data.topArtists.take(5).forEachIndexed { idx, (artist, cnt) ->
            val ry = artCard.top + 132f * s + idx * 88f * s
            drawClippedText(canvas, "0${idx + 1}. $artist", artCard.left + 34f * s, ry, artCard.width() - 180f * s, TextPaint(whiteP).apply {
                color = ink
                textSize = 32f * s
            })
            val barFull = artCard.width() - 68f * s
            val fillFrac = (cnt.toFloat() / topArtMax.toFloat()).coerceIn(0.15f, 1f)
            canvas.drawRoundRect(RectF(artCard.left + 34f * s, ry + 14f * s, artCard.left + 34f * s + barFull * fillFrac, ry + 34f * s), 8f * s, 8f * s, Paint().apply {
                color = when (idx) {
                    0 -> AColor.parseColor("#CCFF00")
                    1 -> AColor.parseColor("#FF9DE2")
                    2 -> AColor.parseColor("#7CD4FF")
                    else -> AColor.parseColor("#FFD84D")
                }
            })
        }

        // Bottom scannable badge
        val foot = RectF(pad, 1530f * s, w - pad, 1790f * s)
        drawBrutalBox(canvas, foot, 24f * s, AColor.WHITE, ink, 7f * s, 12f * s)
        RealBarcodeEncoder.drawCode128OnAndroidCanvas(canvas, "DNA-${data.avgBpm}BPM-${data.losslessPercent}PCT", foot.left + 28f * s, foot.top + 40f * s, foot.width() - 240f * s, 130f * s, ink, AColor.WHITE)
        RealBarcodeEncoder.drawQrOnAndroidCanvas(canvas, "BOUNZE! DNA ${data.yearLabel} | ${data.avgBpm}BPM | ${data.personaTitle}", foot.right - 196f * s, foot.top + 38f * s, 166f * s, ink, AColor.WHITE)
    }

    /**
     * Saves high-res PNG to cache/exports and shares directly to Instagram Stories
     * (or falls back to Android Share Sheet if Instagram is not installed).
     */
    suspend fun shareImageToInstagramStory(
        context: Context,
        data: BounzeReplayData,
        layout: ReplayShareLayout,
        cardIndex: Int = -1,
        preferInstagram: Boolean = true
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = renderStoryBitmap(data, layout, cardIndex)
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(dir, "bounze_replay_${layout.id.lowercase(Locale.US)}_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 96, fos)
            }
            bmp.recycle()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            withContext(Dispatchers.Main) {
                launchStoryIntent(context, uri, "image/png", preferInstagram)
            }
        }
    }

    /**
     * Generates a real animated 4-second 24fps MP4 Story clip cycling through your
     * holographic Replay cards with animated prism sheen, then shares directly to IG Story!
     * Falls back cleanly to high-res PNG if device codec rejects Surface encoding.
     */
    suspend fun shareAnimatedClipToInstagramStory(
        context: Context,
        data: BounzeReplayData,
        preferInstagram: Boolean = true
    ): Result<String> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val mp4File = File(dir, "bounze_replay_${data.periodLabel.lowercase(Locale.US)}_${System.currentTimeMillis()}.mp4")
        val encoded = runCatching {
            encodeAnimatedStoryMp4(context, data, mp4File, width = 720, height = 1280, fps = 30, durationSec = 8)
        }.getOrDefault(false)

        if (encoded && mp4File.exists() && mp4File.length() > 8192L) {
            // Also save a persistent copy into Pictures/Movies so user keeps their Replay video!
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

    private fun saveMp4ToGallery(context: Context, mp4File: File) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Video.Media.DISPLAY_NAME, mp4File.name)
                put(android.provider.MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(android.provider.MediaStore.Video.Media.RELATIVE_PATH, android.os.Environment.DIRECTORY_MOVIES + "/BOUNZE")
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return
            resolver.openOutputStream(itemUri)?.use { out ->
                mp4File.inputStream().use { inp -> inp.copyTo(out) }
            }
        }
    }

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
            setInteger(MediaFormat.KEY_BIT_RATE, 6_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val encoder = MediaCodec.createEncoderByType(mime)
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1

        // Decode #1 track cover art once so the animated MP4 showcases the user's real album cover!
        val topCoverBmp: Bitmap? = runCatching {
            val uriStr = data.topTracks.firstOrNull()?.first?.artUri ?: return@runCatching null
            if (uriStr.startsWith("content://") || uriStr.startsWith("file://")) {
                context.contentResolver.openInputStream(Uri.parse(uriStr))?.use {
                    android.graphics.BitmapFactory.decodeStream(it)
                }
            } else null
        }.getOrNull()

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
                ReplayShareLayout.HOLO_CARD,
                ReplayShareLayout.BENTO_GRID,
                ReplayShareLayout.AUDIO_DNA,
                ReplayShareLayout.RECEIPT_STRIP
            )

            fun drain(endOfStream: Boolean) {
                if (endOfStream) encoder.signalEndOfInputStream()
                while (true) {
                    val outIdx = encoder.dequeueOutputBuffer(bufferInfo, 12_000L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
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
                                // CRITICAL FIX: Stamp EXACT monotonic 30fps presentationTimeUs!
                                // Without this, lockCanvas stamps wall-clock ~3ms deltas turning an 8s video into a 0.3s glitch!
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
                    // Smooth ease-out slide-in + gentle zoom motion for cinematic Spotify-Wrapped feel!
                    val easeIn = 1f - (1f - (localT * 4.5f).coerceIn(0f, 1f)).let { it * it * it }
                    val zoomScale = 0.96f + 0.04f * easeIn + 0.015f * localT
                    c.save()
                    c.scale(zoomScale, zoomScale, width * 0.5f, height * 0.5f)
                    drawStoryFrame(
                        canvas = c,
                        data = data,
                        layout = layouts[slideIdx],
                        cardIndex = slideIdx,
                        animPhase = localT,
                        w = width.toFloat(),
                        h = height.toFloat()
                    )
                    // Overlay top track's crisp framed Album Cover badge on Slide 0 if available!
                    if (slideIdx == 0 && topCoverBmp != null) {
                        val s = width / 1080f
                        val artSize = 186f * s
                        val artRect = RectF(width - artSize - 84f * s, 118f * s, width - 84f * s, 118f * s + artSize)
                        val borderP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = AColor.parseColor(data.themeAccentHex)
                            style = Paint.Style.STROKE
                            strokeWidth = 8f * s
                        }
                        c.drawBitmap(topCoverBmp, null, artRect, null)
                        c.drawRect(artRect, borderP)
                    }
                    c.restore()

                    // Crisp animated top story progress bar showing 4 chapters advancing smoothly
                    val barY = 34f * (width / 1080f)
                    val barPad = 40f * (width / 1080f)
                    val gap = 12f * (width / 1080f)
                    val segW = (width - barPad * 2f - gap * (layouts.size - 1)) / layouts.size
                    val barBgP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.argb(80, 255, 255, 255) }
                    val barFillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.parseColor(data.themeAccentHex) }
                    for (seg in layouts.indices) {
                        val sx = barPad + seg * (segW + gap)
                        c.drawRoundRect(RectF(sx, barY, sx + segW, barY + 9f), 5f, 5f, barBgP)
                        val fill = when {
                            seg < slideIdx -> 1f
                            seg == slideIdx -> localT
                            else -> 0f
                        }
                        if (fill > 0f) {
                            c.drawRoundRect(RectF(sx, barY, sx + segW * fill, barY + 9f), 5f, 5f, barFillP)
                        }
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
            runCatching { topCoverBmp?.recycle() }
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
                putExtra("top_background_color", "#141522")
                putExtra("bottom_background_color", "#22173A")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val resolved = context.packageManager.resolveActivity(igIntent, 0)
            if (resolved != null) {
                context.grantUriPermission(IG_PACKAGE, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(igIntent)
                return "Opened in Instagram Stories!"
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
        return if (preferInstagram) "Instagram not detected — opened Share Sheet!" else "Ready to share!"
    }
}
