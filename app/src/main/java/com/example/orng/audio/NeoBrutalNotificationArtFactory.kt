package com.example.orng.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.widget.RemoteViews
import com.example.R
import java.util.LinkedHashMap
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Complete catalog of 10 Neo-Brutalist notification seekbar styles.
 * All original 4 enum names (`RULER_ACID`, `HAZARD_STRIPE`, `SEGMENTED_BLOCKS`, `STEPPED_WAVE`)
 * are preserved for 100% call-site compatibility.
 */
enum class NotifBrutalSeekbarStyle(
    val id: String,
    val displayName: String,
    val description: String
) {
    RULER_ACID(
        id = "ruler_acid",
        displayName = "Millimeter Acid Ruler",
        description = "Precision architectural tick marks with high-contrast Acid Lime fill and gold thumb"
    ),
    HAZARD_STRIPE(
        id = "hazard_stripe",
        displayName = "Industrial Hazard Stripe",
        description = "Diagonal 45-degree caution stripes inside the active progress trough"
    ),
    SEGMENTED_BLOCKS(
        id = "segmented_blocks",
        displayName = "Segmented LED Blocks",
        description = "24 discrete hard-outlined mechanical blocks with highlighted playhead cell"
    ),
    STEPPED_WAVE(
        id = "stepped_wave",
        displayName = "Stepped Waveform Bars",
        description = "Audio-envelope silhouette bars with crisp center-aligned amplitude steps"
    ),
    ANALOG_VU_RAIL(
        id = "analog_vu_rail",
        displayName = "Analog VU Meter Rail",
        description = "Green-to-gold-to-red studio console metering gradient with peak tick markers"
    ),
    CASSETTE_TAPE_TRACK(
        id = "cassette_tape_track",
        displayName = "Cassette Magnetic Tape",
        description = "Dual-hub sprockets flanking a magnetic ribbon progress gauge"
    ),
    DOT_MATRIX_LED(
        id = "dot_matrix_led",
        displayName = "Dot-Matrix TE LED Rack",
        description = "2-row industrial Teenage Engineering dot-matrix progress indicators"
    ),
    SWISS_GRID_TICKER(
        id = "swiss_grid_ticker",
        displayName = "Swiss Grid Blueprint",
        description = "Clean Swiss international grid subdivisions with solid vermilion playhead"
    ),
    VINYL_GROOVE_BAR(
        id = "vinyl_groove_bar",
        displayName = "Vinyl Groove Track",
        description = "Concentric micro-groove parallel tracks with tonearm stylus marker"
    ),
    BRUTAL_SAW_WAVE(
        id = "brutal_saw_wave",
        displayName = "Brutalist Sawtooth Wave",
        description = "High-voltage jagged synthesizer sawtooth ribbon across the played span"
    );

    companion object {
        fun byId(id: String?): NotifBrutalSeekbarStyle {
            if (id.isNullOrBlank()) return RULER_ACID
            return entries.firstOrNull {
                it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true)
            } ?: RULER_ACID
        }

        fun next(current: NotifBrutalSeekbarStyle): NotifBrutalSeekbarStyle {
            val all = entries
            return all[(all.indexOf(current) + 1) % all.size]
        }
    }
}

/**
 * Tactile Neo-Brutalist color tokens applied strictly to notification buttons and seekbar
 * without altering the device's native Now Playing notification background or text appearance.
 */
