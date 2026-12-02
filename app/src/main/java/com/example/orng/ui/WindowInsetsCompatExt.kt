package com.example.orng.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Bridges Kotlin property syntax `attrs.fitInsetsIgnoringVisibility` to Android API 30+
 * `WindowManager.LayoutParams.isFitInsetsIgnoringVisibility()` / `setFitInsetsIgnoringVisibility(Boolean)`.
 * Annotated strictly on the getter and setter (valid Kotlin targets) so full-bleed dialogs
 * in `com.example.orng.ui` compile cleanly and draw edge-to-edge without top crop.
 */
internal var WindowManager.LayoutParams.fitInsetsIgnoringVisibility: Boolean
    @RequiresApi(Build.VERSION_CODES.R)
    get() = this.isFitInsetsIgnoringVisibility()
    @RequiresApi(Build.VERSION_CODES.R)
    set(value) {
        this.setFitInsetsIgnoringVisibility(value)
    }

enum class BounzeNavigationBarMode {
    GESTURAL,
    TWO_BUTTON,
    THREE_BUTTON,
    UNKNOWN
}

data class WindowEdgeConfig(
    val lightStatusBarIcons: Boolean = true,
    val lightNavigationBarIcons: Boolean = true,
    val clearDimBehind: Boolean = true,
    val keepScreenOn: Boolean = false,
    val hideSystemBars: Boolean = false,
    val allowCutoutExtension: Boolean = true,
    val enforceNavBarContrast: Boolean = false,
    val backgroundColorArgb: Int = Color.TRANSPARENT
)

data class WindowInsetMetrics(
    val statusBarTopPx: Int = 0,
    val cutoutTopPx: Int = 0,
    val cutoutBottomPx: Int = 0,
    val cutoutLeftPx: Int = 0,
    val cutoutRightPx: Int = 0,
    val navigationBottomPx: Int = 0,
    val navigationLeftPx: Int = 0,
    val navigationRightPx: Int = 0,
    val imeBottomPx: Int = 0,
    val isImeVisible: Boolean = false,
    val isLandscape: Boolean = false,
    val boundingCutoutRects: List<Rect> = emptyList()
) {
    val safeTopPx: Int
        get() = maxOf(statusBarTopPx, cutoutTopPx)

    val safeBottomPx: Int
        get() = maxOf(navigationBottomPx, cutoutBottomPx, imeBottomPx)

    val safeLeftPx: Int
        get() = maxOf(navigationLeftPx, cutoutLeftPx)

    val safeRightPx: Int
        get() = maxOf(navigationRightPx, cutoutRightPx)

    val hasDisplayCutout: Boolean
        get() = cutoutTopPx > 0 || cutoutLeftPx > 0 || cutoutRightPx > 0 || boundingCutoutRects.isNotEmpty()
}

/**
 * Centralized Edge-to-Edge Window, Display Cutout, Keyboard, and System Bar manager
 * for Android 8–16 (API 26–36) ensuring zero top crop across OEM skins (Pixel, Samsung One UI,
 * Xiaomi HyperOS, OxygenOS, and ColorOS).
 */
object BounzeWindowCompat {

    fun findHostActivity(context: Context?): Activity? {
        var cur = context
        while (cur is ContextWrapper) {
            if (cur is Activity) return cur
            cur = cur.baseContext
        }
        return null
    }

    /**
     * Configures an Activity or Dialog [Window] to extend edge-to-edge behind status bar,
     * display cutouts/punch-holes, and gesture navigation bars with zero unintended inset cropping.
     */
    fun applyFullBleedDialogWindow(
        window: Window?,
        anchorView: View,
        config: WindowEdgeConfig = WindowEdgeConfig()
    ) {
        val w = window ?: return
        WindowCompat.setDecorFitsSystemWindows(w, false)
        w.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT
        )
        w.setGravity(Gravity.FILL)
        w.setBackgroundDrawable(ColorDrawable(config.backgroundColorArgb))
        w.decorView.setPadding(0, 0, 0, 0)

