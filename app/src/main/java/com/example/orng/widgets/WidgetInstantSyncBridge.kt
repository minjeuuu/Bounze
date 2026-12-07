package com.example.orng.widgets

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object WidgetInstantSyncBridge {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun pushImmediateStyleUpdate(
        context: Context,
        opacity: Float,
        cornerRadiusDp: Float,
        showTechBadge: Boolean
    ) {
        val appCtx = context.applicationContext
        WidgetSyncManager.saveStylePreferences(appCtx, opacity, cornerRadiusDp, showTechBadge)
        scope.launch {
            runCatching {
                WidgetSyncManager.updateStyleAndRefreshAll(
                    context = appCtx,
                    opacity = opacity,
                    cornerRadiusDp = cornerRadiusDp,
                    showTechBadge = showTechBadge
                )
            }
        }
    }

    fun pushImmediateTransportFlip(
        context: Context,
        isPlaying: Boolean,
        progressFrac: Float,
        lyricCurrent: String = "",
        lyricNext: String = ""
    ) {
        val appCtx = context.applicationContext
        scope.launch {
            runCatching {
                WidgetSyncManager.pushLiveLyricsAndProgress(
                    context = appCtx,
                    isPlaying = isPlaying,
                    progressFrac = progressFrac.coerceIn(0f, 1f),
                    lyricCurrent = lyricCurrent,
                    lyricNext = lyricNext
                )
            }
        }
    }
}