data class NotifBrutalPalette(
    val ink: Int = 0xFF111111.toInt(),
    val trackDark: Int = 0xFF161820.toInt(),
    val trackMid: Int = 0xFF282B3A.toInt(),
    val fillAcid: Int = 0xFFCCFF00.toInt(),
    val bufferCyan: Int = 0xFF7CD4FF.toInt(),
    val thumbGold: Int = 0xFFFFD84D.toInt(),
    val secondaryKeycap: Int = 0xFFFFFBF0.toInt(),
    val playKeycap: Int = 0xFFCCFF00.toInt(),
    val pauseKeycap: Int = 0xFFFFD84D.toInt(),
    val activeToggleKeycap: Int = 0xFF7CD4FF.toInt(),
    val dangerRed: Int = 0xFFFF4D6D.toInt(),
    val rulerLightTick: Int = 0xFFFFFBF0.toInt()
) {
    companion object {
        fun acidLime() = NotifBrutalPalette()

        fun bubblegumPop() = NotifBrutalPalette(
            fillAcid = 0xFFFF9DE2.toInt(),
            bufferCyan = 0xFFC7B8FF.toInt(),
            thumbGold = 0xFFCCFF00.toInt(),
            playKeycap = 0xFFFF9DE2.toInt(),
            pauseKeycap = 0xFFCCFF00.toInt(),
            activeToggleKeycap = 0xFFC7B8FF.toInt()
        )

        fun electricCyan() = NotifBrutalPalette(
            fillAcid = 0xFF7CD4FF.toInt(),
            bufferCyan = 0xFFCCFF00.toInt(),
            thumbGold = 0xFFFFD84D.toInt(),
            playKeycap = 0xFF7CD4FF.toInt(),
            pauseKeycap = 0xFFFFD84D.toInt(),
            activeToggleKeycap = 0xFFCCFF00.toInt()
        )

        fun obsidianStudio() = NotifBrutalPalette(
            ink = 0xFF0A0B0F.toInt(),
            trackDark = 0xFF12141C.toInt(),
            trackMid = 0xFF242838.toInt(),
            fillAcid = 0xFFCCFF00.toInt(),
            bufferCyan = 0xFF7CD4FF.toInt(),
            thumbGold = 0xFFFF9DE2.toInt(),
            secondaryKeycap = 0xFFE8ECF4.toInt(),
            playKeycap = 0xFFCCFF00.toInt(),
            pauseKeycap = 0xFFFF9DE2.toInt()
        )

        fun posterGold() = NotifBrutalPalette(
            fillAcid = 0xFFFFD84D.toInt(),
            bufferCyan = 0xFFFF9F68.toInt(),
            thumbGold = 0xFFFF4D6D.toInt(),
            playKeycap = 0xFFFFD84D.toInt(),
            pauseKeycap = 0xFFFF9F68.toInt()
        )

        fun matchaCream() = NotifBrutalPalette(
            fillAcid = 0xFFB7F0B1.toInt(),
            bufferCyan = 0xFF7CD4FF.toInt(),
            thumbGold = 0xFFFFD84D.toInt(),
            playKeycap = 0xFFB7F0B1.toInt(),
            pauseKeycap = 0xFFFFD84D.toInt()
        )

        fun lavenderDream() = NotifBrutalPalette(
            fillAcid = 0xFFC7B8FF.toInt(),
            bufferCyan = 0xFFFF9DE2.toInt(),
            thumbGold = 0xFFCCFF00.toInt(),
            playKeycap = 0xFFC7B8FF.toInt(),
            pauseKeycap = 0xFFCCFF00.toInt()
        )

        fun sunsetCoral() = NotifBrutalPalette(
            fillAcid = 0xFFFF785A.toInt(),
            bufferCyan = 0xFFFFD84D.toInt(),
            thumbGold = 0xFFCCFF00.toInt(),
            playKeycap = 0xFFFF785A.toInt(),
            pauseKeycap = 0xFFFFD84D.toInt()
        )

        fun cyberMatrix() = NotifBrutalPalette(
            trackDark = 0xFF0B1410.toInt(),
            trackMid = 0xFF1A2F26.toInt(),
            fillAcid = 0xFF00FF85.toInt(),
            bufferCyan = 0xFF00E5FF.toInt(),
            thumbGold = 0xFFCCFF00.toInt(),
            secondaryKeycap = 0xFFE6FFF2.toInt(),
            playKeycap = 0xFF00FF85.toInt(),
            pauseKeycap = 0xFF00E5FF.toInt()
        )

        fun cherrySoda() = NotifBrutalPalette(
            fillAcid = 0xFFFF4D6D.toInt(),
            bufferCyan = 0xFFFF9DE2.toInt(),
            thumbGold = 0xFFFFD84D.toInt(),
            playKeycap = 0xFFFF4D6D.toInt(),
            pauseKeycap = 0xFFFFD84D.toInt()
        )

        fun swissEditorial() = NotifBrutalPalette(
            trackDark = 0xFF18181D.toInt(),
            fillAcid = 0xFFFF3B30.toInt(),
            bufferCyan = 0xFFFFD84D.toInt(),
            thumbGold = 0xFFFFFBF0.toInt(),
            secondaryKeycap = 0xFFFFFBF0.toInt(),
            playKeycap = 0xFFFF3B30.toInt(),
            pauseKeycap = 0xFFFFD84D.toInt()
        )

        fun fromThemeId(themeId: String?): NotifBrutalPalette {
            val low = themeId.orEmpty().lowercase(Locale.US)
            return when {
                low.contains("pink") || low.contains("bubble") || low.contains("sakura") -> bubblegumPop()
                low.contains("cyan") || low.contains("ocean") || low.contains("aqua") -> electricCyan()
                low.contains("dark") || low.contains("obsidian") || low.contains("midnight") -> obsidianStudio()
                low.contains("gold") || low.contains("butter") || low.contains("sun") -> posterGold()
                low.contains("matcha") || low.contains("mint") || low.contains("sage") -> matchaCream()
                low.contains("lavender") || low.contains("lilac") || low.contains("violet") -> lavenderDream()
                low.contains("coral") || low.contains("peach") || low.contains("sunset") -> sunsetCoral()
                low.contains("cyber") || low.contains("matrix") || low.contains("terminal") -> cyberMatrix()
                low.contains("cherry") || low.contains("berry") || low.contains("rose") -> cherrySoda()
                low.contains("swiss") || low.contains("poster") || low.contains("zine") -> swissEditorial()
                else -> acidLime()
            }
        }
    }
}

/**
 * Optional configuration controlling geometry, shadow crispness, waveform peaks,
 * and live playback animation phase for Neo-Brutalist notification controls.
 */
data class NotifBrutalRenderOptions(
    val seekbarStyle: NotifBrutalSeekbarStyle = NotifBrutalSeekbarStyle.RULER_ACID,
    val palette: NotifBrutalPalette = NotifBrutalPalette(),
    val widthPx: Int = 720,
    val heightPx: Int = 44,
    val isLiveStream: Boolean = false,
    val isPlaying: Boolean = false,
    val animationPhase: Float = 0f,
    val waveformPeaks: FloatArray? = null,
    val abLoopStartFrac: Float? = null,
    val abLoopEndFrac: Float? = null,
    val showPlayheadThumb: Boolean = true,
    val renderButtonsAsBitmaps: Boolean = false
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is NotifBrutalRenderOptions) return false
        return seekbarStyle == other.seekbarStyle &&
            palette == other.palette &&
            widthPx == other.widthPx &&
            heightPx == other.heightPx &&
            isLiveStream == other.isLiveStream &&
            isPlaying == other.isPlaying &&
            animationPhase == other.animationPhase &&
            (waveformPeaks contentEquals other.waveformPeaks) &&
            abLoopStartFrac == other.abLoopStartFrac &&
            abLoopEndFrac == other.abLoopEndFrac &&
            showPlayheadThumb == other.showPlayheadThumb &&
            renderButtonsAsBitmaps == other.renderButtonsAsBitmaps
    }

    override fun hashCode(): Int {
        var result = seekbarStyle.hashCode()
        result = 31 * result + palette.hashCode()
        result = 31 * result + widthPx
        result = 31 * result + heightPx
        result = 31 * result + isLiveStream.hashCode()
        result = 31 * result + isPlaying.hashCode()
        result = 31 * result + animationPhase.hashCode()
        result = 31 * result + (waveformPeaks?.contentHashCode() ?: 0)
        result = 31 * result + (abLoopStartFrac?.hashCode() ?: 0)
        result = 31 * result + (abLoopEndFrac?.hashCode() ?: 0)
        result = 31 * result + showPlayheadThumb.hashCode()
        result = 31 * result + renderButtonsAsBitmaps.hashCode()
        return result
    }
}

