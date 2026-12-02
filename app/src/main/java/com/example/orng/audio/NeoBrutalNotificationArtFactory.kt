package com.example.orng.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.widget.RemoteViews
import com.example.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

enum class NotifBrutalSeekbarStyle(val id: String) {
    RULER_ACID("ruler_acid"),
    HAZARD_STRIPE("hazard_stripe"),
    SEGMENTED_BLOCKS("segmented_blocks"),
    STEPPED_WAVE("stepped_wave")
}

data class NotifBrutalPalette(
    val ink: Int = 0xFF111111.toInt(),
    val trackDark: Int = 0xFF161820.toInt(),
    val fillAcid: Int = 0xFFCCFF00.toInt(),
    val bufferCyan: Int = 0xFF7CD4FF.toInt(),
    val thumbGold: Int = 0xFFFFD84D.toInt(),
    val secondaryKeycap: Int = 0xFFFFFBF0.toInt(),
    val playKeycap: Int = 0xFFCCFF00.toInt(),
    val pauseKeycap: Int = 0xFFFFD84D.toInt()
)

/**
 * High-DPI Neo-Brutalist Notification Controls & Seekbar Renderer for Android RemoteViews.
 * Intentionally leaves the device's original Now Playing notification background, card chrome,
 * and system Light/Dark title typography untouched—styling strictly the buttons and seekbar.
 */
object NeoBrutalNotificationArtFactory {

    /**
     * Binds crisp Neo-Brutalist buttons and a live Neo-Brutalist seekbar directly onto [views]
     * without overwriting the device's native notification background or text appearance.
     */
    fun bindNeoBrutalControls(
        context: Context,
        views: RemoteViews,
        isPlaying: Boolean,
        progressFraction: Float,
        bufferedFraction: Float = progressFraction,
        seekbarStyle: NotifBrutalSeekbarStyle = NotifBrutalSeekbarStyle.RULER_ACID,
        palette: NotifBrutalPalette = NotifBrutalPalette(),
        renderButtonsAsBitmaps: Boolean = false
    ) {
        if (renderButtonsAsBitmaps) {
            views.setImageViewBitmap(
                R.id.notif_prev,
                renderTransportButtonBitmap(context, kind = "PREV", sizeDp = 38f, palette = palette)
            )
            views.setImageViewBitmap(
                R.id.notif_play_pause,
                renderTransportButtonBitmap(
                    context = context,
                    kind = if (isPlaying) "PAUSE" else "PLAY",
                    sizeDp = 46f,
                    palette = palette
                )
            )
            views.setImageViewBitmap(
                R.id.notif_next,
                renderTransportButtonBitmap(context, kind = "NEXT", sizeDp = 38f, palette = palette)
            )
        } else {
            views.setImageViewResource(R.id.notif_prev, R.drawable.ic_notif_brutal_prev)
            views.setImageViewResource(
                R.id.notif_play_pause,
                if (isPlaying) R.drawable.ic_notif_brutal_pause else R.drawable.ic_notif_brutal_play
            )
            views.setImageViewResource(R.id.notif_next, R.drawable.ic_notif_brutal_next)
        }

        val barBitmap = renderNeoBrutalSeekbarBitmap(
            context = context,
            progressFraction = progressFraction,
            bufferedFraction = bufferedFraction,
            style = seekbarStyle,
            palette = palette
        )
        views.setImageViewBitmap(R.id.notif_progress, barBitmap)
    }

    /**
     * Renders a crisp Neo-Brutalist progress strip designed to sit cleanly inside
     * `R.id.notif_progress` (framed by `bg_notif_brutal_seekbar_frame.xml`).
     */
    fun renderNeoBrutalSeekbarBitmap(
        context: Context,
        progressFraction: Float,
        bufferedFraction: Float = progressFraction,
        style: NotifBrutalSeekbarStyle = NotifBrutalSeekbarStyle.RULER_ACID,
        palette: NotifBrutalPalette = NotifBrutalPalette(),
        widthPx: Int = 720,
        heightPx: Int = 44
    ): Bitmap {
        val w = widthPx.coerceIn(240, 1080)
        val h = heightPx.coerceIn(24, 96)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val wf = w.toFloat()
        val hf = h.toFloat()

        val prog = progressFraction.coerceIn(0f, 1f)
        val buf = bufferedFraction.coerceIn(prog, 1f)
        val fillX = (wf * prog).coerceIn(0f, wf)
        val bufX = (wf * buf).coerceIn(fillX, wf)

        // Base dark track trough
        c.drawColor(palette.trackDark)

        // Optional buffered slice
        if (bufX > fillX + 2f) {
            c.drawRect(
                fillX,
                0f,
                bufX,
                hf,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(95, Color.red(palette.bufferCyan), Color.green(palette.bufferCyan), Color.blue(palette.bufferCyan)) }
            )
        }

