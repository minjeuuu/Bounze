package com.example.orng.online

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.util.Rational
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
 * Annotated strictly on the getter and setter (valid Kotlin targets) so fullscreen video dialogs
 * in `com.example.orng.online` compile cleanly and draw edge-to-edge behind cutouts.
 */
internal var WindowManager.LayoutParams.fitInsetsIgnoringVisibility: Boolean
    @RequiresApi(Build.VERSION_CODES.R)
    get() = this.isFitInsetsIgnoringVisibility()
    @RequiresApi(Build.VERSION_CODES.R)
    set(value) {
        this.setFitInsetsIgnoringVisibility(value)
    }

enum class OnlineTheaterOrientation {
    AUTO_SENSOR,
    LANDSCAPE_SENSOR,
    REVERSE_LANDSCAPE,
    PORTRAIT_LOCKED
}

data class OnlineWindowStateSnapshot(
    val isFullscreen: Boolean = false,
    val orientation: OnlineTheaterOrientation = OnlineTheaterOrientation.AUTO_SENSOR,
    val keepScreenOn: Boolean = false,
    val screenBrightness: Float = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE,
    val supportsPictureInPicture: Boolean = false,
    val cutoutTopPx: Int = 0,
    val cutoutLeftPx: Int = 0,
    val cutoutRightPx: Int = 0
)

/**
 * Fullscreen Theater, Display Cutout, Brightness, Audio-Visual Orientation, and
 * Picture-in-Picture window utilities for online video streams, Live TV channels,
 * and native Media3 ExoPlayer theater dialogs.
 */
object OnlineTheaterWindowCompat {

    fun findActivity(context: Context?): Activity? {
        var cur = context
        while (cur is ContextWrapper) {
            if (cur is Activity) return cur
            cur = cur.baseContext
        }
        return null
    }