/**
 * High-DPI Neo-Brutalist Notification Controls & Seekbar Renderer for Android RemoteViews.
 * Intentionally leaves the device's original Now Playing notification background, card chrome,
 * and system Light/Dark title typography untouched—styling strictly the transport buttons and seekbar.
 */
object NeoBrutalNotificationArtFactory {

    private const val BUTTON_CACHE_MAX = 24

    private val buttonCacheLock = Any()
    private val buttonBitmapCache = object : LinkedHashMap<String, Bitmap>(BUTTON_CACHE_MAX + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean {
            return size > BUTTON_CACHE_MAX
        }
    }

    /**
     * Clears cached button bitmaps (e.g., when switching themes or releasing service resources).
     */
    fun clearButtonCache() {
        synchronized(buttonCacheLock) {
            buttonBitmapCache.clear()
        }
    }

    private fun toSafeSoftwareBitmap(src: Bitmap): Bitmap? {
        if (src.isRecycled || src.width < 1 || src.height < 1) return null
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
            src.config == Bitmap.Config.HARDWARE
        ) {
            runCatching { src.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()
        } else {
            src
        }
    }

    private fun computeRelativeLuminance(argb: Int): Double {
        fun lin(c: Int): Double {
            val s = c / 255.0
            return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * lin(Color.red(argb)) + 0.7152 * lin(Color.green(argb)) + 0.0722 * lin(Color.blue(argb))
    }

    private fun ensureReadableIconColor(bgArgb: Int, preferredInk: Int): Int {
        val bgLum = computeRelativeLuminance(bgArgb)
        val inkLum = computeRelativeLuminance(preferredInk)
        val hi = max(bgLum, inkLum)
        val lo = min(bgLum, inkLum)
        val ratio = (hi + 0.05) / (lo + 0.05)
        if (ratio >= 4.5) return preferredInk
        val whiteRatio = (max(bgLum, 1.0) + 0.05) / (min(bgLum, 1.0) + 0.05)
        val blackRatio = (max(bgLum, 0.0) + 0.05) / (min(bgLum, 0.0) + 0.05)
        return if (whiteRatio >= blackRatio) Color.WHITE else Color.rgb(17, 17, 17)
    }

    /**
     * Extracts a vivid, readable Neo-Brutalist button & seekbar palette directly from the
     * currently playing album artwork so buttons harmonize with the track without losing punch.
     */
    fun extractPaletteFromArtwork(
        artwork: Bitmap?,
        fallback: NotifBrutalPalette = NotifBrutalPalette()
    ): NotifBrutalPalette {
        if (artwork == null || artwork.isRecycled || artwork.width < 4 || artwork.height < 4) {
            return fallback
        }
        val softSrc = toSafeSoftwareBitmap(artwork) ?: return fallback
        val createdSoftCopy = softSrc !== artwork
        val sample = runCatching { Bitmap.createScaledBitmap(softSrc, 16, 16, true) }.getOrNull()
            ?: run {
                if (createdSoftCopy && !softSrc.isRecycled) softSrc.recycle()
                return fallback
            }
        val createdSample = sample !== softSrc

        var primaryColor = fallback.fillAcid
        var secondaryColor = fallback.bufferCyan
        var bestPrimaryScore = -1f
        var bestSecondaryScore = -1f
        val hsv = FloatArray(3)
        val primaryHsv = FloatArray(3)
        Color.colorToHSV(fallback.fillAcid, primaryHsv)

        runCatching {
            for (y in 0 until sample.height) {
                for (x in 0 until sample.width) {
                    val px = sample.getPixel(x, y)
                    if (Color.alpha(px) < 180) continue
                    Color.colorToHSV(px, hsv)
                    val sat = hsv[1]
                    val lum = hsv[2]
                    // Prefer bright, saturated Neo-Brutal ink-friendly swatches (black glyphs sit on top)
                    val score = sat * 1.6f + lum * 0.9f - abs(lum - 0.82f) * 1.4f
                    if (lum >= 0.56f && sat >= 0.30f && score > bestPrimaryScore) {
                        bestPrimaryScore = score
                        primaryColor = Color.HSVToColor(floatArrayOf(hsv[0], sat.coerceIn(0.55f, 0.96f), lum.coerceIn(0.76f, 0.98f)))
                        Color.colorToHSV(primaryColor, primaryHsv)
                    }
                }
            }

            for (y in 0 until sample.height) {
                for (x in 0 until sample.width) {
                    val px = sample.getPixel(x, y)
                    if (Color.alpha(px) < 180) continue
                    Color.colorToHSV(px, hsv)
                    val hueDiff = min(abs(hsv[0] - primaryHsv[0]), 360f - abs(hsv[0] - primaryHsv[0]))
                    if (hueDiff < 45f) continue
                    val score = hsv[1] * 1.4f + hsv[2] * 0.7f
                    if (hsv[2] >= 0.55f && score > bestSecondaryScore) {
                        bestSecondaryScore = score
                        secondaryColor = Color.HSVToColor(floatArrayOf(hsv[0], hsv[1].coerceIn(0.45f, 0.92f), hsv[2].coerceIn(0.74f, 0.96f)))
                    }
                }
            }
        }

        if (createdSample && !sample.isRecycled) sample.recycle()
        if (createdSoftCopy && !softSrc.isRecycled) softSrc.recycle()
        return fallback.copy(
            fillAcid = primaryColor,
            bufferCyan = secondaryColor,
            playKeycap = primaryColor,
            pauseKeycap = if (bestSecondaryScore > 0f) secondaryColor else fallback.pauseKeycap
        )
    }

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
        bindNeoBrutalControlsAdvanced(
            context = context,
            views = views,
            isPlaying = isPlaying,
            progressFraction = progressFraction,
            bufferedFraction = bufferedFraction,
            options = NotifBrutalRenderOptions(
                seekbarStyle = seekbarStyle,
                palette = palette,
                isPlaying = isPlaying,
                renderButtonsAsBitmaps = renderButtonsAsBitmaps
            )
        )
    }