        if (config.clearDimBehind) {
            w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            w.setDimAmount(0f)
        }
        w.addFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
        )
        if (config.keepScreenOn) {
            w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            w.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        @Suppress("DEPRECATION")
        w.statusBarColor = Color.TRANSPARENT
        @Suppress("DEPRECATION")
        w.navigationBarColor = Color.TRANSPARENT

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            w.isStatusBarContrastEnforced = false
            w.isNavigationBarContrastEnforced = config.enforceNavBarContrast
        }

        val attrs = w.attributes
        attrs.width = WindowManager.LayoutParams.MATCH_PARENT
        attrs.height = WindowManager.LayoutParams.MATCH_PARENT
        if (config.allowCutoutExtension) {
            applyCutoutAndInsetPolicy(attrs)
        }
        w.attributes = attrs

        val controller = WindowCompat.getInsetsController(w, anchorView)
        controller.isAppearanceLightStatusBars = config.lightStatusBarIcons
        controller.isAppearanceLightNavigationBars = config.lightNavigationBarIcons
        if (config.hideSystemBars) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    /**
     * Applies Android 11+ (`fitInsetsTypes = 0`, `fitInsetsIgnoringVisibility = true`,
     * `LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS`) and Android 9–10 (`SHORT_EDGES`) cutout policies.
     */
    fun applyCutoutAndInsetPolicy(attrs: WindowManager.LayoutParams) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            attrs.fitInsetsTypes = 0
            attrs.fitInsetsIgnoringVisibility = true
            attrs.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            attrs.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    /**
     * Configures the host Activity's main window for clean edge-to-edge rendering with
     * automatic light/dark status & navigation bar icon polarity.
     */
    fun applyEdgeToEdgeActivityWindow(
        activity: Activity?,
        isDarkTheme: Boolean,
        keepScreenOn: Boolean = false
    ) {
        val act = activity ?: return
        val w = act.window
        WindowCompat.setDecorFitsSystemWindows(w, false)
        @Suppress("DEPRECATION")
        w.statusBarColor = Color.TRANSPARENT
        @Suppress("DEPRECATION")
        w.navigationBarColor = Color.TRANSPARENT

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            w.isStatusBarContrastEnforced = false
            w.isNavigationBarContrastEnforced = false
        }
        if (keepScreenOn) {
            w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            w.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        val attrs = w.attributes
        applyCutoutAndInsetPolicy(attrs)
        w.attributes = attrs

        val lightIcons = !isDarkTheme
        setSystemBarsLightAppearance(w, w.decorView, lightStatusIcons = lightIcons, lightNavIcons = lightIcons)
    }

    /**
     * Computes exact safe-area inset metrics combining live [WindowInsetsCompat], display cutout
     * bounding rectangles, IME keyboard visibility, and Android system resource fallbacks.
     */
    fun readWindowInsetMetrics(context: Context, view: View?): WindowInsetMetrics {
        val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val fallbackStatusPx = resolveSystemDimenPx(context, "status_bar_height")
        val fallbackNavPx = resolveSystemDimenPx(context, "navigation_bar_height")

        val rootInsets = view?.let { ViewCompat.getRootWindowInsets(it) }
            ?: return WindowInsetMetrics(
                statusBarTopPx = fallbackStatusPx,
                navigationBottomPx = if (isLandscape) 0 else fallbackNavPx,
                isLandscape = isLandscape
            )

        val status = rootInsets.getInsets(WindowInsetsCompat.Type.statusBars())
        val cutout = rootInsets.getInsets(WindowInsetsCompat.Type.displayCutout())
        val nav = rootInsets.getInsets(WindowInsetsCompat.Type.navigationBars())
        val ime = rootInsets.getInsets(WindowInsetsCompat.Type.ime())
        val imeVisible = rootInsets.isVisible(WindowInsetsCompat.Type.ime())
        val rects = rootInsets.displayCutout?.boundingRects.orEmpty()

        return WindowInsetMetrics(
            statusBarTopPx = maxOf(status.top, fallbackStatusPx),
            cutoutTopPx = cutout.top,
            cutoutBottomPx = cutout.bottom,
            cutoutLeftPx = cutout.left,
            cutoutRightPx = cutout.right,
            navigationBottomPx = nav.bottom,
            navigationLeftPx = nav.left,
            navigationRightPx = nav.right,
            imeBottomPx = ime.bottom,
            isImeVisible = imeVisible,
            isLandscape = isLandscape,
            boundingCutoutRects = rects
        )
    }

    /**
     * Detects whether the user's device uses Gestural, 2-button, or classic 3-button navigation.
     */
    fun detectNavigationBarMode(context: Context): BounzeNavigationBarMode {
        val resId = context.resources.getIdentifier("config_navBarInteractionMode", "integer", "android")
        if (resId <= 0) return BounzeNavigationBarMode.UNKNOWN
        return when (runCatching { context.resources.getInteger(resId) }.getOrDefault(-1)) {
            2 -> BounzeNavigationBarMode.GESTURAL
            1 -> BounzeNavigationBarMode.TWO_BUTTON
            0 -> BounzeNavigationBarMode.THREE_BUTTON
            else -> BounzeNavigationBarMode.UNKNOWN
        }
    }

    /**
     * Determines whether status bar icons should be dark (`true`) or white (`false`)
     * based on the perceived WCAG luminance of the header background ARGB color.
     */
    fun shouldUseLightStatusBarIcons(headerBackgroundArgb: Int): Boolean {
        val r = Color.red(headerBackgroundArgb) / 255.0
        val g = Color.green(headerBackgroundArgb) / 255.0
        val b = Color.blue(headerBackgroundArgb) / 255.0
        val luma = 0.2126 * r + 0.7152 * g + 0.0722 * b
        return luma >= 0.48
    }

    fun setSystemBarsLightAppearance(
        window: Window?,
        anchorView: View,
        lightStatusIcons: Boolean,
        lightNavIcons: Boolean = lightStatusIcons
    ) {
        val w = window ?: return
        val controller = WindowCompat.getInsetsController(w, anchorView)
        controller.isAppearanceLightStatusBars = lightStatusIcons
        controller.isAppearanceLightNavigationBars = lightNavIcons
    }

    fun setImmersiveBarsVisibility(
        window: Window?,
        anchorView: View,
        hideBars: Boolean
    ) {
        val w = window ?: return
        val controller = WindowCompat.getInsetsController(w, anchorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hideBars) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    fun requestKeyboardVisibility(
        window: Window?,
        anchorView: View,
        show: Boolean
    ) {
        val w = window ?: return
        val controller = WindowCompat.getInsetsController(w, anchorView)
        if (show) {
            controller.show(WindowInsetsCompat.Type.ime())
        } else {
            controller.hide(WindowInsetsCompat.Type.ime())
        }
    }

    fun resolveSystemDimenPx(context: Context, resourceName: String): Int {
        val resId = context.resources.getIdentifier(resourceName, "dimen", "android")
        return if (resId > 0) context.resources.getDimensionPixelSize(resId) else 0
    }

    fun pxToDp(context: Context, px: Int): Float {
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        return px / density
    }

    fun dpToPx(context: Context, dp: Float): Int {
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        return (dp * density).toInt()
    }
}
