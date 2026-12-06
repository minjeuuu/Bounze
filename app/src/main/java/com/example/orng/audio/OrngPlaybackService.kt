package com.example.orng.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.media.AudioManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.AdaptiveTrackSelection
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.extractor.metadata.icy.IcyInfo
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.MediaStyleNotificationHelper
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.R
import com.example.orng.data.OrngPreferences
import com.example.orng.data.parseFloatList
import com.example.orng.online.ActiveNativePlayerCoordinator
import com.example.orng.online.OkHttpStreamDataSource
import com.example.orng.online.YouTubeChunkedDataSource
import com.example.orng.shortcuts.BounzeAppShortcutsManager
import com.example.orng.wearable.FormattedWatchMetadata
import com.example.orng.wearable.SmartwatchDisplayBridge
import com.example.orng.wearable.SmartwatchLiveLyricBus
import com.example.orng.wearable.WatchDisplayMode
import com.example.orng.wearable.WatchTrackPayload
import com.example.orng.widgets.WidgetSyncManager
import com.example.ui.theme.OrngThemes
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.LinkedHashMap
import java.util.Locale
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.min

@OptIn(UnstableApi::class)
class OrngPlaybackService : MediaSessionService() {

    companion object {
        const val CMD_UPDATE_DSP = "orng.UPDATE_DSP"
        const val CMD_SET_DSP_STUDIO_PRESET = "orng.SET_DSP_STUDIO_PRESET"
        const val CMD_SET_KARAOKE = "orng.SET_KARAOKE"
        const val CMD_TOGGLE_KARAOKE = "orng.TOGGLE_KARAOKE"
        const val CMD_SET_KARAOKE_PRESET = "orng.SET_KARAOKE_PRESET"
        const val CMD_CYCLE_KARAOKE_MODE = "orng.CYCLE_KARAOKE_MODE"
        const val CMD_REFRESH_NOTIFICATION = "orng.REFRESH_NOTIFICATION"
        const val CMD_SLEEP_FADE_STOP = "orng.SLEEP_FADE_STOP"
        const val CMD_SET_SPEED = "orng.SET_SPEED"
        const val CMD_CYCLE_SPEED = "orng.CYCLE_SPEED"
        const val CMD_SET_AB_LOOP = "orng.SET_AB_LOOP"
        const val CMD_CLEAR_AB_LOOP = "orng.CLEAR_AB_LOOP"
        const val CMD_SEEK_RELATIVE = "orng.SEEK_RELATIVE"
        const val CMD_TOGGLE_SHUFFLE = "orng.TOGGLE_SHUFFLE"
        const val CMD_CYCLE_REPEAT = "orng.CYCLE_REPEAT"

        const val ACTION_NOTIF_PREV = "com.example.orng.NOTIF_PREV"
        const val ACTION_NOTIF_TOGGLE = "com.example.orng.NOTIF_TOGGLE"
        const val ACTION_NOTIF_NEXT = "com.example.orng.NOTIF_NEXT"
        const val ACTION_NOTIF_REW = "com.example.orng.NOTIF_REW"
        const val ACTION_NOTIF_FWD = "com.example.orng.NOTIF_FWD"
        const val ACTION_NOTIF_SHUFFLE = "com.example.orng.NOTIF_SHUFFLE"
        const val ACTION_NOTIF_REPEAT = "com.example.orng.NOTIF_REPEAT"
        const val ACTION_NOTIF_KARAOKE = "com.example.orng.NOTIF_KARAOKE"
        const val ACTION_NOTIF_SPEED = "com.example.orng.NOTIF_SPEED"
        const val ACTION_NOTIF_STOP = "com.example.orng.NOTIF_STOP"

        private const val NOTIF_CHANNEL_ID = "bounze_media_playback_v4"
        private const val NOTIF_ID = 2026
        private const val MAX_STREAM_RETRIES = 6
        private const val SEEK_STEP_MS = 10_000L
        private const val HEARTBEAT_INTERVAL_MS = 2_500L

        private const val ARTWORK_TARGET_PX = 768
        private const val ARTWORK_LRU_MAX = 8
        private const val MAX_BINDER_ARTWORK_BYTES = 380_000
        private const val STREAM_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"

        private val SPEED_STEPS = floatArrayOf(1.0f, 1.25f, 1.5f, 2.0f, 0.75f)

        val karaokeProcessor = KaraokeVocalRemovalProcessor()
        val dspProcessor = OrngDspAudioProcessor()

        @Volatile
        private var activeServiceInstance: OrngPlaybackService? = null

        /**
         * Direct single-shot transport bridge for Home-Screen Glance widgets.
         * Executes cleanly on the service's Main Looper (no AudioManager double-toggle!),
         * returning Pair(handled, predictedIsPlaying).
         */
        fun dispatchDirectWidgetCommand(cmd: String): Pair<Boolean, Boolean> {
            val svc = activeServiceInstance ?: return false to false
            if (!svc::player.isInitialized) return false to false
            val currentPlaying = runCatching { svc.lastSyncedPlaying }.getOrDefault(false)
            val predictedPlaying = when (cmd) {
                "TOGGLE_PLAY" -> !currentPlaying
                "NEXT", "PREV" -> true
                else -> currentPlaying
            }
            if (cmd == "TOGGLE_PLAY") {
                svc.widgetToggleLockUntilMs = android.os.SystemClock.elapsedRealtime() + 1_100L
                svc.lastSyncedPlaying = predictedPlaying
            }
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                runCatching {
                    if (!svc::player.isInitialized) return@runCatching
                    when (cmd) {
                        "TOGGLE_PLAY" -> {
                            svc.fadeJob?.cancel()
                            svc.player.volume = 1f
                            if (predictedPlaying) svc.player.play() else svc.player.pause()
                        }
                        "NEXT" -> {
                            if (svc.player.hasNextMediaItem()) svc.player.seekToNextMediaItem()
                            else if (svc.player.mediaItemCount > 0) svc.player.seekTo(0, 0L)
                            if (!svc.player.isPlaying) svc.playWithOptionalFade()
                        }
                        "PREV" -> {
                            if (svc.player.currentPosition > 3_500L) svc.player.seekTo(0L)
                            else if (svc.player.hasPreviousMediaItem()) svc.player.seekToPreviousMediaItem()
                            else svc.player.seekTo(0L)
                            if (!svc.player.isPlaying) svc.playWithOptionalFade()
                        }
                        "SHUFFLE" -> {
                            svc.player.shuffleModeEnabled = !svc.player.shuffleModeEnabled
                            svc.syncSessionCustomLayout()
                            svc.refreshSystemNotification()
                        }
                        "REPEAT" -> {
                            svc.player.repeatMode = when (svc.player.repeatMode) {
                                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                else -> Player.REPEAT_MODE_OFF
                            }
                            svc.syncSessionCustomLayout()
                            svc.refreshSystemNotification()
                        }
                        "TOGGLE_KARAOKE" -> {
                            val cur = karaokeProcessor.getConfig().strength
                            karaokeProcessor.setStrength(if (cur > 0.1f) 0f else 1f)
                            svc.syncSessionCustomLayout()
                            svc.refreshSystemNotification()
                        }
                    }
                }
            }
            return true to predictedPlaying
        }
    }

    private enum class NotifGlyph {
        PLAY, PAUSE, PREV, NEXT, REW10, FWD10, REPEAT_OFF, REPEAT_ALL, REPEAT_ONE,
        SHUFFLE_OFF, SHUFFLE_ON, KARAOKE_OFF, KARAOKE_ON, SPEED_NORMAL, SPEED_ACTIVE, STOP
    }

    private data class CachedArtEntry(
        val bitmap: Bitmap,
        val jpegBytes: ByteArray,
        val accentArgb: Int?
    )

    private inner class CleanMediaSessionPlayer(
        wrapped: ExoPlayer
    ) : ForwardingPlayer(wrapped) {

        private val sessionListeners = CopyOnWriteArraySet<Player.Listener>()

        @Volatile
        private var cleanArtworkJpeg: ByteArray? = null

        @Volatile
        private var watchFormattedOverride: FormattedWatchMetadata? = null

        override fun addListener(listener: Player.Listener) {
            sessionListeners.add(listener)
            super.addListener(listener)
        }

        override fun removeListener(listener: Player.Listener) {
            sessionListeners.remove(listener)
            super.removeListener(listener)
        }

        fun updateArtworkBytes(bytes: ByteArray?) {
            cleanArtworkJpeg = bytes?.takeIf { it.isNotEmpty() && it.size <= MAX_BINDER_ARTWORK_BYTES }
            val updatedMeta = runCatching { mediaMetadata }.getOrNull() ?: return
            sessionListeners.forEach { listener ->
                runCatching { listener.onMediaMetadataChanged(updatedMeta) }
            }
        }

        fun updateWatchOverride(formatted: FormattedWatchMetadata?) {
            watchFormattedOverride = formatted
            val updatedMeta = runCatching { mediaMetadata }.getOrNull() ?: return
            sessionListeners.forEach { listener ->
                runCatching { listener.onMediaMetadataChanged(updatedMeta) }
            }
        }

        override fun getMediaMetadata(): MediaMetadata {
            val base = super.getMediaMetadata()
            val watchFmt = if (SmartwatchDisplayBridge.shouldApplyLiveBridge()) watchFormattedOverride else null
            if (watchFmt != null) {
                val builder = base.buildUpon()
                    .setTitle(watchFmt.title)
                    .setDisplayTitle(watchFmt.title)
                    .setArtist(watchFmt.artist)
                    .setAlbumTitle(watchFmt.album)
                    .setSubtitle(watchFmt.subtitle)
                if (lockScreenShowArt) {
                    val bytes = watchFmt.artworkJpegBytes?.takeIf { it.isNotEmpty() } ?: cleanArtworkJpeg
                    if (bytes != null && bytes.isNotEmpty()) {
                        builder.setArtworkUri(null)
                        builder.setArtworkData(bytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                    }
                } else {
                    builder.setArtworkUri(null)
                    builder.setArtworkData(null, null)
                }
                return builder.build()
            }

            val isRadio = super.getCurrentMediaItem()?.mediaId?.startsWith("stream_") == true
            val baseTitle = base.title?.toString()?.takeIf { it.isNotBlank() } ?: "BOUNZE!"
            val baseArtist = base.artist?.toString()?.takeIf { it.isNotBlank() } ?: "Studio Audio"
            val icyTitleSnap = liveIcySongTitle?.takeIf { it.isNotBlank() }

            val resolvedTitle = if (isRadio && icyTitleSnap != null) {
                icyTitleSnap
            } else {
                baseTitle
            }
            val resolvedArtist = if (isRadio && icyTitleSnap != null) {
                val icyArt = liveIcySongArtist?.takeIf { it.isNotBlank() }
                if (icyArt != null) "$icyArt · $baseTitle" else baseTitle
            } else {
                baseArtist
            }

            val builder = base.buildUpon()
                .setTitle(resolvedTitle)
                .setArtist(resolvedArtist)

            if (lockScreenShowArt) {
                val bytes = cleanArtworkJpeg
                if (bytes != null && bytes.isNotEmpty()) {
                    builder.setArtworkUri(null)
                    builder.setArtworkData(bytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                }
            } else {
                builder.setArtworkUri(null)
                builder.setArtworkData(null, null)
            }
            return builder.build()
        }

        override fun getCurrentMediaItem(): MediaItem? {
            val item = super.getCurrentMediaItem() ?: return null
            return runCatching {
                item.buildUpon().setMediaMetadata(mediaMetadata).build()
            }.getOrDefault(item)
        }
    }

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private lateinit var sessionPlayer: CleanMediaSessionPlayer
    private lateinit var streamOkHttpClient: OkHttpClient
    private lateinit var launchPendingIntent: PendingIntent
    private var wifiLock: WifiManager.WifiLock? = null
    private val serviceCrashHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        android.util.Log.e("OrngPlaybackService", "Guarded service coroutine exception", throwable)
    }
    private val serviceScope = CoroutineScope((SupervisorJob() + Dispatchers.Main.immediate + serviceCrashHandler) + kotlinx.coroutines.CoroutineExceptionHandler { _, _ -> })

    @Volatile
    private var notificationChangedCallback: MediaNotification.Provider.Callback? = null

    @Volatile
    private var lastActionFactory: MediaNotification.ActionFactory? = null

    @Volatile
    private var activeThemeId: String = "acid_lime_brutal"

    @Volatile
    private var keepPinnedWhenPaused: Boolean = true

    @Volatile
    private var lockScreenShowArt: Boolean = true

    @Volatile
    private var lockScreenBlurArt: Boolean = false

    @Volatile
    private var notificationColoredAccent: Boolean = true

    @Volatile
    private var headsetResumeOnConnect: Boolean = false

    @Volatile
    private var headsetPauseOnDisconnect: Boolean = true

    @Volatile
    private var bluetoothAutoPlay: Boolean = false

    @Volatile
    private var fadePlayPauseMs: Int = 220

    @Volatile
    private var abLoopStartMs: Long = -1L

    @Volatile
    private var abLoopEndMs: Long = -1L

    @Volatile
    private var liveIcySongTitle: String? = null

    @Volatile
    private var liveIcySongArtist: String? = null

    private var streamRetryCount = 0
    private var prematureEndRetries = 0
    private var retryJob: Job? = null
    private var healthyResetJob: Job? = null
    private var heartbeatWatchdogJob: Job? = null
    private var fadeJob: Job? = null
    private var widgetTickerJob: Job? = null
    private var abLoopMonitorJob: Job? = null
    private var artworkLoadJob: Job? = null

    private var lastSyncedTitle: String = ""
    private var lastSyncedArtist: String = ""
    @Volatile
    private var lastSyncedPlaying: Boolean = false

    @Volatile
    private var widgetToggleLockUntilMs: Long = 0L
    private var wasPausedByDisconnect: Boolean = false

    private val artLruCache: MutableMap<String, CachedArtEntry> = java.util.Collections.synchronizedMap(
        object : LinkedHashMap<String, CachedArtEntry>(ARTWORK_LRU_MAX + 1, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedArtEntry>?): Boolean {
                return size > ARTWORK_LRU_MAX
            }
        }
    )

    private var iconsInitialized = false
    private lateinit var iconPrev: IconCompat
    private lateinit var iconPlay: IconCompat
    private lateinit var iconPause: IconCompat
    private lateinit var iconNext: IconCompat
    private lateinit var iconRew: IconCompat
    private lateinit var iconFwd: IconCompat
    private lateinit var iconRepeatOff: IconCompat
    private lateinit var iconRepeatAll: IconCompat
    private lateinit var iconRepeatOne: IconCompat
    private lateinit var iconShuffleOff: IconCompat
    private lateinit var iconShuffleOn: IconCompat
    private lateinit var iconKaraokeOff: IconCompat
    private lateinit var iconKaraokeOn: IconCompat
    private lateinit var iconSpeedNormal: IconCompat
    private lateinit var iconSpeedActive: IconCompat
    private lateinit var iconStop: IconCompat

    private val audioRoutingReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!::player.isInitialized || intent == null) return
            when (intent.action) {
                AudioManager.ACTION_AUDIO_BECOMING_NOISY -> {
                    if (headsetPauseOnDisconnect && player.isPlaying) {
                        wasPausedByDisconnect = true
                        pauseWithOptionalFade()
                    }
                }

                Intent.ACTION_HEADSET_PLUG -> {
                    val state = intent.getIntExtra("state", -1)
                    if (state == 0 && headsetPauseOnDisconnect && player.isPlaying) {
                        wasPausedByDisconnect = true
                        pauseWithOptionalFade()
                    } else if (state == 1 && headsetResumeOnConnect && player.mediaItemCount > 0 && !player.isPlaying) {
                        wasPausedByDisconnect = false
                        serviceScope.launch {
                            delay(240L)
                            if (::player.isInitialized && !player.isPlaying && player.mediaItemCount > 0) {
                                playWithOptionalFade()
                            }
                        }
                    }
                }

                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1)
                    if (state == BluetoothProfile.STATE_DISCONNECTED && headsetPauseOnDisconnect && player.isPlaying) {
                        wasPausedByDisconnect = true
                        pauseWithOptionalFade()
                    } else if (state == BluetoothProfile.STATE_CONNECTED && bluetoothAutoPlay && player.mediaItemCount > 0 && !player.isPlaying) {
                        wasPausedByDisconnect = false
                        serviceScope.launch {
                            delay(420L)
                            if (::player.isInitialized && !player.isPlaying && player.mediaItemCount > 0) {
                                playWithOptionalFade()
                            }
                        }
                    }
                }
            }
        }
    }

    private var routingReceiverRegistered = false

    override fun onCreate() {
        super.onCreate()
        activeServiceInstance = this
        ensureNotificationChannel()
        ensureNotificationIcons()
        registerAudioRoutingReceiver()
        initWifiLock()
        AudioPcmTapBus.ensureRegistered()
        SmartwatchDisplayBridge.initialize(applicationContext) {
            serviceScope.launch {
                pushArtworkToSessionAndNotification()
                pushWatchLiveUpdate(forceImmediate = true)
            }
        }

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                val preTapProcessor = VideoAudioTelemetryProcessor(feedPcmTap = true)
                dspProcessor.publishTelemetryEnabled = false
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    // Pipeline order: pre-tap telemetry -> karaoke vocal suppression -> EQ/spatial/echo/reverb DSP.
                    // Telemetry & Song Detector always hear untouched vocals, while Karaoke runs on the pure stereo master.
                    .setAudioProcessors(arrayOf(preTapProcessor, karaokeProcessor, dspProcessor))
                    .build()
            }
        }.setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)

        val trackSelector = DefaultTrackSelector(
            this,
            AdaptiveTrackSelection.Factory()
        ).apply {
            parameters = buildUponParameters()
                .setMaxAudioChannelCount(2)
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !StreamPlaybackModeController.isVideoTheaterActive)
                .setPreferredAudioMimeTypes(
                    MimeTypes.AUDIO_AAC,
                    MimeTypes.AUDIO_OPUS,
                    MimeTypes.AUDIO_MPEG
                )
                .setAllowAudioMixedMimeTypeAdaptiveness(true)
                .setAllowAudioMixedSampleRateAdaptiveness(true)
                .setAllowAudioMixedChannelCountAdaptiveness(true)
                .build()
        }

        val loadControl = StreamPlaybackModeController.buildAntiStallAudioLoadControl()

        streamOkHttpClient = OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .pingInterval(18, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .connectionPool(ConnectionPool(20, 5, TimeUnit.MINUTES))
            .build()

        // Uses StreamUserAgentRegistry per-URL UA so googlevideo.com never rejects chunks with 403
        val okHttpDataSourceFactory = OkHttpStreamDataSource.Factory(
            httpClient = streamOkHttpClient,
            userAgent = STREAM_USER_AGENT,
            defaultHeaders = mapOf(
                "Icy-MetaData" to "1",
                "Accept" to "*/*",
                "Accept-Encoding" to "identity"
            ),
            forceOverrideUserAgent = false
        )
        val chunkedHttpFactory = YouTubeChunkedDataSource.Factory(okHttpDataSourceFactory)
        val dataSourceFactory = DefaultDataSource.Factory(this, chunkedHttpFactory)

        val resilientErrorPolicy = object : DefaultLoadErrorHandlingPolicy(MAX_STREAM_RETRIES) {
            override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
                // Fail fast on HTTP 401/403/404/410/429 so OrngViewModel refreshes the signed URL immediately
                // instead of wasting 13+ seconds retrying an expired/blocked URL
                val ex = loadErrorInfo.exception
                if (ex is androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException &&
                    ex.responseCode in setOf(401, 403, 404, 410, 429)
                ) {
                    return C.TIME_UNSET
                }
                val base = super.getRetryDelayMsFor(loadErrorInfo)
                if (base == C.TIME_UNSET) return C.TIME_UNSET
                return base.coerceAtMost(3_500L)
            }
        }

        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
            .setLoadErrorHandlingPolicy(resilientErrorPolicy)

        player = ExoPlayer.Builder(this, renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(mediaSourceFactory)
            .setSeekBackIncrementMs(SEEK_STEP_MS)
            .setSeekForwardIncrementMs(SEEK_STEP_MS)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setPauseAtEndOfMediaItems(false)
            .build()

        ActiveNativePlayerCoordinator.registerBackgroundAudioStopper {
            serviceScope.launch {
                if (::player.isInitialized && player.isPlaying) {
                    player.pause()
                }
            }
        }

        StreamPlaybackModeController.applyToPlayer(player)
        sessionPlayer = CleanMediaSessionPlayer(player)

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        launchPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(launchPendingIntent)
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo
                ): MediaSession.ConnectionResult {
                    val base = super.onConnect(session, controller)
                    val cmds = base.availableSessionCommands.buildUpon()
                        .add(SessionCommand(CMD_UPDATE_DSP, Bundle.EMPTY))
                        .add(SessionCommand(CMD_SET_DSP_STUDIO_PRESET, Bundle.EMPTY))
                        .add(SessionCommand(CMD_SET_KARAOKE, Bundle.EMPTY))
                        .add(SessionCommand(CMD_TOGGLE_KARAOKE, Bundle.EMPTY))
                        .add(SessionCommand(CMD_SET_KARAOKE_PRESET, Bundle.EMPTY))
                        .add(SessionCommand(CMD_CYCLE_KARAOKE_MODE, Bundle.EMPTY))
                        .add(SessionCommand(CMD_REFRESH_NOTIFICATION, Bundle.EMPTY))
                        .add(SessionCommand(CMD_SLEEP_FADE_STOP, Bundle.EMPTY))
                        .add(SessionCommand(CMD_SET_SPEED, Bundle.EMPTY))
                        .add(SessionCommand(CMD_CYCLE_SPEED, Bundle.EMPTY))
                        .add(SessionCommand(CMD_SET_AB_LOOP, Bundle.EMPTY))
                        .add(SessionCommand(CMD_CLEAR_AB_LOOP, Bundle.EMPTY))
                        .add(SessionCommand(CMD_SEEK_RELATIVE, Bundle.EMPTY))
                        .add(SessionCommand(CMD_TOGGLE_SHUFFLE, Bundle.EMPTY))
                        .add(SessionCommand(CMD_CYCLE_REPEAT, Bundle.EMPTY))
                        .build()
                    return MediaSession.ConnectionResult.accept(cmds, base.availablePlayerCommands)
                }

                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle
                ): ListenableFuture<SessionResult> {
                    when (customCommand.customAction) {
                        CMD_REFRESH_NOTIFICATION -> {
                            invalidateArtCache()
                            pushArtworkToSessionAndNotification()
                        }

                        CMD_SET_DSP_STUDIO_PRESET -> {
                            val presetId = args.getString("preset", "flat")
                            dspProcessor.applyStudioPreset(DspStudioPreset.byId(presetId))
                        }

                        CMD_SET_KARAOKE -> {
                            val strength = args.getFloat("strength", 0f).coerceIn(0f, 1f)
                            val modeId = args.getString("mode", "instrumental")
                            karaokeProcessor.updateConfig { cur ->
                                cur.copy(
                                    strength = strength,
                                    mode = KaraokeEngineMode.byId(modeId)
                                )
                            }
                            syncSessionCustomLayout()
                            refreshSystemNotification()
                        }

                        CMD_TOGGLE_KARAOKE -> {
                            val curStrength = karaokeProcessor.getConfig().strength
                            karaokeProcessor.setStrength(if (curStrength > 0.1f) 0f else 1f)
                            syncSessionCustomLayout()
                            refreshSystemNotification()
                        }

                        CMD_SET_KARAOKE_PRESET -> {
                            val presetId = args.getString("preset", "studio_pop")
                            karaokeProcessor.applyPreset(KaraokeStudioPreset.byId(presetId))
                            syncSessionCustomLayout()
                            refreshSystemNotification()
                        }

                        CMD_CYCLE_KARAOKE_MODE -> {
                            val modes = KaraokeEngineMode.entries
                            val curMode = karaokeProcessor.getConfig().mode
                            val nextMode = modes[(modes.indexOf(curMode) + 1) % modes.size]
                            karaokeProcessor.setMode(nextMode)
                            syncSessionCustomLayout()
                            refreshSystemNotification()
                        }

                        CMD_SET_SPEED -> {
                            val spd = args.getFloat("speed", 1f).coerceIn(0.5f, 2.5f)
                            val pitch = args.getFloat("pitch", 1f).coerceIn(0.5f, 2.0f)
                            player.playbackParameters = PlaybackParameters(spd, pitch)
                            syncSessionCustomLayout()
                            refreshSystemNotification()
                        }

                        CMD_CYCLE_SPEED -> {
                            cyclePlaybackSpeed()
                        }

                        CMD_SET_AB_LOOP -> {
                            abLoopStartMs = args.getLong("start_ms", -1L)
                            abLoopEndMs = args.getLong("end_ms", -1L)
                            if (abLoopStartMs >= 0L && abLoopEndMs > abLoopStartMs + 400L) {
                                startAbLoopMonitor()
                            } else {
                                stopAbLoopMonitor()
                            }
                            refreshSystemNotification()
                        }

                        CMD_CLEAR_AB_LOOP -> {
                            abLoopStartMs = -1L
                            abLoopEndMs = -1L
                            stopAbLoopMonitor()
                            refreshSystemNotification()
                        }

                        CMD_SEEK_RELATIVE -> {
                            val deltaMs = args.getLong("delta_ms", 0L)
                            val dur = player.duration.coerceAtLeast(1L)
                            val target = (player.currentPosition + deltaMs).coerceIn(0L, dur)
                            player.seekTo(target)
                        }

                        CMD_TOGGLE_SHUFFLE -> {
                            player.shuffleModeEnabled = !player.shuffleModeEnabled
                            syncSessionCustomLayout()
                            refreshSystemNotification()
                        }

                        CMD_CYCLE_REPEAT -> {
                            player.repeatMode = when (player.repeatMode) {
                                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                else -> Player.REPEAT_MODE_OFF
                            }
                            syncSessionCustomLayout()
                            refreshSystemNotification()
                        }

                        CMD_SLEEP_FADE_STOP -> {
                            val fadeMs = args.getLong("fade_ms", 8_000L).coerceIn(500L, 20_000L)
                            fadeOutAndPause(fadeMs)
                        }
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            })
            .build()

        syncSessionCustomLayout()

        setMediaNotificationProvider(object : MediaNotification.Provider {
            override fun createNotification(
                session: MediaSession,
                customLayout: ImmutableList<CommandButton>,
                actionFactory: MediaNotification.ActionFactory,
                onNotificationChangedCallback: MediaNotification.Provider.Callback
            ): MediaNotification {
                notificationChangedCallback = onNotificationChangedCallback
                lastActionFactory = actionFactory
                val notif = buildMediaStyleNotification(session, actionFactory)
                return MediaNotification(NOTIF_ID, notif)
            }

            override fun handleCustomCommand(
                session: MediaSession,
                action: String,
                extras: Bundle
            ): Boolean {
                return when (action) {
                    CMD_TOGGLE_SHUFFLE -> {
                        session.player.shuffleModeEnabled = !session.player.shuffleModeEnabled
                        syncSessionCustomLayout()
                        refreshSystemNotification()
                        true
                    }
                    CMD_CYCLE_REPEAT -> {
                        session.player.repeatMode = when (session.player.repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                        syncSessionCustomLayout()
                        refreshSystemNotification()
                        true
                    }
                    CMD_TOGGLE_KARAOKE -> {
                        val cur = karaokeProcessor.getConfig().strength
                        karaokeProcessor.setStrength(if (cur > 0.1f) 0f else 1f)
                        syncSessionCustomLayout()
                        refreshSystemNotification()
                        true
                    }
                    CMD_CYCLE_SPEED -> {
                        cyclePlaybackSpeed()
                        true
                    }
                    else -> false
                }
            }
        })

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    ActiveNativePlayerCoordinator.stopActiveVideoPlayer()
                    StreamPlaybackModeController.applyToPlayer(player)
                    acquireWifiLockIfNetworkStream()
                    wasPausedByDisconnect = false
                    startHeartbeatWatchdogIfNetworkStream()
                    startWidgetProgressTicker()
                    scheduleHealthyRetryBudgetReset()
                    if (abLoopStartMs >= 0L && abLoopEndMs > abLoopStartMs + 400L) {
                        startAbLoopMonitor()
                    }
                } else {
                    healthyResetJob?.cancel()
                    AudioAnalysisBus.reset()
                    releaseWifiLock()
                    stopWidgetProgressTicker()
                    stopAbLoopMonitor()
                }
                refreshSystemNotification()
                syncWidgets(isPlaying = isPlaying)
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                syncSessionCustomLayout()
                refreshSystemNotification()
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                syncSessionCustomLayout()
                refreshSystemNotification()
            }

            override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
                syncSessionCustomLayout()
                refreshSystemNotification()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        acquireWifiLockIfNetworkStream()
                        startHeartbeatWatchdogIfNetworkStream()
                        refreshSystemNotification()
                    }
                    Player.STATE_READY -> {
                        streamRetryCount = 0
                        refreshSystemNotification()
                    }
                    Player.STATE_ENDED -> {
                        val uriStr = player.currentMediaItem?.localConfiguration?.uri?.toString().orEmpty()
                        val isNet = uriStr.startsWith("http://") || uriStr.startsWith("https://")
                        val dur = player.duration
                        val pos = player.currentPosition
                        val isPrematureDrop = isNet && dur > 20_000L && pos in 3_000L..(dur - 6_500L)

                        if (isPrematureDrop && prematureEndRetries < 4) {
                            prematureEndRetries++
                            retryJob?.cancel()
                            retryJob = serviceScope.launch {
                                delay(400L)
                                player.seekTo(pos)
                                player.prepare()
                                player.playWhenReady = true
                            }
                            return
                        }

                        stopHeartbeatWatchdog()
                        releaseWifiLock()
                        AudioAnalysisBus.reset()
                        stopWidgetProgressTicker()
                        stopAbLoopMonitor()
                        refreshSystemNotification()
                    }
                    Player.STATE_IDLE -> {
                        stopHeartbeatWatchdog()
                        releaseWifiLock()
                        AudioAnalysisBus.reset()
                        stopWidgetProgressTicker()
                        stopAbLoopMonitor()
                        refreshSystemNotification()
                    }
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                retryJob?.cancel()
                healthyResetJob?.cancel()
                stopHeartbeatWatchdog()
                streamRetryCount = 0
                prematureEndRetries = 0
                abLoopStartMs = -1L
                abLoopEndMs = -1L
                liveIcySongTitle = null
                liveIcySongArtist = null
                stopAbLoopMonitor()
                StreamPlaybackModeController.applyToPlayer(player)
                syncSessionCustomLayout()
                pushArtworkToSessionAndNotification()
                preloadTrackArtworkAsync(mediaItem)
                syncWidgets(
                    title = mediaItem?.mediaMetadata?.title?.toString(),
                    artist = mediaItem?.mediaMetadata?.artist?.toString(),
                    isPlaying = player.isPlaying
                )
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                pushArtworkToSessionAndNotification()
                preloadTrackArtworkAsync(player.currentMediaItem)
                syncWidgets(
                    title = mediaMetadata.title?.toString(),
                    artist = mediaMetadata.artist?.toString(),
                    isPlaying = player.isPlaying
                )
            }

            override fun onMetadata(metadata: Metadata) {
                for (i in 0 until metadata.length()) {
                    val entry = metadata.get(i)
                    if (entry is IcyInfo) {
                        val rawTitle = entry.title?.trim().orEmpty()
                        if (rawTitle.isNotBlank() && !looksLikeRadioJingle(rawTitle)) {
                            val parts = rawTitle.split(" - ", " — ", " – ", limit = 2)
                            val icyArtist = if (parts.size == 2) parts[0].trim() else null
                            val icyTrack = if (parts.size == 2) parts[1].trim() else rawTitle
                            if (icyTrack != liveIcySongTitle || icyArtist != liveIcySongArtist) {
                                liveIcySongTitle = icyTrack
                                liveIcySongArtist = icyArtist
                                val streamUri = player.currentMediaItem?.localConfiguration?.uri?.toString().orEmpty()
                                val bufLead = (player.bufferedPosition - player.currentPosition).coerceIn(0L, 6_000L)
                                if (streamUri.startsWith("http://") || streamUri.startsWith("https://")) {
                                    com.example.orng.lyrics.LiveRadioLyricsBus.publishIcyEvent(
                                        streamUrl = streamUri,
                                        rawTitle = rawTitle,
                                        artist = icyArtist.orEmpty(),
                                        title = icyTrack,
                                        receivedWallMs = System.currentTimeMillis(),
                                        bufferLeadMs = bufLead
                                    )
                                }
                                syncWidgets(
                                    title = icyTrack,
                                    artist = icyArtist ?: player.mediaMetadata.title?.toString(),
                                    isPlaying = player.isPlaying
                                )
                                pushArtworkToSessionAndNotification()
                            }
                        }
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                AudioAnalysisBus.reset()
                val currentItem = player.currentMediaItem
                val uriStr = currentItem?.localConfiguration?.uri?.toString().orEmpty()
                val isNetworkStream = uriStr.startsWith("http://") || uriStr.startsWith("https://")
                val isYouTubeSignedStream = uriStr.contains("googlevideo.com", ignoreCase = true) ||
                    currentItem?.mediaId?.startsWith("yt_") == true

                // Let OrngViewModel handle fresh signed-URL re-resolution for YouTube streams (avoid blind-retrying dead URLs)
                if (isNetworkStream && !isYouTubeSignedStream && streamRetryCount < MAX_STREAM_RETRIES) {
                    streamRetryCount++
                    val resumePos = player.currentPosition.coerceAtLeast(0L)
                    val isLive = player.isCurrentMediaItemLive
                    retryJob?.cancel()
                    retryJob = serviceScope.launch {
                        delay(streamRetryCount * 700L)
                        if (isLive) {
                            player.seekToDefaultPosition()
                        } else if (resumePos > 0L) {
                            player.seekTo(resumePos)
                        }
                        player.prepare()
                        player.playWhenReady = true
                    }
                } else {
                    stopHeartbeatWatchdog()
                    releaseWifiLock()
                    player.playWhenReady = false
                    refreshSystemNotification()
                    syncWidgets(isPlaying = false)
                }
            }
        })

        val prefs = OrngPreferences(applicationContext)
        serviceScope.launch {
            prefs.settingsFlow.collectLatest { settings ->
                val visualChanged = activeThemeId != settings.activeThemeId ||
                    lockScreenShowArt != settings.lockScreenShowArt ||
                    lockScreenBlurArt != settings.lockScreenBlurArt ||
                    notificationColoredAccent != settings.notificationColoredAccent

                activeThemeId = settings.activeThemeId
                keepPinnedWhenPaused = settings.notificationKeepPinned
                lockScreenShowArt = settings.lockScreenShowArt
                lockScreenBlurArt = settings.lockScreenBlurArt
                notificationColoredAccent = settings.notificationColoredAccent
                headsetResumeOnConnect = settings.headsetResumeOnConnect
                headsetPauseOnDisconnect = settings.headsetPauseOnDisconnect
                bluetoothAutoPlay = settings.bluetoothAutoPlay
                fadePlayPauseMs = settings.fadePlayPauseMs.coerceIn(0, 1500)

                val semiFactor = Math.pow(2.0, settings.pitchShiftSemitones.coerceIn(-12f, 12f).toDouble() / 12.0).toFloat()
                val targetSpeed = settings.playbackSpeed.coerceIn(0.25f, 3.0f)
                val basePitch = if (settings.pitchPreserve) 1.0f else targetSpeed
                val targetPitch = (basePitch * semiFactor).coerceIn(0.25f, 3.0f)
                val curParams = player.playbackParameters
                if (kotlin.math.abs(curParams.speed - targetSpeed) > 0.005f ||
                    kotlin.math.abs(curParams.pitch - targetPitch) > 0.005f
                ) {
                    player.playbackParameters = androidx.media3.common.PlaybackParameters(targetSpeed, targetPitch)
                }

                if (visualChanged) {
                    invalidateArtCache()
                }

                val activeKaraokePreset = KaraokeStudioPreset.byId(settings.karaokePresetId)
                karaokeProcessor.updateConfig { cur ->
                    val resolvedMode = when (settings.karaokeMode.uppercase(Locale.US)) {
                        "GUIDE", "GUIDE_VOCAL" -> KaraokeEngineMode.GUIDE_VOCAL
                        "ACAPELLA", "VOCAL_ISOLATE" -> KaraokeEngineMode.VOCAL_ISOLATE
                        "DUET", "DUET_BALANCE" -> KaraokeEngineMode.DUET_BALANCE
                        else -> KaraokeEngineMode.INSTRUMENTAL
                    }
                    cur.copy(
                        strength = settings.karaokeStrength.coerceIn(0f, 1f),
                        mode = resolvedMode,
                        bassPreserve = settings.karaokeBassPreserve.coerceIn(0f, 1f),
                        lowMidCut = activeKaraokePreset.lowMidCut,
                        airPreserve = settings.karaokeAirPreserve.coerceIn(0f, 1f),
                        stereoWidth = activeKaraokePreset.stereoWidth,
                        sibilanceCut = activeKaraokePreset.sibilanceCut,
                        formantNotchDepth = settings.karaokeFormantDepth.coerceIn(0f, 1f),
                        transientGuardAmount = settings.karaokeTransientGuard.coerceIn(0f, 1f),
                        subCrossoverHz = activeKaraokePreset.subCrossoverHz,
                        lowMidCrossoverHz = activeKaraokePreset.lowMidCrossoverHz,
                        formantSplitHz = activeKaraokePreset.formantSplitHz,
                        vocalHighCrossoverHz = activeKaraokePreset.vocalHighCrossoverHz,
                        airCrossoverHz = activeKaraokePreset.airCrossoverHz,
                        harmonyBoost = settings.karaokeHarmonyBoost.coerceIn(0f, 1f),
                        hallFill = settings.karaokeHallFill.coerceIn(0f, 1f)
                    )
                }

                dspProcessor.updateConfig(
                    DspConfig(
                        eqEnabled = settings.eqEnabled,
                        preampDb = settings.eqPreampDb,
                        bandsDb = parseFloatList(settings.eqBandsJson, 10),
                        bassBoost = if (settings.toneEnabled) settings.bassBoostLevel else 0f,
                        trebleBoost = if (settings.toneEnabled) settings.trebleBoostLevel else 0f,
                        stereoWidth = settings.stereoWidth,
                        autoPan8dSpeed = settings.autoPan8dSpeed,
                        balanceLr = settings.balanceLr,
                        monoDownmix = settings.monoDownmix,
                        karaokeStrength = 0f,
                        reverbPreset = settings.reverbPreset,
                        reverbWet = settings.reverbWet,
                        echoWet = settings.echoWet,
                        echoDelayMs = settings.echoDelayMs,
                        echoFeedback = settings.echoFeedback,
                        loudnessGainDb = if (settings.loudnessNormalize) 2.5f else 0f,
                        limiterEnabled = settings.limiterEnabled,
                        eqSmoothRamp = settings.eqSmoothRamp,
                        bassToneFreqHz = settings.bassToneFreqHz,
                        trebleToneFreqHz = settings.trebleToneFreqHz,
                        replayGainDb = if (!settings.replayGainMode.equals("OFF", ignoreCase = true)) {
                            settings.replayGainPreampDb.coerceIn(-12f, 12f)
                        } else {
                            0f
                        },
                        dvcHeadroomDb = if (settings.directVolumeControl) {
                            settings.dvcHeadroomDb.coerceIn(-12f, 0f)
                        } else {
                            0f
                        }
                    )
                )
                player.skipSilenceEnabled = settings.skipSilence
                player.pauseAtEndOfMediaItems = !settings.queueAutoAdvance
                if (::player.isInitialized && player.mediaItemCount > 0) {
                    syncSessionCustomLayout()
                    if (visualChanged) {
                        pushArtworkToSessionAndNotification()
                    } else {
                        refreshSystemNotification()
                    }
                }
            }
        }

        // Observe Smartwatch / Galaxy Fit3 configuration changes immediately
        serviceScope.launch {
            SmartwatchDisplayBridge.config.collectLatest {
                if (::player.isInitialized && ::sessionPlayer.isInitialized && player.mediaItemCount > 0) {
                    pushWatchLiveUpdate(forceImmediate = true)
                }
            }
        }

        // Stream live synced lyrics & visual artwork to Samsung Galaxy Fit3 / Wearables on line change
        serviceScope.launch {
            SmartwatchLiveLyricBus.snapshot.collectLatest { snap ->
                if (!::player.isInitialized || !::sessionPlayer.isInitialized) return@collectLatest
                if (player.mediaItemCount == 0 || !player.isPlaying) return@collectLatest
                if (!SmartwatchDisplayBridge.shouldApplyLiveBridge()) return@collectLatest
                if (SmartwatchDisplayBridge.config.value.displayMode != WatchDisplayMode.LIVE_LYRICS_SYNC) return@collectLatest
                if (snap.currentLine.isBlank()) return@collectLatest
                pushWatchLiveUpdate(forceImmediate = false)
            }
        }
    }

    @Volatile
    private var lastWatchFormattedForNotif: FormattedWatchMetadata? = null

    @Volatile
    private var lastWatchNotifBitmap: Bitmap? = null

    private fun pushWatchLiveUpdate(forceImmediate: Boolean) {
        if (!::player.isInitialized || !::sessionPlayer.isInitialized) return
        if (player.mediaItemCount == 0) return

        if (!SmartwatchDisplayBridge.shouldApplyLiveBridge()) {
            if (lastWatchFormattedForNotif != null) {
                lastWatchFormattedForNotif = null
                lastWatchNotifBitmap = null
                sessionPlayer.updateWatchOverride(null)
                refreshSystemNotification()
            }
            return
        }

        val resolvedTitle = liveIcySongTitle?.takeIf { it.isNotBlank() }
            ?: player.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() }
            ?: "BOUNZE!"
        val resolvedArtist = liveIcySongArtist?.takeIf { it.isNotBlank() }
            ?: player.mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() }
            ?: "Studio Audio"
        val lyricSnap = SmartwatchLiveLyricBus.snapshot.value
        val currentArtEntry = runCatching {
            if (lockScreenShowArt) resolveNotificationArtworkEntry(player, resolvedTitle, resolvedArtist) else null
        }.getOrNull()

        val formatted = runCatching {
            SmartwatchDisplayBridge.pushPlaybackSync(
                context = applicationContext,
                payload = WatchTrackPayload(
                    trackId = player.currentMediaItem?.mediaId.orEmpty(),
                    title = resolvedTitle,
                    artist = resolvedArtist,
                    album = player.mediaMetadata.albumTitle?.toString().orEmpty(),
                    durationMs = player.duration.coerceAtLeast(0L),
                    positionMs = player.currentPosition.coerceAtLeast(0L),
                    isPlaying = player.isPlaying,
                    playbackSpeed = player.playbackParameters.speed,
                    activeLyricLine = lyricSnap.currentLine.ifBlank { WidgetSyncManager.liveLyricCurrent },
                    nextLyricLine = lyricSnap.nextLine.ifBlank { WidgetSyncManager.liveLyricNext },
                    audioEnergy = lyricSnap.energy.takeIf { it > 0.01f } ?: AudioAnalysisBus.telemetry.value.overallEnergy,
                    queueIndex = player.currentMediaItemIndex.coerceAtLeast(0),
                    queueSize = player.mediaItemCount.coerceAtLeast(1),
                    isKaraokeActive = karaokeProcessor.getConfig().strength > 0.1f,
                    isLiveRadio = player.currentMediaItem?.mediaId?.startsWith("stream_") == true,
                    artworkBitmap = currentArtEntry?.bitmap
                ),
                forceImmediate = forceImmediate
            )
        }.getOrNull() ?: return

        lastWatchFormattedForNotif = formatted
        val watchBytes = formatted.artworkJpegBytes
        lastWatchNotifBitmap = if (watchBytes != null && watchBytes.isNotEmpty()) {
            runCatching { BitmapFactory.decodeByteArray(watchBytes, 0, watchBytes.size) }.getOrNull()
        } else null

        sessionPlayer.updateWatchOverride(formatted)
        refreshSystemNotification()
    }

    private fun cyclePlaybackSpeed() {
        val cur = player.playbackParameters.speed
        var curIdx = 0
        var minDiff = Float.MAX_VALUE
        for (i in SPEED_STEPS.indices) {
            val d = abs(SPEED_STEPS[i] - cur)
            if (d < minDiff) {
                minDiff = d
                curIdx = i
            }
        }
        val nextSpeed = SPEED_STEPS[(curIdx + 1) % SPEED_STEPS.size]
        player.playbackParameters = PlaybackParameters(nextSpeed, player.playbackParameters.pitch)
        syncSessionCustomLayout()
        refreshSystemNotification()
    }

    /**
     * Publishes interactive custom buttons to the Android 13–15+ SystemUI Media Player
     * (Lock Screen & Quick Settings shade) for Karaoke, Playback Speed, Shuffle, and Repeat.
     */
    private fun syncSessionCustomLayout() {
        val session = mediaSession ?: return
        if (!::player.isInitialized) return
        val karaokeOn = karaokeProcessor.getConfig().strength > 0.1f
        val curSpeed = player.playbackParameters.speed
        val speedLabel = String.format(Locale.US, "%.2gx", curSpeed)

        val karaokeBtn = CommandButton.Builder(CommandButton.ICON_UNDEFINED)
            .setDisplayName(if (karaokeOn) "Karaoke On" else "Karaoke Off")
            .setIconResId(if (karaokeOn) R.drawable.ic_notif_karaoke_on else R.drawable.ic_notif_karaoke_off)
            .setSessionCommand(SessionCommand(CMD_TOGGLE_KARAOKE, Bundle.EMPTY))
            .build()

        val speedBtn = CommandButton.Builder(CommandButton.ICON_UNDEFINED)
            .setDisplayName("Speed $speedLabel")
            .setIconResId(R.drawable.ic_notif_speed)
            .setSessionCommand(SessionCommand(CMD_CYCLE_SPEED, Bundle.EMPTY))
            .build()

        val shuffleBtn = CommandButton.Builder(
            if (player.shuffleModeEnabled) CommandButton.ICON_SHUFFLE_ON else CommandButton.ICON_SHUFFLE_OFF
        )
            .setDisplayName(if (player.shuffleModeEnabled) "Shuffle On" else "Shuffle Off")
            .setSessionCommand(SessionCommand(CMD_TOGGLE_SHUFFLE, Bundle.EMPTY))
            .build()

        val repeatIconConst = when (player.repeatMode) {
            Player.REPEAT_MODE_ONE -> CommandButton.ICON_REPEAT_ONE
            Player.REPEAT_MODE_ALL -> CommandButton.ICON_REPEAT_ALL
            else -> CommandButton.ICON_REPEAT_OFF
        }
        val repeatBtn = CommandButton.Builder(repeatIconConst)
            .setDisplayName("Repeat")
            .setSessionCommand(SessionCommand(CMD_CYCLE_REPEAT, Bundle.EMPTY))
            .build()

        runCatching {
            session.setCustomLayout(listOf(karaokeBtn, speedBtn, shuffleBtn, repeatBtn))
        }
    }

    private fun scheduleHealthyRetryBudgetReset() {
        healthyResetJob?.cancel()
        healthyResetJob = serviceScope.launch {
            delay(12_000L)
            if (::player.isInitialized && player.isPlaying) {
                streamRetryCount = 0
                prematureEndRetries = 0
            }
        }
    }

    private fun initWifiLock() {
        runCatching {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            } else {
                @Suppress("DEPRECATION")
                WifiManager.WIFI_MODE_FULL_HIGH_PERF
            }
            wifiLock = wm?.createWifiLock(mode, "bounze:stream_wifi_lock")?.apply {
                setReferenceCounted(false)
            }
        }
    }

    private fun acquireWifiLockIfNetworkStream() {
        val uriStr = player.currentMediaItem?.localConfiguration?.uri?.toString().orEmpty()
        if (uriStr.startsWith("http://") || uriStr.startsWith("https://")) {
            runCatching { if (wifiLock?.isHeld == false) wifiLock?.acquire() }
        }
    }

    private fun releaseWifiLock() {
        runCatching { if (wifiLock?.isHeld == true) wifiLock?.release() }
    }

    private fun startHeartbeatWatchdogIfNetworkStream() {
        val uriStr = player.currentMediaItem?.localConfiguration?.uri?.toString().orEmpty()
        if (!uriStr.startsWith("http://") && !uriStr.startsWith("https://")) return
        if (heartbeatWatchdogJob?.isActive == true) return

        heartbeatWatchdogJob = serviceScope.launch {
            var lastPos = -1L
            var frozenTicks = 0
            while (isActive && ::player.isInitialized) {
                delay(HEARTBEAT_INTERVAL_MS)
                if (!player.playWhenReady) {
                    frozenTicks = 0
                    continue
                }
                val curPos = player.currentPosition
                val isLive = player.isCurrentMediaItemLive
                if (!isLive && curPos == lastPos && player.playbackState != Player.STATE_ENDED) {
                    frozenTicks++
                    if (frozenTicks >= 2 && streamRetryCount < MAX_STREAM_RETRIES) {
                        frozenTicks = 0
                        streamRetryCount++
                        player.seekTo(curPos.coerceAtLeast(0L))
                        player.prepare()
                        player.playWhenReady = true
                    }
                } else {
                    frozenTicks = 0
                }
                lastPos = curPos
            }
        }
    }

    private fun stopHeartbeatWatchdog() {
        heartbeatWatchdogJob?.cancel()
        heartbeatWatchdogJob = null
    }

    private fun pushArtworkToSessionAndNotification() {
        if (!::player.isInitialized || !::sessionPlayer.isInitialized) return
        if (player.mediaItemCount == 0) return

        val baseTitle = player.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() } ?: "BOUNZE!"
        val baseArtist = player.mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() } ?: "Studio Audio"
        val artEntry = if (lockScreenShowArt) {
            resolveNotificationArtworkEntry(player, baseTitle, baseArtist)
        } else {
            null
        }
        sessionPlayer.updateArtworkBytes(artEntry?.jpegBytes)
        refreshSystemNotification()
    }

    private fun buildMediaStyleNotification(
        session: MediaSession,
        actionFactory: MediaNotification.ActionFactory?
    ): Notification {
        ensureNotificationChannel()
        ensureNotificationIcons()
        val p = player
        val isRadio = p.currentMediaItem?.mediaId?.startsWith("stream_") == true

        val baseTitle = p.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() } ?: "BOUNZE!"
        val baseArtist = p.mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() } ?: "Studio Audio"
        val albumTitle = p.mediaMetadata.albumTitle?.toString()?.takeIf { it.isNotBlank() }.orEmpty()

        val icyTitleSnap = liveIcySongTitle?.takeIf { it.isNotBlank() }
        val displayTitle = if (isRadio && icyTitleSnap != null) {
            icyTitleSnap
        } else {
            baseTitle
        }
        val displayArtist = if (isRadio && icyTitleSnap != null) {
            val icyArt = liveIcySongArtist?.takeIf { it.isNotBlank() }
            if (icyArt != null) "$icyArt · $baseTitle" else baseTitle
        } else if (albumTitle.isNotBlank() && !albumTitle.equals(baseTitle, ignoreCase = true)) {
            "$baseArtist · $albumTitle"
        } else {
            baseArtist
        }

        val subStatus = resolveSubStatusLabel(p, isRadio)

        val palette = OrngThemes.byId(activeThemeId)
        val artEntry = if (lockScreenShowArt) {
            resolveNotificationArtworkEntry(p, baseTitle, baseArtist)
        } else {
            null
        }
        val accentArgb = if (notificationColoredAccent) {
            artEntry?.accentArgb ?: palette.accent.toArgb()
        } else {
            palette.accent.toArgb()
        }

        val playPauseIcon = if (p.isPlaying) iconPause else iconPlay
        val repeatIcon = when (p.repeatMode) {
            Player.REPEAT_MODE_ONE -> iconRepeatOne
            Player.REPEAT_MODE_ALL -> iconRepeatAll
            else -> iconRepeatOff
        }
        val shuffleIcon = if (p.shuffleModeEnabled) iconShuffleOn else iconShuffleOff
        val karaokeActive = karaokeProcessor.getConfig().strength > 0.1f
        val karaokeIcon = if (karaokeActive) iconKaraokeOn else iconKaraokeOff
        val speedActive = abs(p.playbackParameters.speed - 1.0f) > 0.03f
        val speedIcon = if (speedActive) iconSpeedActive else iconSpeedNormal

        val watchActive = SmartwatchDisplayBridge.shouldApplyLiveBridge()
        val watchFmt = if (watchActive) lastWatchFormattedForNotif else null
        val notifTitle = if (watchFmt != null && SmartwatchDisplayBridge.config.value.displayMode == WatchDisplayMode.LIVE_LYRICS_SYNC) {
            watchFmt.title.ifBlank { displayTitle }
        } else {
            displayTitle
        }
        val notifText = if (watchFmt != null && SmartwatchDisplayBridge.config.value.displayMode == WatchDisplayMode.LIVE_LYRICS_SYNC) {
            watchFmt.artist.ifBlank { displayArtist }
        } else {
            displayArtist
        }

        val builder = NotificationCompat.Builder(this, NOTIF_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_brutal_play)
            .setContentTitle(notifTitle)
            .setContentText(notifText)
            .setColor(accentArgb)
            .setColorized(notificationColoredAccent)
            .setContentIntent(launchPendingIntent)
            .setDeleteIntent(buildServiceActionIntent(ACTION_NOTIF_STOP, 109))
            .setOngoing(p.isPlaying || keepPinnedWhenPaused)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        val richSubText = buildString {
            append("BOUNZE!")
            if (subStatus.isNotBlank()) append(" · ").append(subStatus)
            if (karaokeActive) append(" · KARAOKE")
            if (speedActive) append(" · ").append(String.format(Locale.US, "%.2gx", p.playbackParameters.speed))
        }
        builder.setSubText(richSubText)

        val watchArtBmp = if (watchActive && SmartwatchDisplayBridge.config.value.displayMode == WatchDisplayMode.LIVE_LYRICS_SYNC &&
            SmartwatchDisplayBridge.config.value.renderLyricsOnArt
        ) {
            lastWatchNotifBitmap?.takeIf { !it.isRecycled }
        } else null

        if (watchArtBmp != null) {
            builder.setLargeIcon(watchArtBmp)
        } else if (artEntry != null && !artEntry.bitmap.isRecycled) {
            val squareArt = if (artEntry.bitmap.width != artEntry.bitmap.height || artEntry.bitmap.width < 512) {
                runCatching { NeoBrutalNotificationArtFactory.cropSquareNotificationCover(artEntry.bitmap, 640) }
                    .getOrDefault(artEntry.bitmap)
            } else {
                artEntry.bitmap
            }
            if (!squareArt.isRecycled) {
                builder.setLargeIcon(squareArt)
            }
        }

        // Full 8-Action Studio Control Deck:
        // 0: Prev | 1: Rew10/Shuffle | 2: Play/Pause | 3: Fwd10/Repeat | 4: Next | 5: Karaoke | 6: Speed | 7: Stop
        if (actionFactory != null) {
            builder.addAction(
                actionFactory.createMediaAction(session, iconPrev, "Previous", Player.COMMAND_SEEK_TO_PREVIOUS)
            )
            builder.addAction(
                if (isRadio) {
                    NotificationCompat.Action.Builder(
                        shuffleIcon,
                        "Shuffle",
                        buildServiceActionIntent(ACTION_NOTIF_SHUFFLE, 106)
                    ).build()
                } else {
                    actionFactory.createMediaAction(session, iconRew, "Rewind 10s", Player.COMMAND_SEEK_BACK)
                }
            )
            builder.addAction(
                actionFactory.createMediaAction(
                    session,
                    playPauseIcon,
                    if (p.isPlaying) "Pause" else "Play",
                    Player.COMMAND_PLAY_PAUSE
                )
            )
            builder.addAction(
                if (isRadio) {
                    NotificationCompat.Action.Builder(
                        repeatIcon,
                        "Repeat",
                        buildServiceActionIntent(ACTION_NOTIF_REPEAT, 107)
                    ).build()
                } else {
                    actionFactory.createMediaAction(session, iconFwd, "Forward 10s", Player.COMMAND_SEEK_FORWARD)
                }
            )
            builder.addAction(
                actionFactory.createMediaAction(session, iconNext, "Next", Player.COMMAND_SEEK_TO_NEXT)
            )
            builder.addAction(
                NotificationCompat.Action.Builder(
                    karaokeIcon,
                    if (karaokeActive) "Karaoke On" else "Karaoke",
                    buildServiceActionIntent(ACTION_NOTIF_KARAOKE, 108)
                ).build()
            )
            builder.addAction(
                NotificationCompat.Action.Builder(
                    speedIcon,
                    String.format(Locale.US, "Speed %.2gx", p.playbackParameters.speed),
                    buildServiceActionIntent(ACTION_NOTIF_SPEED, 110)
                ).build()
            )
            builder.addAction(
                NotificationCompat.Action.Builder(
                    iconStop,
                    "Stop",
                    buildServiceActionIntent(ACTION_NOTIF_STOP, 109)
                ).build()
            )
        } else {
            builder.addAction(NotificationCompat.Action.Builder(iconPrev, "Previous", buildServiceActionIntent(ACTION_NOTIF_PREV, 101)).build())
            builder.addAction(NotificationCompat.Action.Builder(iconRew, "Rewind 10s", buildServiceActionIntent(ACTION_NOTIF_REW, 104)).build())
            builder.addAction(
                NotificationCompat.Action.Builder(
                    playPauseIcon,
                    if (p.isPlaying) "Pause" else "Play",
                    buildServiceActionIntent(ACTION_NOTIF_TOGGLE, 102)
                ).build()
            )
            builder.addAction(NotificationCompat.Action.Builder(iconFwd, "Forward 10s", buildServiceActionIntent(ACTION_NOTIF_FWD, 105)).build())
            builder.addAction(NotificationCompat.Action.Builder(iconNext, "Next", buildServiceActionIntent(ACTION_NOTIF_NEXT, 103)).build())
            builder.addAction(NotificationCompat.Action.Builder(karaokeIcon, "Karaoke", buildServiceActionIntent(ACTION_NOTIF_KARAOKE, 108)).build())
            builder.addAction(NotificationCompat.Action.Builder(speedIcon, "Speed", buildServiceActionIntent(ACTION_NOTIF_SPEED, 110)).build())
            builder.addAction(NotificationCompat.Action.Builder(iconStop, "Stop", buildServiceActionIntent(ACTION_NOTIF_STOP, 109)).build())
        }

        val mediaStyle = MediaStyleNotificationHelper.MediaStyle(session)
            .setShowActionsInCompactView(0, 2, 4)
        builder.setStyle(mediaStyle)

        val notif = builder.build()
        if (p.isPlaying) {
            notif.flags = notif.flags or Notification.FLAG_ONGOING_EVENT or Notification.FLAG_NO_CLEAR
        }
        return notif
    }

    private fun resolveSubStatusLabel(p: Player, isRadio: Boolean): String {
        val parts = mutableListOf<String>()
        if (isRadio) parts.add("LIVE RADIO")
        else if (p.playbackState == Player.STATE_BUFFERING) parts.add("BUFFERING…")
        if (abLoopStartMs >= 0L && abLoopEndMs > abLoopStartMs) parts.add("A-B LOOP")
        if (karaokeProcessor.getConfig().strength > 0.05f) {
            parts.add("KARAOKE ${(karaokeProcessor.getConfig().strength * 100).toInt()}%")
        }
        if (abs(p.playbackParameters.speed - 1.0f) > 0.03f) {
            parts.add(String.format(Locale.US, "%.2gx", p.playbackParameters.speed))
        }
        if (p.shuffleModeEnabled) parts.add("SHUFFLE")
        if (p.repeatMode == Player.REPEAT_MODE_ONE) parts.add("REPEAT 1")
        else if (p.repeatMode == Player.REPEAT_MODE_ALL) parts.add("REPEAT ALL")
        return parts.take(2).joinToString(" · ")
    }

    private fun ensureNotificationIcons() {
        if (iconsInitialized) return
        iconsInitialized = true
        iconPrev = IconCompat.createWithBitmap(renderNotificationGlyph(NotifGlyph.PREV))
        iconPlay = IconCompat.createWithBitmap(renderNotificationGlyph(NotifGlyph.PLAY))
        iconPause = IconCompat.createWithBitmap(renderNotificationGlyph(NotifGlyph.PAUSE))
        iconNext = IconCompat.createWithBitmap(renderNotificationGlyph(NotifGlyph.NEXT))
        iconRew = IconCompat.createWithBitmap(renderNotificationGlyph(NotifGlyph.REW10))
        iconFwd = IconCompat.createWithBitmap(renderNotificationGlyph(NotifGlyph.FWD10))
        iconRepeatOff = IconCompat.createWithBitmap(renderNotificationGlyph(NotifGlyph.REPEAT_OFF))
        iconRepeatAll = IconCompat.createWithBitmap(renderNotificationGlyph(NotifGlyph.REPEAT_ALL))
        iconRepeatOne = IconCompat.createWithBitmap(renderNotificationGlyph(NotifGlyph.REPEAT_ONE))
        iconShuffleOff = IconCompat.createWithBitmap(renderNotificationGlyph(NotifGlyph.SHUFFLE_OFF))
        iconShuffleOn = IconCompat.createWithBitmap(renderNotificationGlyph(NotifGlyph.SHUFFLE_ON))
        iconKaraokeOff = IconCompat.createWithBitmap(renderNotificationGlyph(NotifGlyph.KARAOKE_OFF))
        iconKaraokeOn = IconCompat.createWithBitmap(renderNotificationGlyph(NotifGlyph.KARAOKE_ON))
        iconSpeedNormal = IconCompat.createWithBitmap(renderNotificationGlyph(NotifGlyph.SPEED_NORMAL))
        iconSpeedActive = IconCompat.createWithBitmap(renderNotificationGlyph(NotifGlyph.SPEED_ACTIVE))
        iconStop = IconCompat.createWithBitmap(renderNotificationGlyph(NotifGlyph.STOP))
    }

    private fun renderNotificationGlyph(glyph: NotifGlyph): Bitmap {
        val s = 128
        val bmp = Bitmap.createBitmap((s).coerceAtLeast(1), (s).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val isDimmed = glyph == NotifGlyph.REPEAT_OFF ||
            glyph == NotifGlyph.SHUFFLE_OFF ||
            glyph == NotifGlyph.KARAOKE_OFF ||
            glyph == NotifGlyph.SPEED_NORMAL
        val baseAlpha = if (isDimmed) 150 else 255

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(baseAlpha, 255, 255, 255)
            style = Paint.Style.FILL
        }
        val innerStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(baseAlpha, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 8.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val cx = s * 0.5f
        val cy = s * 0.5f
        val r = s * 0.28f

        when (glyph) {
            NotifGlyph.PLAY -> {
                val path = Path().apply {
                    moveTo(cx - r * 0.62f, cy - r * 0.95f)
                    lineTo(cx + r * 0.98f, cy)
                    lineTo(cx - r * 0.62f, cy + r * 0.95f)
                    close()
                }
                c.drawPath(path, fillPaint)
            }

            NotifGlyph.PAUSE -> {
                val bw = r * 0.56f
                val gap = r * 0.34f
                val hh = r * 0.90f
                c.drawRoundRect(cx - gap * 0.5f - bw, cy - hh, cx - gap * 0.5f, cy + hh, 6f, 6f, fillPaint)
                c.drawRoundRect(cx + gap * 0.5f, cy - hh, cx + gap * 0.5f + bw, cy + hh, 6f, 6f, fillPaint)
            }

            NotifGlyph.PREV -> {
                val hh = r * 0.84f
                c.drawRoundRect(cx - r * 0.94f, cy - hh, cx - r * 0.58f, cy + hh, 5f, 5f, fillPaint)
                val path = Path().apply {
                    moveTo(cx - r * 0.44f, cy)
                    lineTo(cx + r * 0.92f, cy - hh)
                    lineTo(cx + r * 0.92f, cy + hh)
                    close()
                }
                c.drawPath(path, fillPaint)
            }

            NotifGlyph.NEXT -> {
                val hh = r * 0.84f
                c.drawRoundRect(cx + r * 0.58f, cy - hh, cx + r * 0.94f, cy + hh, 5f, 5f, fillPaint)
                val path = Path().apply {
                    moveTo(cx + r * 0.44f, cy)
                    lineTo(cx - r * 0.92f, cy - hh)
                    lineTo(cx - r * 0.92f, cy + hh)
                    close()
                }
                c.drawPath(path, fillPaint)
            }

            NotifGlyph.REW10 -> {
                val arcRect = RectF(cx - r * 0.92f, cy - r * 0.88f, cx + r * 0.92f, cy + r * 0.96f)
                c.drawArc(arcRect, -90f, 270f, false, innerStrokePaint)
                val head = Path().apply {
                    moveTo(cx - r * 0.12f, cy - r * 0.88f)
                    lineTo(cx + r * 0.42f, cy - r * 1.24f)
                    lineTo(cx + r * 0.42f, cy - r * 0.52f)
                    close()
                }
                c.drawPath(head, fillPaint)
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    textSize = r * 0.85f
                    textAlign = Paint.Align.CENTER
                    isFakeBoldText = true
                }
                c.drawText("10", cx, cy + r * 0.36f, txt)
            }

            NotifGlyph.FWD10 -> {
                val arcRect = RectF(cx - r * 0.92f, cy - r * 0.88f, cx + r * 0.92f, cy + r * 0.96f)
                c.drawArc(arcRect, -90f, -270f, false, innerStrokePaint)
                val head = Path().apply {
                    moveTo(cx + r * 0.12f, cy - r * 0.88f)
                    lineTo(cx - r * 0.42f, cy - r * 1.24f)
                    lineTo(cx - r * 0.42f, cy - r * 0.52f)
                    close()
                }
                c.drawPath(head, fillPaint)
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    textSize = r * 0.85f
                    textAlign = Paint.Align.CENTER
                    isFakeBoldText = true
                }
                c.drawText("10", cx, cy + r * 0.36f, txt)
            }

            NotifGlyph.REPEAT_OFF, NotifGlyph.REPEAT_ALL, NotifGlyph.REPEAT_ONE -> {
                c.drawRoundRect(cx - r * 0.88f, cy - r * 0.65f, cx + r * 0.88f, cy + r * 0.65f, 12f, 12f, innerStrokePaint)
                if (glyph == NotifGlyph.REPEAT_ONE) {
                    val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.WHITE
                        textSize = r * 0.95f
                        textAlign = Paint.Align.CENTER
                        isFakeBoldText = true
                    }
                    c.drawText("1", cx, cy + r * 0.32f, txt)
                } else if (glyph == NotifGlyph.REPEAT_ALL) {
                    c.drawCircle(cx, cy + r * 0.98f, 6.5f, fillPaint)
                }
            }

            NotifGlyph.SHUFFLE_OFF, NotifGlyph.SHUFFLE_ON -> {
                c.drawLine(cx - r * 0.85f, cy - r * 0.60f, cx + r * 0.85f, cy + r * 0.60f, innerStrokePaint)
                c.drawLine(cx - r * 0.85f, cy + r * 0.60f, cx + r * 0.85f, cy - r * 0.60f, innerStrokePaint)
                if (glyph == NotifGlyph.SHUFFLE_ON) {
                    c.drawCircle(cx, cy + r * 0.98f, 6.5f, fillPaint)
                }
            }

            NotifGlyph.KARAOKE_OFF, NotifGlyph.KARAOKE_ON -> {
                c.drawRoundRect(cx - r * 0.36f, cy - r * 0.95f, cx + r * 0.36f, cy + r * 0.08f, r * 0.36f, r * 0.36f, fillPaint)
                val cradle = RectF(cx - r * 0.68f, cy - r * 0.36f, cx + r * 0.68f, cy + r * 0.42f)
                c.drawArc(cradle, 0f, 180f, false, innerStrokePaint)
                c.drawLine(cx, cy + r * 0.42f, cx, cy + r * 0.86f, innerStrokePaint)
                c.drawLine(cx - r * 0.42f, cy + r * 0.86f, cx + r * 0.42f, cy + r * 0.86f, innerStrokePaint)
                if (glyph == NotifGlyph.KARAOKE_ON) {
                    c.drawCircle(cx + r * 0.72f, cy - r * 0.72f, 8.5f, fillPaint)
                }
            }

            NotifGlyph.SPEED_NORMAL, NotifGlyph.SPEED_ACTIVE -> {
                val dial = RectF(cx - r * 0.92f, cy - r * 0.70f, cx + r * 0.92f, cy + r * 1.14f)
                c.drawArc(dial, 180f, 180f, false, innerStrokePaint)
                c.drawLine(cx, cy + r * 0.28f, cx + r * 0.58f, cy - r * 0.32f, innerStrokePaint)
                c.drawCircle(cx, cy + r * 0.28f, 7f, fillPaint)
                if (glyph == NotifGlyph.SPEED_ACTIVE) {
                    c.drawCircle(cx + r * 0.75f, cy - r * 0.72f, 8f, fillPaint)
                }
            }

            NotifGlyph.STOP -> {
                val hh = r * 0.74f
                c.drawRoundRect(cx - hh, cy - hh, cx + hh, cy + hh, 8f, 8f, fillPaint)
            }
        }
        return bmp
    }

    private fun looksLikeRadioJingle(raw: String): Boolean {
        val low = raw.lowercase(Locale.US)
        return low.length < 4 ||
            low.contains("advert") ||
            low.contains("commercial") ||
            low.contains("station id") ||
            low.contains("www.") ||
            low.contains(".com") ||
            low.contains(".fm") ||
            low.startsWith("live ")
    }

    private fun refreshSystemNotification() {
        val session = mediaSession ?: return
        if (!::player.isInitialized || player.mediaItemCount == 0) return
        val notif = buildMediaStyleNotification(session, lastActionFactory)
        val cb = notificationChangedCallback
        if (cb != null) {
            runCatching { cb.onNotificationChanged(MediaNotification(NOTIF_ID, notif)) }
        } else {
            runCatching {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIF_ID, notif)
            }
        }
    }

    private fun resolveNotificationArtworkEntry(p: Player, title: String, artist: String): CachedArtEntry {
        val coverFile = File(cacheDir, "widget_cover_active.png")
        val artUri = p.mediaMetadata.artworkUri?.toString().orEmpty()
        val key = "$title|$artist|$artUri|${if (coverFile.exists()) coverFile.lastModified() else 0L}|$lockScreenBlurArt"
        artLruCache[key]?.let { cached ->
            if (!cached.bitmap.isRecycled) return cached
        }

        val rawBmp: Bitmap? = p.mediaMetadata.artworkData
            ?.takeIf { it.isNotEmpty() }
            ?.let { bytes -> runCatching { com.example.orng.audio.BounzeSafeBitmap.decodeByteArray(bytes, 512) }.getOrNull() }
            ?: decodeLocalArtUri(p.mediaMetadata.artworkUri)
            ?: coverFile.takeIf { it.exists() }
                ?.let { f -> runCatching { com.example.orng.audio.BounzeSafeBitmap.decodeFile(f.absolutePath, 512) }.getOrNull() }

        val entry = if (rawBmp != null && !rawBmp.isRecycled) {
            val cleanCover = renderFullBleedNotificationCover(rawBmp, ARTWORK_TARGET_PX)
            val accent = extractVibrantAccentArgb(cleanCover)
            val finalBmp = if (lockScreenBlurArt) subtleSoftFocus(cleanCover) else cleanCover
            CachedArtEntry(finalBmp, compressBitmapToJpeg(finalBmp), accent)
        } else {
            val fallback = renderFallbackStudioCover()
            CachedArtEntry(fallback, compressBitmapToJpeg(fallback), null)
        }

        artLruCache[key] = entry
        return entry
    }

    private fun compressBitmapToJpeg(bmp: Bitmap): ByteArray {
        val baos = ByteArrayOutputStream()
        runCatching { bmp.compress(Bitmap.CompressFormat.JPEG, 92, baos) }
        return baos.toByteArray()
    }

    private fun decodeLocalArtUri(artUri: Uri?): Bitmap? {
        if (artUri == null) return null
        val uriStr = artUri.toString()
        if (uriStr.startsWith("http://") || uriStr.startsWith("https://")) return null
        return runCatching {
            when {
                artUri.scheme == "file" && !artUri.path.isNullOrBlank() ->
                    com.example.orng.audio.BounzeSafeBitmap.decodeFile(artUri.path, 512)
                File(uriStr).exists() ->
                    com.example.orng.audio.BounzeSafeBitmap.decodeFile(uriStr, 512)
                else ->
                    contentResolver.openInputStream(artUri)?.use { com.example.orng.audio.BounzeSafeBitmap.decodeStream(it, 512) }
            }
        }.getOrNull()
    }

    private fun renderFullBleedNotificationCover(src: Bitmap, targetSize: Int): Bitmap {
        val w = src.width.coerceAtLeast(1)
        val h = src.height.coerceAtLeast(1)
        val minDim = min(w, h)
        val left = (w - minDim) / 2
        val top = (h - minDim) / 2

        val out = Bitmap.createBitmap((targetSize).coerceAtLeast(1), (targetSize).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        canvas.drawBitmap(
            src,
            Rect(left, top, left + minDim, top + minDim),
            Rect(0, 0, targetSize, targetSize),
            imgPaint
        )
        return out
    }

    private fun subtleSoftFocus(src: Bitmap): Bitmap {
        val mid = Bitmap.createScaledBitmap(src, 144, 144, true)
        return com.example.orng.audio.BounzeSafeBitmap.createScaledBounded(mid, src.width, src.height, true, 512)
    }

    private fun extractVibrantAccentArgb(bmp: Bitmap): Int {
        val sample = Bitmap.createScaledBitmap(bmp, 16, 16, true)
        var bestColor = Color(0xFFCCFF00).toArgb()
        var bestScore = -1f
        val hsv = FloatArray(3)
        for (y in 0 until sample.height) {
            for (x in 0 until sample.width) {
                val px = sample.getPixel(x, y)
                android.graphics.Color.colorToHSV(px, hsv)
                val sat = hsv[1]
                val valLum = hsv[2]
                val score = sat * 1.45f - abs(valLum - 0.52f)
                if (score > bestScore && valLum in 0.24f..0.82f) {
                    bestScore = score
                    bestColor = px
                }
            }
        }
        return bestColor
    }

    private fun preloadTrackArtworkAsync(mediaItem: MediaItem?) {
        val artUri = mediaItem?.mediaMetadata?.artworkUri ?: return
        val uriStr = artUri.toString()
        if (uriStr.isBlank()) return

        artworkLoadJob?.cancel()
        artworkLoadJob = serviceScope.launch(Dispatchers.IO) {
            val bytes: ByteArray? = when {
                uriStr.startsWith("http://") || uriStr.startsWith("https://") -> {
                    runCatching {
                        val req = Request.Builder()
                            .url(uriStr)
                            .header("User-Agent", STREAM_USER_AGENT)
                            .get()
                            .build()
                        streamOkHttpClient.newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) resp.body?.bytes() else null
                        }
                    }.getOrNull()
                }
                else -> {
                    runCatching {
                        contentResolver.openInputStream(artUri)?.use { inp ->
                            val baos = ByteArrayOutputStream()
                            inp.copyTo(baos)
                            baos.toByteArray()
                        }
                    }.getOrNull()
                }
            }
            if (bytes != null && bytes.isNotEmpty()) {
                val decoded = runCatching { com.example.orng.audio.BounzeSafeBitmap.decodeByteArray(bytes, 512) }.getOrNull()
                if (decoded != null) {
                    val outFile = File(cacheDir, "widget_cover_active.png")
                    runCatching {
                        FileOutputStream(outFile).use { fos ->
                            decoded.compress(Bitmap.CompressFormat.PNG, 100, fos)
                        }
                    }
                    withContext(Dispatchers.Main) {
                        invalidateArtCache()
                        pushArtworkToSessionAndNotification()
                    }
                }
            }
        }
    }

    private fun renderFallbackStudioCover(): Bitmap {
        val size = ARTWORK_TARGET_PX
        val bmp = Bitmap.createBitmap((size).coerceAtLeast(1), (size).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val palette = OrngThemes.byId(activeThemeId)
        val topCol = palette.accent.toArgb()
        val botCol = Color(0xFF14151E).toArgb()

        val grad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                intArrayOf(topCol, botCol),
                null,
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), grad)
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(125, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 18f
        }
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.34f, ringPaint)
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.22f, ringPaint)
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.08f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
        })
        return bmp
    }

    private fun invalidateArtCache() {
        artLruCache.clear()
    }

    private fun startWidgetProgressTicker() {
        if (widgetTickerJob?.isActive == true) return
        widgetTickerJob = serviceScope.launch {
            val pm = getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            while (isActive && ::player.isInitialized && player.isPlaying) {
                val interactive = pm == null || pm.isInteractive
                if (interactive) {
                    if (android.os.SystemClock.elapsedRealtime() >= widgetToggleLockUntilMs) {
                        syncWidgets(isPlaying = true, forceProgressTick = true)
                    }
                    delay(480L)
                } else {
                    // Screen is off: idle cheaply until the user wakes the screen
                    delay(2_500L)
                }
            }
        }
    }

    private fun stopWidgetProgressTicker() {
        widgetTickerJob?.cancel()
        widgetTickerJob = null
    }

    private fun startAbLoopMonitor() {
        if (abLoopMonitorJob?.isActive == true) return
        abLoopMonitorJob = serviceScope.launch {
            while (isActive && ::player.isInitialized) {
                val a = abLoopStartMs
                val b = abLoopEndMs
                if (a >= 0L && b > a + 400L && player.isPlaying) {
                    val pos = player.currentPosition
                    if (pos >= b || pos < a - 800L) {
                        player.seekTo(a)
                    }
                }
                delay(120L)
            }
        }
    }

    private fun stopAbLoopMonitor() {
        abLoopMonitorJob?.cancel()
        abLoopMonitorJob = null
    }

    private fun registerAudioRoutingReceiver() {
        if (routingReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            addAction(Intent.ACTION_HEADSET_PLUG)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(audioRoutingReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                (if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(audioRoutingReceiver, filter, android.content.Context.RECEIVER_NOT_EXPORTED) else registerReceiver(audioRoutingReceiver, filter))
            }
            routingReceiverRegistered = true
        }
    }

    private fun playWithOptionalFade() {
        fadeJob?.cancel()
        val ramp = fadePlayPauseMs.toLong()
        if (ramp < 40L) {
            player.volume = 1f
            player.play()
            return
        }
        fadeJob = serviceScope.launch {
            player.volume = 0.04f
            player.play()
            val steps = 12
            val stepDelay = (ramp / steps).coerceAtLeast(10L)
            for (s in 1..steps) {
                delay(stepDelay)
                val t = s.toFloat() / steps
                val sCurve = t * t * (3f - 2f * t)
                player.volume = sCurve.coerceIn(0.04f, 1f)
            }
            player.volume = 1f
        }
    }

    private fun pauseWithOptionalFade() {
        fadeJob?.cancel()
        val ramp = fadePlayPauseMs.toLong()
        if (ramp < 40L) {
            player.pause()
            player.volume = 1f
            return
        }
        fadeJob = serviceScope.launch {
            val startVol = player.volume.coerceIn(0.1f, 1f)
            val steps = 10
            val stepDelay = (ramp / steps).coerceAtLeast(10L)
            for (s in steps - 1 downTo 0) {
                delay(stepDelay)
                val t = s.toFloat() / steps
                val sCurve = t * t * (3f - 2f * t)
                player.volume = (startVol * sCurve).coerceAtLeast(0.02f)
            }
            player.pause()
            player.volume = startVol
        }
    }

    private fun fadeOutAndPause(durationMs: Long) {
        fadeJob?.cancel()
        fadeJob = serviceScope.launch {
            val startVol = player.volume.coerceIn(0.1f, 1f)
            val steps = 24
            val stepDelay = (durationMs / steps).coerceAtLeast(25L)
            for (s in steps - 1 downTo 0) {
                if (!player.isPlaying) break
                delay(stepDelay)
                val t = s.toFloat() / steps
                player.volume = (startVol * t * t).coerceAtLeast(0.01f)
            }
            player.pause()
            player.volume = startVol
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (::player.isInitialized) {
            when (intent?.action) {
                ACTION_NOTIF_PREV -> player.seekToPreviousMediaItem()
                ACTION_NOTIF_TOGGLE -> if (player.isPlaying) pauseWithOptionalFade() else playWithOptionalFade()
                ACTION_NOTIF_NEXT -> player.seekToNextMediaItem()
                ACTION_NOTIF_REW -> {
                    val target = (player.currentPosition - SEEK_STEP_MS).coerceAtLeast(0L)
                    player.seekTo(target)
                }
                ACTION_NOTIF_FWD -> {
                    val dur = player.duration.coerceAtLeast(1L)
                    val target = (player.currentPosition + SEEK_STEP_MS).coerceAtMost(dur)
                    player.seekTo(target)
                }
                ACTION_NOTIF_SHUFFLE -> {
                    player.shuffleModeEnabled = !player.shuffleModeEnabled
                    syncSessionCustomLayout()
                    refreshSystemNotification()
                }
                ACTION_NOTIF_REPEAT -> {
                    player.repeatMode = when (player.repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        else -> Player.REPEAT_MODE_OFF
                    }
                    syncSessionCustomLayout()
                    refreshSystemNotification()
                }
                ACTION_NOTIF_KARAOKE -> {
                    val cur = karaokeProcessor.getConfig().strength
                    karaokeProcessor.setStrength(if (cur > 0.1f) 0f else 1f)
                    syncSessionCustomLayout()
                    refreshSystemNotification()
                }
                ACTION_NOTIF_SPEED -> {
                    cyclePlaybackSpeed()
                }
                ACTION_NOTIF_STOP -> {
                    player.pause()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun buildServiceActionIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, OrngPlaybackService::class.java).setAction(action)
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                NOTIF_CHANNEL_ID,
                "BOUNZE! Now Playing",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Full-bleed HD album art & studio playback controls"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(ch)
        }
    }

    private fun syncWidgets(
        title: String? = null,
        artist: String? = null,
        isPlaying: Boolean = player.isPlaying,
        forceProgressTick: Boolean = false
    ) {
        val resolvedTitle = title?.takeIf { it.isNotBlank() }
            ?: liveIcySongTitle?.takeIf { it.isNotBlank() }
            ?: player.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() }
            ?: "No track loaded"
        val resolvedArtist = artist?.takeIf { it.isNotBlank() }
            ?: liveIcySongArtist?.takeIf { it.isNotBlank() }
            ?: player.mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() }
            ?: "Import music to start"

        val metadataChanged = resolvedTitle != lastSyncedTitle || resolvedArtist != lastSyncedArtist || isPlaying != lastSyncedPlaying
        if (!metadataChanged && !forceProgressTick) {
            return
        }
        lastSyncedTitle = resolvedTitle
        lastSyncedArtist = resolvedArtist
        lastSyncedPlaying = isPlaying

        val durMs = player.duration.coerceAtLeast(0L)
        val posMs = player.currentPosition.coerceAtLeast(0L)
        val liveProgressFrac = if (durMs > 0L) (posMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f) else -1f

        if (metadataChanged) {
            val currentArtEntry = runCatching {
                if (lockScreenShowArt) resolveNotificationArtworkEntry(player, resolvedTitle, resolvedArtist) else null
            }.getOrNull()

            runCatching {
                pushWatchLiveUpdate(forceImmediate = true)
            }
            runCatching {
                val mediaId = player.currentMediaItem?.mediaId.orEmpty()
                if (mediaId.isNotBlank() && resolvedTitle != "No track loaded") {
                    BounzeAppShortcutsManager.updateDynamicShortcuts(
                        context = applicationContext,
                        lastTrackId = mediaId,
                        lastTrackTitle = resolvedTitle,
                        lastTrackArtist = resolvedArtist,
                        lastTrackArtwork = currentArtEntry?.bitmap
                    )
                }
            }
        }
        serviceScope.launch(Dispatchers.IO) {
            runCatching {
                if (!metadataChanged && forceProgressTick) {
                    WidgetSyncManager.pushLiveLyricsAndProgress(
                        context = applicationContext,
                        isPlaying = isPlaying,
                        progressFrac = if (liveProgressFrac in 0f..1f) liveProgressFrac else 0f,
                        lyricCurrent = "",
                        lyricNext = ""
                    )
                } else {
                    WidgetSyncManager.syncFromService(
                        context = applicationContext,
                        title = resolvedTitle,
                        artist = resolvedArtist,
                        isPlaying = isPlaying,
                        progressFrac = liveProgressFrac
                    )
                }
            }
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = mediaSession?.player
        if (currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        if (activeServiceInstance === this) activeServiceInstance = null
        if (routingReceiverRegistered) {
            runCatching { unregisterReceiver(audioRoutingReceiver) }
            routingReceiverRegistered = false
        }
        retryJob?.cancel()
        healthyResetJob?.cancel()
        stopHeartbeatWatchdog()
        releaseWifiLock()
        fadeJob?.cancel()
        artworkLoadJob?.cancel()
        stopWidgetProgressTicker()
        stopAbLoopMonitor()
        serviceScope.cancel()
        invalidateArtCache()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        runCatching { streamOkHttpClient.connectionPool.evictAll() }
        AudioAnalysisBus.reset()
        SmartwatchDisplayBridge.release(applicationContext)
        super.onDestroy()
    }
}
