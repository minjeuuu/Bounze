package com.example.orng.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.graphics.Color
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
 * `WindowManager.LayoutParams.isFitInsetsIgnoringVisibility()` / `setFitInsetsIgnoringVisibility(Boolean)`
 * so full-bleed dialogs in `com.example.orng.ui` compile cleanly and draw edge-to-edge without top crop.
 */
@RequiresApi(Build.VERSION_CODES.R)
internal var WindowManager.LayoutParams.fitInsetsIgnoringVisibility: Boolean
    @RequiresApi(Build.VERSION_CODES.R)
    get() = this.isFitInsetsIgnoringVisibility()
    @RequiresApi(Build.VERSION_CODES.R)
    set(value) {
        this.setFitInsetsIgnoringVisibility(value)
    }

data class WindowEdgeConfig(
    val lightStatusBarIcons: Boolean = true,
    val lightNavigationBarIcons: Boolean = true,
    val clearDimBehind: Boolean = true,
    val keepScreenOn: Boolean = false,
    val hideSystemBars: Boolean = false,
    val backgroundColorArgb: Int = Color.TRANSPARENT
)

data class WindowInsetMetrics(
    val statusBarTopPx: Int = 0,
    val cutoutTopPx: Int = 0,
    val navigationBottomPx: Int = 0,
    val navigationLeftPx: Int = 0,
    val navigationRightPx: Int = 0,
    val imeBottomPx: Int = 0,
    val isLandscape: Boolean = false
) {
    val safeTopPx: Int
        get() = maxOf(statusBarTopPx, cutoutTopPx)

    val safeBottomPx: Int
        get() = maxOf(navigationBottomPx, imeBottomPx)
}

/**
 * Centralized Edge-to-Edge Window & Display Cutout manager for Android 8–16 (API 26–36)
 * guaranteeing zero sudden top crop on Pixel, Samsung One UI, Xiaomi HyperOS, and OxygenOS.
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

        val attrs = w.attributes
        attrs.width = WindowManager.LayoutParams.MATCH_PARENT
        attrs.height = WindowManager.LayoutParams.MATCH_PARENT
        applyCutoutAndInsetPolicy(attrs)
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

    fun readWindowInsetMetrics(context: Context, view: View?): WindowInsetMetrics {
        val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val fallbackStatusPx = resolveSystemDimenPx(context, "status_bar_height")
        val fallbackNavPx = resolveSystemDimenPx(context, "navigation_bar_height")

        val rootInsets = view?.let { ViewCompat.getRootWindowInsets(it) }
            ?: return WindowInsetMetrics(
                statusBarTopPx = fallbackStatusPx,
                cutoutTopPx = 0,
                navigationBottomPx = if (isLandscape) 0 else fallbackNavPx,
                isLandscape = isLandscape
            )

        val status = rootInsets.getInsets(WindowInsetsCompat.Type.statusBars())
        val cutout = rootInsets.getInsets(WindowInsetsCompat.Type.displayCutout())
        val nav = rootInsets.getInsets(WindowInsetsCompat.Type.navigationBars())
        val ime = rootInsets.getInsets(WindowInsetsCompat.Type.ime())

        return WindowInsetMetrics(
            statusBarTopPx = maxOf(status.top, fallbackStatusPx),
            cutoutTopPx = cutout.top,
            navigationBottomPx = nav.bottom,
            navigationLeftPx = nav.left,
            navigationRightPx = nav.right,
            imeBottomPx = ime.bottom,
            isLandscape = isLandscape
        )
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

    fun resolveSystemDimenPx(context: Context, resourceName: String): Int {
        val resId = context.resources.getIdentifier(resourceName, "dimen", "android")
        return if (resId > 0) context.resources.getDimensionPixelSize(resId) else 0
    }

    fun pxToDp(context: Context, px: Int): Float {
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        return px / density
    }
}
