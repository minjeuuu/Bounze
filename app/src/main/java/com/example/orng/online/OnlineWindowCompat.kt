package com.example.orng.online

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.util.Rational
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Bridges Kotlin property syntax `attrs.fitInsetsIgnoringVisibility` to Android API 30+
 * `WindowManager.LayoutParams.isFitInsetsIgnoringVisibility()` / `setFitInsetsIgnoringVisibility(Boolean)`
 * so fullscreen video playback in `com.example.orng.online` compiles cleanly and extends behind cutouts.
 */
@RequiresApi(Build.VERSION_CODES.R)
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
    PORTRAIT_LOCKED
}

data class OnlineWindowStateSnapshot(
    val isFullscreen: Boolean = false,
    val orientation: OnlineTheaterOrientation = OnlineTheaterOrientation.AUTO_SENSOR,
    val keepScreenOn: Boolean = false,
    val screenBrightness: Float = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE,
    val supportsPictureInPicture: Boolean = false
)

/**
 * Fullscreen Theater, Display Cutout, Brightness, and Picture-in-Picture window utilities
 * for online video streams, Live TV channels, and native ExoPlayer dialogs.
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

    fun configureFullscreenVideoDialogWindow(
        window: Window?,
        anchorView: View,
        keepScreenOn: Boolean = true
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
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    fun applyTheaterOrientation(
        activity: Activity?,
        orientation: OnlineTheaterOrientation
    ) {
        val act = activity ?: return
        act.requestedOrientation = when (orientation) {
            OnlineTheaterOrientation.LANDSCAPE_SENSOR -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            OnlineTheaterOrientation.PORTRAIT_LOCKED -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            OnlineTheaterOrientation.AUTO_SENSOR -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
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

    fun enterAspectSafePictureInPicture(
        activity: Activity?,
        videoWidth: Int,
        videoHeight: Int
    ): Boolean {
        val act = activity ?: return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !isPictureInPictureAvailable(act)) {
            return false
        }
        val safeW = videoWidth.coerceAtLeast(16)
        val safeH = videoHeight.coerceAtLeast(9)
        // Clamp to Android's valid PiP aspect ratio bounds (1:2.39 .. 2.39:1)
        val ratioFloat = (safeW.toFloat() / safeH.toFloat()).coerceIn(0.45f, 2.35f)
        val rational = Rational((ratioFloat * 100f).toInt(), 100)
        return runCatching {
            val builder = PictureInPictureParams.Builder().setAspectRatio(rational)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                builder.setSeamlessResizeEnabled(true)
            }
            act.enterPictureInPictureMode(builder.build())
        }.getOrDefault(false)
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
        return OnlineWindowStateSnapshot(
            isFullscreen = isFullscreen,
            orientation = orientation,
            keepScreenOn = keepOn,
            screenBrightness = brightness,
            supportsPictureInPicture = activity?.let { isPictureInPictureAvailable(it) } ?: false
        )
    }
}