    /**
     * Configures a fullscreen video [Dialog] window so video renders 100% edge-to-edge
     * across status bar, navigation bar, and display cutouts with zero letterboxing crop.
     */
    fun configureFullscreenVideoDialogWindow(
        window: Window?,
        anchorView: View,
        keepScreenOn: Boolean = true,
        hideSystemBars: Boolean = true
    ) {
        val w = window ?: return
        WindowCompat.setDecorFitsSystemWindows(w, false)
        w.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT
        )
        w.setGravity(Gravity.FILL)
        w.setBackgroundDrawable(ColorDrawable(Color.BLACK))
        w.decorView.setPadding(0, 0, 0, 0)
        w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        w.setDimAmount(0f)
        w.addFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
        )
        if (keepScreenOn) {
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
            w.isNavigationBarContrastEnforced = false
        }

        val attrs = w.attributes
        attrs.width = WindowManager.LayoutParams.MATCH_PARENT
        attrs.height = WindowManager.LayoutParams.MATCH_PARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            attrs.fitInsetsTypes = 0
            attrs.fitInsetsIgnoringVisibility = true
            attrs.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            attrs.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        w.attributes = attrs

        val controller = WindowCompat.getInsetsController(w, anchorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        if (hideSystemBars) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    fun applyTheaterOrientation(
        activity: Activity?,
        orientation: OnlineTheaterOrientation
    ) {
        val act = activity ?: return
        act.requestedOrientation = when (orientation) {
            OnlineTheaterOrientation.LANDSCAPE_SENSOR -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            OnlineTheaterOrientation.REVERSE_LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
            OnlineTheaterOrientation.PORTRAIT_LOCKED -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            OnlineTheaterOrientation.AUTO_SENSOR -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    /**
     * Picks the best fullscreen orientation automatically based on the stream's natural aspect ratio
     * (landscape for 16:9 / 21:9 widescreen, portrait for 9:16 vertical Shorts).
     */
    fun chooseOptimalOrientation(videoWidth: Int, videoHeight: Int): OnlineTheaterOrientation {
        if (videoWidth <= 0 || videoHeight <= 0) return OnlineTheaterOrientation.LANDSCAPE_SENSOR
        return if (videoHeight > videoWidth * 1.1f) {
            OnlineTheaterOrientation.PORTRAIT_LOCKED
        } else {
            OnlineTheaterOrientation.LANDSCAPE_SENSOR
        }
    }

    fun applyWindowBrightness(
        activity: Activity?,
        brightnessFraction: Float
    ) {
        val window = activity?.window ?: return
        val attrs = window.attributes
        attrs.screenBrightness = if (brightnessFraction < 0f) {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        } else {
            brightnessFraction.coerceIn(0.05f, 1.0f)
        }
        window.attributes = attrs
    }

    fun resetWindowBrightnessToSystem(activity: Activity?) {
        applyWindowBrightness(activity, WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE)
    }

    fun restoreDefaultActivityWindow(activity: Activity?) {
        val act = activity ?: return
        val window = act.window
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.show(WindowInsetsCompat.Type.systemBars())
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val attrs = window.attributes
        attrs.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        window.attributes = attrs
        act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    fun isPictureInPictureAvailable(context: Context): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    /**
     * Enters native Android Picture-in-Picture mode with clamped valid aspect ratios
     * (Android throws IllegalArgumentException outside [1:2.39 .. 2.39:1]), seamless resize,
     * and optional source rect hint on API 26–36.
     */
    fun enterAspectSafePictureInPicture(
        activity: Activity?,
        videoWidth: Int,
        videoHeight: Int,
        sourceRectHint: Rect? = null
    ): Boolean {
        val act = activity ?: return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !isPictureInPictureAvailable(act)) {
            return false
        }
        val safeW = videoWidth.coerceAtLeast(16)
        val safeH = videoHeight.coerceAtLeast(9)
        val ratioFloat = (safeW.toFloat() / safeH.toFloat()).coerceIn(0.45f, 2.35f)
        val rational = Rational((ratioFloat * 100f).toInt(), 100)
        return runCatching {
            val builder = PictureInPictureParams.Builder().setAspectRatio(rational)
            if (sourceRectHint != null && !sourceRectHint.isEmpty) {
                builder.setSourceRectHint(sourceRectHint)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                builder.setSeamlessResizeEnabled(true)
            }
            act.enterPictureInPictureMode(builder.build())
        }.getOrDefault(false)
    }

    fun updateAutoEnterPictureInPicture(
        activity: Activity?,
        enabled: Boolean,
        videoWidth: Int = 16,
        videoHeight: Int = 9
    ) {
        val act = activity ?: return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !isPictureInPictureAvailable(act)) return
        val safeW = videoWidth.coerceAtLeast(16)
        val safeH = videoHeight.coerceAtLeast(9)
        val ratioFloat = (safeW.toFloat() / safeH.toFloat()).coerceIn(0.45f, 2.35f)
        val rational = Rational((ratioFloat * 100f).toInt(), 100)
        runCatching {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(rational)
                .setAutoEnterEnabled(enabled)
                .setSeamlessResizeEnabled(true)
                .build()
            act.setPictureInPictureParams(params)
        }
    }

    fun captureSnapshot(
        activity: Activity?,
        isFullscreen: Boolean,
        orientation: OnlineTheaterOrientation
    ): OnlineWindowStateSnapshot {
        val brightness = activity?.window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        val keepOn = activity?.window?.attributes?.flags
            ?.let { (it and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0 }
            ?: false
        val rootInsets = activity?.window?.decorView?.let { ViewCompat.getRootWindowInsets(it) }
        val cutout = rootInsets?.getInsets(WindowInsetsCompat.Type.displayCutout())
        return OnlineWindowStateSnapshot(
            isFullscreen = isFullscreen,
            orientation = orientation,
            keepScreenOn = keepOn,
            screenBrightness = brightness,
            supportsPictureInPicture = activity?.let { isPictureInPictureAvailable(it) } ?: false,
            cutoutTopPx = cutout?.top ?: 0,
            cutoutLeftPx = cutout?.left ?: 0,
            cutoutRightPx = cutout?.right ?: 0
        )
    }
}