        when (style) {
            NotifBrutalSeekbarStyle.RULER_ACID -> {
                // Solid Acid Lime active fill
                if (fillX > 1f) {
                    c.drawRect(0f, 0f, fillX, hf, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.fillAcid })
                }

                // Architectural millimeter ruler ticks across full bar
                val ticks = 36
                val step = wf / ticks
                val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.SQUARE }
                for (i in 1 until ticks) {
                    val tx = i * step
                    val major = i % 4 == 0
                    val isInsideFill = tx <= fillX
                    tickPaint.color = if (isInsideFill) {
                        if (major) palette.ink else Color.argb(145, 17, 17, 17)
                    } else {
                        if (major) Color.argb(165, 255, 251, 240) else Color.argb(75, 255, 251, 240)
                    }
                    tickPaint.strokeWidth = if (major) 3.2f else 1.8f
                    val tickH = if (major) hf * 0.56f else hf * 0.30f
                    c.drawLine(tx, hf - tickH, tx, hf, tickPaint)
                }

                drawPlayheadThumbBlock(c, wf, hf, fillX, palette)
            }

            NotifBrutalSeekbarStyle.HAZARD_STRIPE -> {
                if (fillX > 1f) {
                    c.save()
                    c.clipRect(0f, 0f, fillX, hf)
                    c.drawRect(0f, 0f, fillX, hf, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.fillAcid })
                    val stripeW = hf * 0.65f
                    val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.ink }
                    var x = -hf
                    while (x < fillX + hf) {
                        val p = Path().apply {
                            moveTo(x, hf)
                            lineTo(x + stripeW, hf)
                            lineTo(x + stripeW + hf * 0.75f, 0f)
                            lineTo(x + hf * 0.75f, 0f)
                            close()
                        }
                        c.drawPath(p, stripePaint)
                        x += stripeW * 2.2f
                    }
                    c.restore()
                }
                drawPlayheadThumbBlock(c, wf, hf, fillX, palette)
            }

            NotifBrutalSeekbarStyle.SEGMENTED_BLOCKS -> {
                val blocks = 24
                val gap = 6f
                val padY = 5f
                val bw = ((wf - gap * (blocks + 1)) / blocks).coerceAtLeast(4f)
                val litCount = (prog * blocks).roundToInt().coerceIn(0, blocks)
                val p = Paint(Paint.ANTI_ALIAS_FLAG)
                val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.ink
                    style = Paint.Style.STROKE
                    strokeWidth = 2.5f
                }
                for (i in 0 until blocks) {
                    val left = gap + i * (bw + gap)
                    val rect = RectF(left, padY, left + bw, hf - padY)
                    p.color = when {
                        i == litCount - 1 && litCount > 0 -> palette.thumbGold
                        i < litCount -> palette.fillAcid
                        else -> 0xFF2B2E3D.toInt()
                    }
                    c.drawRoundRect(rect, 4f, 4f, p)
                    c.drawRoundRect(rect, 4f, 4f, strokeP)
                }
            }

            NotifBrutalSeekbarStyle.STEPPED_WAVE -> {
                val bars = 32
                val gap = 4f
                val bw = ((wf - gap * (bars + 1)) / bars).coerceAtLeast(3f)
                val p = Paint(Paint.ANTI_ALIAS_FLAG)
                for (i in 0 until bars) {
                    val frac = i.toFloat() / (bars - 1).coerceAtLeast(1)
                    val amp = 0.34f + 0.56f * abs(sin(i * 0.72f + PI.toFloat() * 0.25f)).toFloat()
                    val bh = (hf - 6f) * amp
                    val left = gap + i * (bw + gap)
                    val top = (hf - bh) * 0.5f
                    p.color = if (frac <= prog) palette.fillAcid else 0xFF34384A.toInt()
                    c.drawRoundRect(RectF(left, top, left + bw, top + bh), 3f, 3f, p)
                }
                drawPlayheadThumbBlock(c, wf, hf, fillX, palette)
            }
        }

        return bmp
    }

    private fun drawPlayheadThumbBlock(
        c: Canvas,
        wf: Float,
        hf: Float,
        fillX: Float,
        palette: NotifBrutalPalette
    ) {
        val thumbW = (hf * 0.58f).coerceIn(18f, 30f)
        val cx = fillX.coerceIn(thumbW * 0.5f, wf - thumbW * 0.5f)
        val rect = RectF(cx - thumbW * 0.5f, 1.5f, cx + thumbW * 0.5f, hf - 1.5f)

        // Crisp vertical divider + bold gold mechanical thumb block
        c.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.thumbGold })
        c.drawRect(
            rect,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.ink
                style = Paint.Style.STROKE
                strokeWidth = 4.2f
            }
        )
        // Center tactile grip notch inside thumb
        c.drawLine(
            cx,
            hf * 0.24f,
            cx,
            hf * 0.76f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.ink
                strokeWidth = 3f
                strokeCap = Paint.Cap.SQUARE
            }
        )
    }

    /**
     * Optional standalone Neo-Brutalist button bitmap renderer (for services that update buttons
     * via `setImageViewBitmap` rather than XML drawables).
     */
    fun renderTransportButtonBitmap(
        context: Context,
        kind: String,
        sizeDp: Float,
        palette: NotifBrutalPalette = NotifBrutalPalette()
    ): Bitmap {
        val density = context.resources.displayMetrics.density.coerceAtLeast(2f)
        val px = (sizeDp * density).roundToInt().coerceIn(72, 192)
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val isPrimary = kind == "PLAY" || kind == "PAUSE"
        val shadowOff = (if (isPrimary) 3.0f else 2.5f) * density
        val strokeW = (if (isPrimary) 2.2f else 2.0f) * density
        val radius = (if (isPrimary) 11f else 9f) * density
        val inset = strokeW * 0.5f

        val faceRect = RectF(
            inset,
            inset,
            px.toFloat() - shadowOff - inset,
            px.toFloat() - shadowOff - inset
        )
        val shadowRect = RectF(
            faceRect.left + shadowOff,
            faceRect.top + shadowOff,
            faceRect.right + shadowOff,
            faceRect.bottom + shadowOff
        )

        val fillCol = when (kind) {
            "PLAY" -> palette.playKeycap
            "PAUSE" -> palette.pauseKeycap
            else -> palette.secondaryKeycap
        }

        c.drawRoundRect(shadowRect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.ink })
        c.drawRoundRect(faceRect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillCol })
        c.drawRoundRect(
            faceRect,
            radius,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.ink
                style = Paint.Style.STROKE
                strokeWidth = strokeW
            }
        )

        val cx = faceRect.centerX()
        val cy = faceRect.centerY()
        val r = min(faceRect.width(), faceRect.height()) * 0.28f
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink
            style = Paint.Style.FILL
        }

        when (kind) {
            "PLAY" -> {
                val p = Path().apply {
                    moveTo(cx - r * 0.42f, cy - r * 0.68f)
                    lineTo(cx + r * 0.72f, cy)
                    lineTo(cx - r * 0.42f, cy + r * 0.68f)
                    close()
                }
                c.drawPath(p, iconPaint)
            }
            "PAUSE" -> {
                val barW = r * 0.44f
                val gap = r * 0.24f
                val halfH = r * 0.68f
                c.drawRect(cx - gap * 0.5f - barW, cy - halfH, cx - gap * 0.5f, cy + halfH, iconPaint)
                c.drawRect(cx + gap * 0.5f, cy - halfH, cx + gap * 0.5f + barW, cy + halfH, iconPaint)
            }
            "PREV" -> {
                val barW = r * 0.30f
                val halfH = r * 0.62f
                c.drawRect(cx - r * 0.76f, cy - halfH, cx - r * 0.76f + barW, cy + halfH, iconPaint)
                val p = Path().apply {
                    moveTo(cx - r * 0.38f, cy)
                    lineTo(cx + r * 0.76f, cy - halfH)
                    lineTo(cx + r * 0.76f, cy + halfH)
                    close()
                }
                c.drawPath(p, iconPaint)
            }
            "NEXT" -> {
                val barW = r * 0.30f
                val halfH = r * 0.62f
                val p = Path().apply {
                    moveTo(cx - r * 0.76f, cy - halfH)
                    lineTo(cx + r * 0.38f, cy)
                    lineTo(cx - r * 0.76f, cy + halfH)
                    close()
                }
                c.drawPath(p, iconPaint)
                c.drawRect(cx + r * 0.76f - barW, cy - halfH, cx + r * 0.76f, cy + halfH, iconPaint)
            }
        }
        return bmp
    }
}