    /**
     * Full-featured binder supporting A-B loop brackets, real audio waveform peaks,
     * live-radio indicator bars, and cached high-DPI bitmap keycaps.
     */
    fun bindNeoBrutalControlsAdvanced(
        context: Context,
        views: RemoteViews,
        isPlaying: Boolean,
        progressFraction: Float,
        bufferedFraction: Float = progressFraction,
        options: NotifBrutalRenderOptions = NotifBrutalRenderOptions()
    ) {
        val pal = options.palette
        if (options.renderButtonsAsBitmaps) {
            views.setImageViewBitmap(
                R.id.notif_prev,
                getCachedTransportButtonBitmap(context, kind = "PREV", sizeDp = 38f, palette = pal)
            )
            views.setImageViewBitmap(
                R.id.notif_play_pause,
                getCachedTransportButtonBitmap(
                    context = context,
                    kind = if (isPlaying) "PAUSE" else "PLAY",
                    sizeDp = 46f,
                    palette = pal
                )
            )
            views.setImageViewBitmap(
                R.id.notif_next,
                getCachedTransportButtonBitmap(context, kind = "NEXT", sizeDp = 38f, palette = pal)
            )
        } else {
            views.setImageViewResource(R.id.notif_prev, R.drawable.ic_notif_brutal_prev)
            views.setImageViewResource(
                R.id.notif_play_pause,
                if (isPlaying) R.drawable.ic_notif_brutal_pause else R.drawable.ic_notif_brutal_play
            )
            views.setImageViewResource(R.id.notif_next, R.drawable.ic_notif_brutal_next)
        }

        val barBitmap = renderNeoBrutalSeekbarBitmapAdvanced(
            progressFraction = progressFraction,
            bufferedFraction = bufferedFraction,
            options = options.copy(isPlaying = isPlaying)
        )
        views.setImageViewBitmap(R.id.notif_progress, barBitmap)
    }

    /**
     * Renders a crisp Neo-Brutalist progress strip designed to sit cleanly inside
     * `R.id.notif_progress` (framed by `bg_notif_brutal_seekbar_frame.xml`).
     * Preserves exact parameter name `style` for full call-site compatibility.
     */
    fun renderNeoBrutalSeekbarBitmap(
        context: Context,
        progressFraction: Float,
        bufferedFraction: Float = progressFraction,
        style: NotifBrutalSeekbarStyle = NotifBrutalSeekbarStyle.RULER_ACID,
        palette: NotifBrutalPalette = NotifBrutalPalette(),
        widthPx: Int = 720,
        heightPx: Int = 44
    ): Bitmap = renderNeoBrutalSeekbarBitmapAdvanced(
        progressFraction = progressFraction,
        bufferedFraction = bufferedFraction,
        options = NotifBrutalRenderOptions(
            seekbarStyle = style,
            palette = palette,
            widthPx = widthPx,
            heightPx = heightPx
        )
    )

    /**
     * Core high-DPI renderer for all 10 Neo-Brutalist seekbar styles, optional A-B loop brackets,
     * real waveform envelopes, and live-broadcast indicator sweeps.
     */
    fun renderNeoBrutalSeekbarBitmapAdvanced(
        progressFraction: Float,
        bufferedFraction: Float = progressFraction,
        options: NotifBrutalRenderOptions = NotifBrutalRenderOptions()
    ): Bitmap {
        val w = options.widthPx.coerceIn(240, 1080)
        val h = options.heightPx.coerceIn(24, 96)
        val bmp = Bitmap.createBitmap((w).coerceAtLeast(1), (h).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val wf = w.toFloat()
        val hf = h.toFloat()
        val pal = options.palette

        val prog = if (options.isLiveStream) 1f else progressFraction.coerceIn(0f, 1f)
        val buf = if (options.isLiveStream) 1f else bufferedFraction.coerceIn(prog, 1f)
        val fillX = (wf * prog).coerceIn(0f, wf)
        val bufX = (wf * buf).coerceIn(fillX, wf)

        // Base dark track trough
        c.drawColor(pal.trackDark)

        // Optional buffered slice (translucent cyan)
        if (!options.isLiveStream && bufX > fillX + 2f) {
            val bufPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = Color.argb(
                    96,
                    Color.red(pal.bufferCyan),
                    Color.green(pal.bufferCyan),
                    Color.blue(pal.bufferCyan)
                )
                this.style = Paint.Style.FILL
            }
            c.drawRect(fillX, 0f, bufX, hf, bufPaint)
        }

        // Optional A-B loop range highlight underneath active fill
        val abStart = options.abLoopStartFrac?.coerceIn(0f, 1f)
        val abEnd = options.abLoopEndFrac?.coerceIn(0f, 1f)
        if (abStart != null && abEnd != null && abEnd > abStart + 0.01f) {
            val abPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = Color.argb(82, 255, 157, 226)
                this.style = Paint.Style.FILL
            }
            c.drawRect(wf * abStart, 0f, wf * abEnd, hf, abPaint)
        }

        when (options.seekbarStyle) {
            NotifBrutalSeekbarStyle.RULER_ACID -> {
                drawRulerAcidSeekbar(c, wf, hf, fillX, pal, options)
            }

            NotifBrutalSeekbarStyle.HAZARD_STRIPE -> {
                drawHazardStripeSeekbar(c, wf, hf, fillX, pal, options)
            }

            NotifBrutalSeekbarStyle.SEGMENTED_BLOCKS -> {
                drawSegmentedBlocksSeekbar(c, wf, hf, prog, pal)
            }

            NotifBrutalSeekbarStyle.STEPPED_WAVE -> {
                drawSteppedWaveSeekbar(c, wf, hf, prog, fillX, pal, options)
            }

            NotifBrutalSeekbarStyle.ANALOG_VU_RAIL -> {
                drawAnalogVuRailSeekbar(c, wf, hf, fillX, pal, options)
            }

            NotifBrutalSeekbarStyle.CASSETTE_TAPE_TRACK -> {
                drawCassetteTapeSeekbar(c, wf, hf, prog, fillX, pal, options)
            }

            NotifBrutalSeekbarStyle.DOT_MATRIX_LED -> {
                drawDotMatrixLedSeekbar(c, wf, hf, prog, pal)
            }

            NotifBrutalSeekbarStyle.SWISS_GRID_TICKER -> {
                drawSwissGridSeekbar(c, wf, hf, fillX, pal, options)
            }

            NotifBrutalSeekbarStyle.VINYL_GROOVE_BAR -> {
                drawVinylGrooveSeekbar(c, wf, hf, fillX, pal, options)
            }

            NotifBrutalSeekbarStyle.BRUTAL_SAW_WAVE -> {
                drawBrutalSawWaveSeekbar(c, wf, hf, fillX, pal, options)
            }
        }

        // Draw crisp vertical A-B loop marker pins on top if an A-B loop is set
        if (abStart != null) {
            val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = 0xFFFF9DE2.toInt()
                this.strokeWidth = 5f
                this.style = Paint.Style.STROKE
            }
            c.drawLine(wf * abStart, 0f, wf * abStart, hf, pinPaint)
            if (abEnd != null && abEnd > abStart) {
                c.drawLine(wf * abEnd, 0f, wf * abEnd, hf, pinPaint)
            }
        }

        return bmp
    }

    private fun drawRulerAcidSeekbar(
        c: Canvas,
        wf: Float,
        hf: Float,
        fillX: Float,
        pal: NotifBrutalPalette,
        options: NotifBrutalRenderOptions
    ) {
        if (fillX > 1f) {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = if (options.isLiveStream) pal.dangerRed else pal.fillAcid
                this.style = Paint.Style.FILL
            }
            c.drawRect(0f, 0f, fillX, hf, fillPaint)
        }

        val ticks = 36
        val step = wf / ticks
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.strokeCap = Paint.Cap.SQUARE
            this.style = Paint.Style.STROKE
        }
        for (i in 1 until ticks) {
            val tx = i * step
            val major = i % 4 == 0
            val isInsideFill = tx <= fillX
            tickPaint.color = if (isInsideFill) {
                if (major) pal.ink else Color.argb(145, 17, 17, 17)
            } else {
                if (major) {
                    Color.argb(175, Color.red(pal.rulerLightTick), Color.green(pal.rulerLightTick), Color.blue(pal.rulerLightTick))
                } else {
                    Color.argb(80, Color.red(pal.rulerLightTick), Color.green(pal.rulerLightTick), Color.blue(pal.rulerLightTick))
                }
            }
            tickPaint.strokeWidth = if (major) 3.4f else 1.8f
            val tickH = if (major) hf * 0.56f else hf * 0.30f
            c.drawLine(tx, hf - tickH, tx, hf, tickPaint)
        }

        if (options.showPlayheadThumb && !options.isLiveStream) {
            drawPlayheadThumbBlock(c, wf, hf, fillX, pal)
        }
    }

    private fun drawHazardStripeSeekbar(
        c: Canvas,
        wf: Float,
        hf: Float,
        fillX: Float,
        pal: NotifBrutalPalette,
        options: NotifBrutalRenderOptions
    ) {
        if (fillX > 1f) {
            c.save()
            c.clipRect(0f, 0f, fillX, hf)
            c.drawRect(
                0f,
                0f,
                fillX,
                hf,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = pal.fillAcid
                    this.style = Paint.Style.FILL
                }
            )
            val stripeW = hf * 0.62f
            val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = pal.ink
                this.style = Paint.Style.FILL
            }
            val phaseShift = (options.animationPhase * stripeW * 2.2f) % (stripeW * 2.2f)
            var x = -hf - stripeW * 2.2f + phaseShift
            while (x < fillX + hf) {
                val p = Path().apply {
                    moveTo(x, hf)
                    lineTo(x + stripeW, hf)
                    lineTo(x + stripeW + hf * 0.72f, 0f)
                    lineTo(x + hf * 0.72f, 0f)
                    close()
                }
                c.drawPath(p, stripePaint)
                x += stripeW * 2.2f
            }
            c.restore()
        }
        if (options.showPlayheadThumb && !options.isLiveStream) {
            drawPlayheadThumbBlock(c, wf, hf, fillX, pal)
        }
    }

    private fun drawSegmentedBlocksSeekbar(
        c: Canvas,
        wf: Float,
        hf: Float,
        prog: Float,
        pal: NotifBrutalPalette
    ) {
        val blocks = 24
        val gap = 6f
        val padY = 5f
        val bw = ((wf - gap * (blocks + 1)) / blocks).coerceAtLeast(4f)
        val litCount = (prog * blocks).roundToInt().coerceIn(0, blocks)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = pal.ink
            this.style = Paint.Style.STROKE
            this.strokeWidth = 2.6f
        }

        for (i in 0 until blocks) {
            val left = gap + i * (bw + gap)
            val rect = RectF(left, padY, left + bw, hf - padY)
            fillPaint.color = when {
                i == litCount - 1 && litCount > 0 -> pal.thumbGold
                i < litCount -> pal.fillAcid
                else -> pal.trackMid
            }
            c.drawRoundRect(rect, 4f, 4f, fillPaint)
            c.drawRoundRect(rect, 4f, 4f, strokePaint)
        }
    }

    private fun drawSteppedWaveSeekbar(
        c: Canvas,
        wf: Float,
        hf: Float,
        prog: Float,
        fillX: Float,
        pal: NotifBrutalPalette,
        options: NotifBrutalRenderOptions
    ) {
        val peaks = options.waveformPeaks
        val bars = 36
        val gap = 4f
        val bw = ((wf - gap * (bars + 1)) / bars).coerceAtLeast(3f)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.FILL
        }

        for (i in 0 until bars) {
            val frac = i.toFloat() / (bars - 1).coerceAtLeast(1)
            val rawAmp = if (peaks != null && peaks.isNotEmpty()) {
                val pIdx = (frac * (peaks.size - 1)).roundToInt().coerceIn(0, peaks.lastIndex)
                peaks[pIdx].coerceIn(0.20f, 0.96f)
            } else {
                0.32f + 0.58f * abs(sin(i * 0.68f + PI.toFloat() * 0.25f)).toFloat()
            }
            val bh = (hf - 6f) * rawAmp
            val left = gap + i * (bw + gap)
            val top = (hf - bh) * 0.5f
            barPaint.color = if (frac <= prog) pal.fillAcid else pal.trackMid
            c.drawRoundRect(RectF(left, top, left + bw, top + bh), 3f, 3f, barPaint)
        }

        if (options.showPlayheadThumb && !options.isLiveStream) {
            drawPlayheadThumbBlock(c, wf, hf, fillX, pal)
        }
    }

    private fun drawAnalogVuRailSeekbar(
        c: Canvas,
        wf: Float,
        hf: Float,
        fillX: Float,
        pal: NotifBrutalPalette,
        options: NotifBrutalRenderOptions
    ) {
        if (fillX > 1f) {
            val vuGrad = LinearGradient(
                0f,
                0f,
                wf,
                0f,
                intArrayOf(0xFF22C55E.toInt(), pal.fillAcid, pal.thumbGold, pal.dangerRed),
                floatArrayOf(0f, 0.55f, 0.80f, 1f),
                Shader.TileMode.CLAMP
            )
            val vuPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.shader = vuGrad
                this.style = Paint.Style.FILL
            }
            c.drawRect(0f, 4f, fillX, hf - 4f, vuPaint)
        }

        // Studio console dB scale divisions
        val marks = 20
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = pal.ink
            this.style = Paint.Style.STROKE
            this.strokeWidth = 3f
        }
        for (i in 1 until marks) {
            val x = (wf / marks) * i
            c.drawLine(x, 0f, x, hf, divPaint)
        }

        if (options.showPlayheadThumb && !options.isLiveStream) {
            drawPlayheadThumbBlock(c, wf, hf, fillX, pal)
        }
    }

    private fun drawCassetteTapeSeekbar(
        c: Canvas,
        wf: Float,
        hf: Float,
        prog: Float,
        fillX: Float,
        pal: NotifBrutalPalette,
        options: NotifBrutalRenderOptions
    ) {
        val hubR = hf * 0.36f
        val leftCx = hubR + 10f
        val rightCx = wf - hubR - 10f
        val cy = hf * 0.5f
        val railStart = leftCx + hubR + 8f
        val railEnd = rightCx - hubR - 8f
        val railW = (railEnd - railStart).coerceAtLeast(24f)
        val railH = hf * 0.42f

        // Tape track trough
        c.drawRoundRect(
            RectF(railStart, cy - railH * 0.5f, railEnd, cy + railH * 0.5f),
            4f,
            4f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = pal.trackMid
                this.style = Paint.Style.FILL
            }
        )
        // Active tape fill
        c.drawRoundRect(
            RectF(railStart, cy - railH * 0.5f, railStart + railW * prog, cy + railH * 0.5f),
            4f,
            4f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = pal.fillAcid
                this.style = Paint.Style.FILL
            }
        )

        // Left & right spinning sprocket hubs
        val hubFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = pal.thumbGold
            this.style = Paint.Style.FILL
        }
        val hubHole = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = pal.ink
            this.style = Paint.Style.FILL
        }
        val spokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = pal.ink
            this.style = Paint.Style.STROKE
            this.strokeWidth = 2.6f
        }
        val angleDeg = (prog * 720f + options.animationPhase * 360f) % 360f

        listOf(leftCx, rightCx).forEach { hx ->
            c.drawCircle(hx, cy, hubR, hubFill)
            c.drawCircle(hx, cy, hubR * 0.34f, hubHole)
            for (k in 0..2) {
                val rad = ((angleDeg + k * 120f) * PI / 180.0).toFloat()
                c.drawLine(
                    hx + cos(rad) * (hubR * 0.34f),
                    cy + sin(rad) * (hubR * 0.34f),
                    hx + cos(rad) * (hubR * 0.90f),
                    cy + sin(rad) * (hubR * 0.90f),
                    spokePaint
                )
            }
        }
    }

    private fun drawDotMatrixLedSeekbar(
        c: Canvas,
        wf: Float,
        hf: Float,
        prog: Float,
        pal: NotifBrutalPalette
    ) {
        val cols = 34
        val rows = 2
        val padX = 12f
        val padY = 6f
        val stepX = (wf - padX * 2f) / (cols - 1).coerceAtLeast(1)
        val stepY = (hf - padY * 2f) / rows
        val radius = min(stepX * 0.34f, stepY * 0.38f).coerceIn(3f, 8f)
        val litCols = (prog * cols).roundToInt().coerceIn(0, cols)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.FILL
        }

        for (col in 0 until cols) {
            val cx = padX + col * stepX
            dotPaint.color = when {
                col == litCols - 1 && litCols > 0 -> pal.thumbGold
                col < litCols -> pal.fillAcid
                else -> pal.trackMid
            }
            for (row in 0 until rows) {
                val cy = padY + stepY * (row + 0.5f)
                c.drawCircle(cx, cy, radius, dotPaint)
            }
        }
    }

    private fun drawSwissGridSeekbar(
        c: Canvas,
        wf: Float,
        hf: Float,
        fillX: Float,
        pal: NotifBrutalPalette,
        options: NotifBrutalRenderOptions
    ) {
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.argb(65, 255, 251, 240)
            this.style = Paint.Style.STROKE
            this.strokeWidth = 1.6f
        }
        val cell = hf * 0.5f
        var x = cell
        while (x < wf) {
            c.drawLine(x, 0f, x, hf, gridPaint)
            x += cell
        }
        c.drawLine(0f, hf * 0.5f, wf, hf * 0.5f, gridPaint)

        if (fillX > 1f) {
            c.drawRect(
                0f,
                hf * 0.16f,
                fillX,
                hf * 0.84f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = pal.fillAcid
                    this.style = Paint.Style.FILL
                }
            )
        }
        if (options.showPlayheadThumb && !options.isLiveStream) {
            drawPlayheadThumbBlock(c, wf, hf, fillX, pal.copy(thumbGold = pal.dangerRed))
        }
    }

    private fun drawVinylGrooveSeekbar(
        c: Canvas,
        wf: Float,
        hf: Float,
        fillX: Float,
        pal: NotifBrutalPalette,
        options: NotifBrutalRenderOptions
    ) {
        val grooveCount = 4
        val grooveStep = hf / (grooveCount + 1)
        val inactivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = pal.trackMid
            this.style = Paint.Style.STROKE
            this.strokeWidth = 3.2f
            this.strokeCap = Paint.Cap.ROUND
        }
        val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = pal.fillAcid
            this.style = Paint.Style.STROKE
            this.strokeWidth = 3.6f
            this.strokeCap = Paint.Cap.ROUND
        }

        for (i in 1..grooveCount) {
            val y = i * grooveStep
            c.drawLine(6f, y, wf - 6f, y, inactivePaint)
            if (fillX > 8f) {
                c.drawLine(6f, y, min(fillX, wf - 6f), y, activePaint)
            }
        }

        if (options.showPlayheadThumb && !options.isLiveStream) {
            drawPlayheadThumbBlock(c, wf, hf, fillX, pal)
        }
    }

    private fun drawBrutalSawWaveSeekbar(
        c: Canvas,
        wf: Float,
        hf: Float,
        fillX: Float,
        pal: NotifBrutalPalette,
        options: NotifBrutalRenderOptions
    ) {
        val cy = hf * 0.5f
        val baselinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = pal.trackMid
            this.style = Paint.Style.STROKE
            this.strokeWidth = 4f
        }
        c.drawLine(6f, cy, wf - 6f, cy, baselinePaint)

        if (fillX > 8f) {
            val toothW = 24f
            val amp = hf * 0.34f
            val sawPath = Path().apply {
                moveTo(0f, cy)
                var x = 0f
                var up = true
                while (x < fillX) {
                    val nextX = min(x + toothW * 0.5f, fillX)
                    lineTo(nextX, if (up) cy - amp else cy + amp)
                    x += toothW * 0.5f
                    up = !up
                }
            }
            val sawPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = pal.fillAcid
                this.style = Paint.Style.STROKE
                this.strokeWidth = 5.5f
                this.strokeCap = Paint.Cap.SQUARE
                this.strokeJoin = Paint.Join.MITER
            }
            c.drawPath(sawPath, sawPaint)
        }

        if (options.showPlayheadThumb && !options.isLiveStream) {
            drawPlayheadThumbBlock(c, wf, hf, fillX, pal)
        }
    }

    private fun drawPlayheadThumbBlock(
        c: Canvas,
        wf: Float,
        hf: Float,
        fillX: Float,
        pal: NotifBrutalPalette
    ) {
        val thumbW = (hf * 0.58f).coerceIn(18f, 30f)
        val halfThumb = thumbW * 0.5f
        val cx = fillX.coerceIn(halfThumb, (wf - halfThumb).coerceAtLeast(halfThumb))
        val rect = RectF(cx - thumbW * 0.5f, 1.5f, cx + thumbW * 0.5f, hf - 1.5f)

        c.drawRect(
            rect,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = pal.thumbGold
                this.style = Paint.Style.FILL
            }
        )
        c.drawRect(
            rect,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = pal.ink
                this.style = Paint.Style.STROKE
                this.strokeWidth = 4.2f
            }
        )
        c.drawLine(
            cx,
            hf * 0.24f,
            cx,
            hf * 0.76f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = pal.ink
                this.style = Paint.Style.STROKE
                this.strokeWidth = 3f
                this.strokeCap = Paint.Cap.SQUARE
            }
        )
    }

    /**
     * Cached lookup wrapper around [renderTransportButtonBitmap] to avoid allocating new
     * button bitmaps on every 1-second notification tick.
     */
    fun getCachedTransportButtonBitmap(
        context: Context,
        kind: String,
        sizeDp: Float,
        palette: NotifBrutalPalette = NotifBrutalPalette()
    ): Bitmap {
        val densityKey = (context.resources.displayMetrics.density * 10f).roundToInt()
        val key = "$kind|${sizeDp.roundToInt()}|$densityKey|${palette.hashCode()}"
        synchronized(buttonCacheLock) {
            buttonBitmapCache[key]?.let { existing ->
                if (!existing.isRecycled) return existing
            }
        }
        val created = renderTransportButtonBitmap(context, kind, sizeDp, palette)
        synchronized(buttonCacheLock) {
            buttonBitmapCache[key] = created
        }
        return created
    }

    /**
     * Renders a crisp Neo-Brutalist mechanical keycap transport button bitmap with hard offset shadow,
     * heavy black border, and optically centered angular glyph.
     * Supports: `PLAY`, `PAUSE`, `PREV`, `NEXT`, `REW10`, `FWD10`, `SHUFFLE_ON`, `SHUFFLE_OFF`,
     * `REPEAT_OFF`, `REPEAT_ALL`, `REPEAT_ONE`, `FAV_ON`, `FAV_OFF`, `STOP`.
     */
    fun renderTransportButtonBitmap(
        context: Context,
        kind: String,
        sizeDp: Float,
        palette: NotifBrutalPalette = NotifBrutalPalette()
    ): Bitmap {
        val density = context.resources.displayMetrics.density.coerceAtLeast(2f)
        val px = (sizeDp * density).roundToInt().coerceIn(72, 192)
        val bmp = Bitmap.createBitmap((px).coerceAtLeast(1), (px).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val upperKind = kind.uppercase(Locale.US)
        val isPrimary = upperKind == "PLAY" || upperKind == "PAUSE"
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

        val fillCol = when (upperKind) {
            "PLAY" -> palette.playKeycap
            "PAUSE" -> palette.pauseKeycap
            "SHUFFLE_ON", "REPEAT_ALL", "REPEAT_ONE" -> palette.activeToggleKeycap
            "FAV_ON" -> palette.dangerRed
            "STOP" -> palette.dangerRed
            else -> palette.secondaryKeycap
        }

        c.drawRoundRect(
            shadowRect,
            radius,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = palette.ink
                this.style = Paint.Style.FILL
            }
        )
        c.drawRoundRect(
            faceRect,
            radius,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = fillCol
                this.style = Paint.Style.FILL
            }
        )
        c.drawRoundRect(
            faceRect,
            radius,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = palette.ink
                this.style = Paint.Style.STROKE
                this.strokeWidth = strokeW
            }
        )

        val cx = faceRect.centerX()
        val cy = faceRect.centerY()
        val r = min(faceRect.width(), faceRect.height()) * 0.28f
        val iconFillColor = if (upperKind == "FAV_ON" || upperKind == "STOP") {
            ensureReadableIconColor(fillCol, Color.WHITE)
        } else {
            ensureReadableIconColor(fillCol, palette.ink)
        }

        val iconFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = iconFillColor
            this.style = Paint.Style.FILL
        }
        val iconStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = iconFillColor
            this.style = Paint.Style.STROKE
            this.strokeWidth = (r * 0.28f).coerceAtLeast(3.5f)
            this.strokeCap = Paint.Cap.SQUARE
            this.strokeJoin = Paint.Join.MITER
        }

        when (upperKind) {
            "PLAY" -> {
                val p = Path().apply {
                    moveTo(cx - r * 0.42f, cy - r * 0.68f)
                    lineTo(cx + r * 0.72f, cy)
                    lineTo(cx - r * 0.42f, cy + r * 0.68f)
                    close()
                }
                c.drawPath(p, iconFillPaint)
            }

            "PAUSE" -> {
                val barW = r * 0.44f
                val gap = r * 0.24f
                val halfH = r * 0.68f
                c.drawRect(cx - gap * 0.5f - barW, cy - halfH, cx - gap * 0.5f, cy + halfH, iconFillPaint)
                c.drawRect(cx + gap * 0.5f, cy - halfH, cx + gap * 0.5f + barW, cy + halfH, iconFillPaint)
            }

            "STOP" -> {
                val half = r * 0.58f
                c.drawRect(cx - half, cy - half, cx + half, cy + half, iconFillPaint)
            }

            "PREV" -> {
                val barW = r * 0.30f
                val halfH = r * 0.62f
                c.drawRect(cx - r * 0.76f, cy - halfH, cx - r * 0.76f + barW, cy + halfH, iconFillPaint)
                val p = Path().apply {
                    moveTo(cx - r * 0.38f, cy)
                    lineTo(cx + r * 0.76f, cy - halfH)
                    lineTo(cx + r * 0.76f, cy + halfH)
                    close()
                }
                c.drawPath(p, iconFillPaint)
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
                c.drawPath(p, iconFillPaint)
                c.drawRect(cx + r * 0.76f - barW, cy - halfH, cx + r * 0.76f, cy + halfH, iconFillPaint)
            }

            "REW10" -> {
                val arcRect = RectF(cx - r * 0.78f, cy - r * 0.72f, cx + r * 0.78f, cy + r * 0.84f)
                c.drawArc(arcRect, -90f, 270f, false, iconStrokePaint)
                val head = Path().apply {
                    moveTo(cx - r * 0.14f, cy - r * 0.72f)
                    lineTo(cx + r * 0.34f, cy - r * 1.04f)
                    lineTo(cx + r * 0.34f, cy - r * 0.40f)
                    close()
                }
                c.drawPath(head, iconFillPaint)
            }

            "FWD10" -> {
                val arcRect = RectF(cx - r * 0.78f, cy - r * 0.72f, cx + r * 0.78f, cy + r * 0.84f)
                c.drawArc(arcRect, -90f, -270f, false, iconStrokePaint)
                val head = Path().apply {
                    moveTo(cx + r * 0.14f, cy - r * 0.72f)
                    lineTo(cx - r * 0.34f, cy - r * 1.04f)
                    lineTo(cx - r * 0.34f, cy - r * 0.40f)
                    close()
                }
                c.drawPath(head, iconFillPaint)
            }

            "SHUFFLE_ON", "SHUFFLE_OFF" -> {
                c.drawLine(cx - r * 0.72f, cy - r * 0.50f, cx + r * 0.72f, cy + r * 0.50f, iconStrokePaint)
                c.drawLine(cx - r * 0.72f, cy + r * 0.50f, cx + r * 0.72f, cy - r * 0.50f, iconStrokePaint)
            }

            "REPEAT_OFF", "REPEAT_ALL", "REPEAT_ONE" -> {
                c.drawRect(cx - r * 0.72f, cy - r * 0.52f, cx + r * 0.72f, cy + r * 0.52f, iconStrokePaint)
                if (upperKind == "REPEAT_ONE") {
                    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        this.color = iconFillColor
                        this.textSize = r * 0.90f
                        this.textAlign = Paint.Align.CENTER
                        this.isFakeBoldText = true
                        this.style = Paint.Style.FILL
                    }
                    c.drawText("1", cx, cy + r * 0.32f, textPaint)
                }
            }

            "FAV_ON", "FAV_OFF" -> {
                val heart = Path().apply {
                    moveTo(cx, cy + r * 0.68f)
                    cubicTo(cx - r * 1.15f, cy + r * 0.05f, cx - r * 0.88f, cy - r * 0.82f, cx, cy - r * 0.24f)
                    cubicTo(cx + r * 0.88f, cy - r * 0.82f, cx + r * 1.15f, cy + r * 0.05f, cx, cy + r * 0.68f)
                    close()
                }
                c.drawPath(heart, if (upperKind == "FAV_ON") iconFillPaint else iconStrokePaint)
            }
        }
        return bmp
    }

    /**
     * Center-crops album art cleanly into a 1:1 square for `R.id.notif_cover` & MediaStyle
     * largeIcon without distorting 16:9 YouTube thumbnails or crashing on HARDWARE bitmaps.
     */
    fun cropSquareNotificationCover(src: Bitmap, targetPx: Int = 256): Bitmap {
        val safeTarget = targetPx.coerceIn(96, 512)
        val out = Bitmap.createBitmap((safeTarget).coerceAtLeast(1), (safeTarget).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val softSrc = toSafeSoftwareBitmap(src) ?: return out
        val createdCopy = softSrc !== src
        val sw = softSrc.width.coerceAtLeast(1)
        val sh = softSrc.height.coerceAtLeast(1)
        val side = min(sw, sh)
        val left = (sw - side) / 2
        val top = (sh - side) / 2
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        runCatching {
            canvas.drawBitmap(
                softSrc,
                Rect(left, top, left + side, top + side),
                Rect(0, 0, safeTarget, safeTarget),
                paint
            )
        }
        if (createdCopy && !softSrc.isRecycled) softSrc.recycle()
        return out
    }
}
