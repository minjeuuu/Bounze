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
import android.graphics.Typeface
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
import androidx.media3.datasource.okhttp.OkHttpDataSource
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
import com.example.orng.online.YouTubeChunkedDataSource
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
        const val CMD_SET_KARAOKE_PRESET = "orng.SET_KARAOKE_PRESET"
        const val CMD_CYCLE_KARAOKE_MODE = "orng.CYCLE_KARAOKE_MODE"
        const val CMD_REFRESH_NOTIFICATION = "orng.REFRESH_NOTIFICATION"
        const val CMD_SLEEP_FADE_STOP = "orng.SLEEP_FADE_STOP"
        const val CMD_SET_SPEED = "orng.SET_SPEED"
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
        const val ACTION_NOTIF_STOP = "com.example.orng.NOTIF_STOP"

        private const val NOTIF_CHANNEL_ID = "bounze_media_playback_v4"
        private const val NOTIF_ID = 2026
        private const val MAX_STREAM_RETRIES = 6
        private const val SEEK_STEP_MS = 10_000L
        private const val HEARTBEAT_INTERVAL_MS = 2_500L
        private const val ARTWORK_TARGET_PX = 384
        private const val ARTWORK_LRU_MAX = 6
        private const val MAX_BINDER_ARTWORK_BYTES = 180_000
        private const val STREAM_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"

        val karaokeProcessor = KaraokeVocalRemovalProcessor()
        val dspProcessor = OrngDspAudioProcessor()
    }

    private enum class NotifGlyph {
        PLAY, PAUSE, PREV, NEXT, REW10, FWD10, REPEAT_OFF, REPEAT_ALL, REPEAT_ONE, SHUFFLE_OFF, SHUFFLE_ON
    }

    private data class CachedArtEntry(
        val bitmap: Bitmap,
        val jpegBytes: ByteArray,
        val accentArgb: Int?
    )

    private inner class StyledMediaSessionPlayer(
        wrapped: ExoPlayer
    ) : ForwardingPlayer(wrapped) {

        private val sessionListeners = CopyOnWriteArraySet<Player.Listener>()

        @Volatile
        private var styledArtworkJpeg: ByteArray? = null

        override fun addListener(listener: Player.Listener) {
            sessionListeners.add(listener)
            super.addListener(listener)
        }

        override fun removeListener(listener: Player.Listener) {
            sessionListeners.remove(listener)
            super.removeListener(listener)
        }

        fun updateStyledArtworkBytes(bytes: ByteArray?) {
            styledArtworkJpeg = bytes?.takeIf { it.isNotEmpty() && it.size <= MAX_BINDER_ARTWORK_BYTES }
            val updatedMeta = runCatching { mediaMetadata }.getOrNull() ?: return
            sessionListeners.forEach { listener ->
                runCatching { listener.onMediaMetadataChanged(updatedMeta) }
            }
        }

        override fun getMediaMetadata(): MediaMetadata {
            val base = super.getMediaMetadata()
            val isRadio = super.getCurrentMediaItem()?.mediaId?.startsWith("stream_") == true
            val baseTitle = base.title?.toString()?.takeIf { it.isNotBlank() } ?: "BOUNZE!"
            val baseArtist = base.artist?.toString()?.takeIf { it.isNotBlank() } ?: "Studio Audio"

            val resolvedTitle = if (isRadio && !liveIcySongTitle.isNullOrBlank()) {
                liveIcySongTitle!!
            } else {
                baseTitle
            }
            val resolvedArtist = if (isRadio && !liveIcySongTitle.isNullOrBlank()) {
                val icyArt = liveIcySongArtist?.takeIf { it.isNotBlank() }
                if (icyArt != null) "$icyArt · $baseTitle" else baseTitle
            } else {
                baseArtist
            }

            val builder = base.buildUpon()
                .setTitle(resolvedTitle)
                .setArtist(resolvedArtist)

            if (lockScreenShowArt) {
                val bytes = styledArtworkJpeg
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
    private lateinit var sessionPlayer: StyledMediaSessionPlayer
    private lateinit var streamOkHttpClient: OkHttpClient
    private lateinit var launchPendingIntent: PendingIntent
    private var wifiLock: WifiManager.WifiLock? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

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
    private var heartbeatWatchdogJob: Job? = null
    private var fadeJob: Job? = null
    private var widgetTickerJob: Job? = null
    private var abLoopMonitorJob: Job? = null
    private var artworkLoadJob: Job? = null

    private var lastSyncedTitle: String = ""
    private var lastSyncedArtist: String = ""
    private var lastSyncedPlaying: Boolean = false
    private var wasPausedByDisconnect: Boolean = false

    private val artLruCache = object : LinkedHashMap<String, CachedArtEntry>(ARTWORK_LRU_MAX + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedArtEntry>?): Boolean {
            return size > ARTWORK_LRU_MAX
        }
    }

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
        ensureNotificationChannel()
        ensureNeoBrutalNotificationIcons()
        registerAudioRoutingReceiver()
        initWifiLock()

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(karaokeProcessor, dspProcessor))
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
            .connectionPool(ConnectionPool(16, 5, TimeUnit.MINUTES))
            .build()

        val okHttpDataSourceFactory = OkHttpDataSource.Factory(streamOkHttpClient)
            .setUserAgent(STREAM_USER_AGENT)
            .setDefaultRequestProperties(
                mapOf(
                    "Icy-MetaData" to "1",
                    "Accept" to "*/*",
                    "Accept-Encoding" to "identity"
                )
            )
        val chunkedHttpFactory = YouTubeChunkedDataSource.Factory(okHttpDataSourceFactory)
        val dataSourceFactory = DefaultDataSource.Factory(this, chunkedHttpFactory)

        val resilientErrorPolicy = object : DefaultLoadErrorHandlingPolicy(MAX_STREAM_RETRIES) {
            override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
                val base = super.getRetryDelayMsFor(loadErrorInfo)
                if (base == C.TIME_UNSET) {
                    return (loadErrorInfo.errorCount * 750L).coerceAtMost(4_500L)
                }
                return base.coerceAtMost(4_500L)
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

        StreamPlaybackModeController.applyToPlayer(player)
        sessionPlayer = StyledMediaSessionPlayer(player)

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
                        .add(SessionCommand(CMD_SET_KARAOKE_PRESET, Bundle.EMPTY))
                        .add(SessionCommand(CMD_CYCLE_KARAOKE_MODE, Bundle.EMPTY))
                        .add(SessionCommand(CMD_REFRESH_NOTIFICATION, Bundle.EMPTY))
                        .add(SessionCommand(CMD_SLEEP_FADE_STOP, Bundle.EMPTY))
                        .add(SessionCommand(CMD_SET_SPEED, Bundle.EMPTY))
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
                            pushStyledArtToSessionAndNotification()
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
                            invalidateArtCache()
                            pushStyledArtToSessionAndNotification()
                        }

                        CMD_SET_KARAOKE_PRESET -> {
                            val presetId = args.getString("preset", "studio_pop")
                            karaokeProcessor.applyPreset(KaraokeStudioPreset.byId(presetId))
                            invalidateArtCache()
                            pushStyledArtToSessionAndNotification()
                        }

                        CMD_CYCLE_KARAOKE_MODE -> {
                            val modes = KaraokeEngineMode.entries
                            val curMode = karaokeProcessor.getConfig().mode
                            val nextMode = modes[(modes.indexOf(curMode) + 1) % modes.size]
                            karaokeProcessor.setMode(nextMode)
                            invalidateArtCache()
                            pushStyledArtToSessionAndNotification()
                        }

                        CMD_SET_SPEED -> {
                            val spd = args.getFloat("speed", 1f).coerceIn(0.5f, 2.5f)
                            val pitch = args.getFloat("pitch", 1f).coerceIn(0.5f, 2.0f)
                            player.playbackParameters = PlaybackParameters(spd, pitch)
                            refreshSystemNotification()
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
                            refreshSystemNotification()
                        }

                        CMD_CYCLE_REPEAT -> {
                            player.repeatMode = when (player.repeatMode) {
                                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                else -> Player.REPEAT_MODE_OFF
                            }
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
                        refreshSystemNotification()
                        true
                    }
                    CMD_CYCLE_REPEAT -> {
                        session.player.repeatMode = when (session.player.repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                        refreshSystemNotification()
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
                    streamRetryCount = 0
                    wasPausedByDisconnect = false
                    startHeartbeatWatchdogIfNetworkStream()
                    startWidgetProgressTicker()
                    if (abLoopStartMs >= 0L && abLoopEndMs > abLoopStartMs + 400L) {
                        startAbLoopMonitor()
                    }
                } else {
                    AudioAnalysisBus.reset()
                    releaseWifiLock()
                    stopWidgetProgressTicker()
                    stopAbLoopMonitor()
                }
                refreshSystemNotification()
                syncWidgets(isPlaying = isPlaying)
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                refreshSystemNotification()
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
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
                        // Premature-EOF Guard: catch YouTube CDN dropping a stream mid-song!
                        val uriStr = player.currentMediaItem?.localConfiguration?.uri?.toString().orEmpty()
                        val isNet = uriStr.startsWith("http://") || uriStr.startsWith("https://")
                        val dur = player.duration
                        val pos = player.currentPosition
                        val isPrematureDrop = isNet && dur > 20_000L && pos in 3_000L..(dur - 6_500L)

                        if (isPrematureDrop && prematureEndRetries < 3) {
                            prematureEndRetries++
                            retryJob?.cancel()
                            retryJob = serviceScope.launch {
                                delay(450L)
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
                stopHeartbeatWatchdog()
                streamRetryCount = 0
                prematureEndRetries = 0
                abLoopStartMs = -1L
                abLoopEndMs = -1L
                liveIcySongTitle = null
                liveIcySongArtist = null
                stopAbLoopMonitor()
                StreamPlaybackModeController.applyToPlayer(player)
                pushStyledArtToSessionAndNotification()
                preloadTrackArtworkAsync(mediaItem)
                syncWidgets(
                    title = mediaItem?.mediaMetadata?.title?.toString(),
                    artist = mediaItem?.mediaMetadata?.artist?.toString(),
                    isPlaying = player.isPlaying
                )
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                pushStyledArtToSessionAndNotification()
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
                                syncWidgets(
                                    title = icyTrack,
                                    artist = icyArtist ?: player.mediaMetadata.title?.toString(),
                                    isPlaying = player.isPlaying
                                )
                                pushStyledArtToSessionAndNotification()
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

                if (isNetworkStream && streamRetryCount < MAX_STREAM_RETRIES) {
                    streamRetryCount++
                    val resumePos = player.currentPosition.coerceAtLeast(0L)
                    val isLive = player.isCurrentMediaItemLive
                    retryJob?.cancel()
                    retryJob = serviceScope.launch {
                        delay(streamRetryCount * 750L)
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

                if (visualChanged) {
                    invalidateArtCache()
                }

                karaokeProcessor.updateConfig { cur ->
                    cur.copy(
                        strength = settings.karaokeStrength.coerceIn(0f, 1f),
                        mode = when (settings.lyricsStyleMode.uppercase(Locale.US)) {
                            "GUIDE", "GUIDE_VOCAL" -> KaraokeEngineMode.GUIDE_VOCAL
                            "ACAPELLA", "VOCAL_ISOLATE" -> KaraokeEngineMode.VOCAL_ISOLATE
                            "DUET", "DUET_BALANCE" -> KaraokeEngineMode.DUET_BALANCE
                            else -> KaraokeEngineMode.INSTRUMENTAL
                        }
                    )
                }

                dspProcessor.updateConfig(
                    DspConfig(
                        eqEnabled = settings.eqEnabled,
                        preampDb = settings.eqPreampDb,
                        bandsDb = parseFloatList(settings.eqBandsJson, 10),
                        bassBoost = settings.bassBoostLevel,
                        stereoWidth = settings.stereoWidth,
                        autoPan8dSpeed = settings.autoPan8dSpeed,
                        balanceLr = settings.balanceLr,
                        monoDownmix = settings.monoDownmix,
                        karaokeStrength = 0f,
                        reverbPreset = settings.reverbPreset,
                        reverbWet = settings.reverbWet,
                        loudnessGainDb = if (settings.loudnessNormalize) 2.5f else 0f
                    )
                )
                player.skipSilenceEnabled = settings.skipSilence
                if (::player.isInitialized && player.mediaItemCount > 0) {
                    if (visualChanged) {
                        pushStyledArtToSessionAndNotification()
                    } else {
                        refreshSystemNotification()
                    }
                }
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

    /**
     * Continuous Playback Heartbeat Watchdog:
     * Monitors network streams every 2.5 s while `playWhenReady` is true. If `currentPosition`
     * silently freezes for two consecutive ticks (5 s), kicks a seamless prepare/seek recovery.
     */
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

    private fun pushStyledArtToSessionAndNotification() {
        if (!::player.isInitialized || !::sessionPlayer.isInitialized) return
        if (player.mediaItemCount == 0) return

        val baseTitle = player.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() } ?: "BOUNZE!"
        val baseArtist = player.mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() } ?: "Studio Audio"
        val artEntry = if (lockScreenShowArt) {
            resolveNotificationArtworkEntry(player, baseTitle, baseArtist)
        } else {
            null
        }
        sessionPlayer.updateStyledArtworkBytes(artEntry?.jpegBytes)
        refreshSystemNotification()
    }

    private fun buildMediaStyleNotification(
        session: MediaSession,
        actionFactory: MediaNotification.ActionFactory?
    ): Notification {
        ensureNotificationChannel()
        ensureNeoBrutalNotificationIcons()
        val p = player
        val isRadio = p.currentMediaItem?.mediaId?.startsWith("stream_") == true

        val baseTitle = p.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() } ?: "BOUNZE!"
        val baseArtist = p.mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() } ?: "Studio Audio"
        val albumTitle = p.mediaMetadata.albumTitle?.toString()?.takeIf { it.isNotBlank() }.orEmpty()

        val displayTitle = if (isRadio && !liveIcySongTitle.isNullOrBlank()) {
            liveIcySongTitle!!
        } else {
            baseTitle
        }
        val displayArtist = if (isRadio && !liveIcySongTitle.isNullOrBlank()) {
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
            palette.accent.toArgb()
        } else {
            artEntry?.accentArgb ?: palette.accent.toArgb()
        }

        val playPauseIcon = if (p.isPlaying) iconPause else iconPlay
        val repeatIcon = when (p.repeatMode) {
            Player.REPEAT_MODE_ONE -> iconRepeatOne
            Player.REPEAT_MODE_ALL -> iconRepeatAll
            else -> iconRepeatOff
        }
        val shuffleIcon = if (p.shuffleModeEnabled) iconShuffleOn else iconShuffleOff

        val builder = NotificationCompat.Builder(this, NOTIF_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_brutal_play)
            .setContentTitle(displayTitle)
            .setContentText(displayArtist)
            .setSubText(subStatus)
            .setColor(accentArgb)
            .setColorized(notificationColoredAccent)
            .setContentIntent(launchPendingIntent)
            .setDeleteIntent(buildServiceActionIntent(ACTION_NOTIF_STOP, 109))
            .setOngoing(p.isPlaying || keepPinnedWhenPaused)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        if (artEntry != null && !artEntry.bitmap.isRecycled) {
            builder.setLargeIcon(artEntry.bitmap)
        }

        if (actionFactory != null) {
            builder.addAction(
                actionFactory.createMediaAction(session, iconPrev, "Previous", Player.COMMAND_SEEK_TO_PREVIOUS)
            )
            if (isRadio) {
                builder.addAction(
                    NotificationCompat.Action.Builder(
                        shuffleIcon,
                        "Shuffle",
                        buildServiceActionIntent(ACTION_NOTIF_SHUFFLE, 106)
                    ).build()
                )
            } else {
                builder.addAction(
                    actionFactory.createMediaAction(session, iconRew, "Rewind 10s", Player.COMMAND_SEEK_BACK)
                )
            }
            builder.addAction(
                actionFactory.createMediaAction(
                    session,
                    playPauseIcon,
                    if (p.isPlaying) "Pause" else "Play",
                    Player.COMMAND_PLAY_PAUSE
                )
            )
            if (isRadio) {
                builder.addAction(
                    NotificationCompat.Action.Builder(
                        repeatIcon,
                        "Repeat",
                        buildServiceActionIntent(ACTION_NOTIF_REPEAT, 107)
                    ).build()
                )
            } else {
                builder.addAction(
                    actionFactory.createMediaAction(session, iconFwd, "Forward 10s", Player.COMMAND_SEEK_FORWARD)
                )
            }
            builder.addAction(
                actionFactory.createMediaAction(session, iconNext, "Next", Player.COMMAND_SEEK_TO_NEXT)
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

    private fun resolveSubStatusLabel(p: Player, isRadio: Boolean): String = when {
        isRadio -> "LIVE RADIO"
        p.playbackState == Player.STATE_BUFFERING -> "BUFFERING…"
        abLoopStartMs >= 0L && abLoopEndMs > abLoopStartMs -> "A-B LOOP"
        karaokeProcessor.getConfig().strength > 0.05f -> "KARAOKE ${(karaokeProcessor.getConfig().strength * 100).toInt()}%"
        abs(p.playbackParameters.speed - 1.0f) > 0.03f -> String.format(Locale.US, "%.2gx", p.playbackParameters.speed)
        else -> "BOUNZE! HI-FI"
    }

    private fun ensureNeoBrutalNotificationIcons() {
        if (iconsInitialized) return
        iconsInitialized = true
        iconPrev = IconCompat.createWithBitmap(renderNeoBrutalKeycapGlyph(NotifGlyph.PREV))
        iconPlay = IconCompat.createWithBitmap(renderNeoBrutalKeycapGlyph(NotifGlyph.PLAY))
        iconPause = IconCompat.createWithBitmap(renderNeoBrutalKeycapGlyph(NotifGlyph.PAUSE))
        iconNext = IconCompat.createWithBitmap(renderNeoBrutalKeycapGlyph(NotifGlyph.NEXT))
        iconRew = IconCompat.createWithBitmap(renderNeoBrutalKeycapGlyph(NotifGlyph.REW10))
        iconFwd = IconCompat.createWithBitmap(renderNeoBrutalKeycapGlyph(NotifGlyph.FWD10))
        iconRepeatOff = IconCompat.createWithBitmap(renderNeoBrutalKeycapGlyph(NotifGlyph.REPEAT_OFF))
        iconRepeatAll = IconCompat.createWithBitmap(renderNeoBrutalKeycapGlyph(NotifGlyph.REPEAT_ALL))
        iconRepeatOne = IconCompat.createWithBitmap(renderNeoBrutalKeycapGlyph(NotifGlyph.REPEAT_ONE))
        iconShuffleOff = IconCompat.createWithBitmap(renderNeoBrutalKeycapGlyph(NotifGlyph.SHUFFLE_OFF))
        iconShuffleOn = IconCompat.createWithBitmap(renderNeoBrutalKeycapGlyph(NotifGlyph.SHUFFLE_ON))
    }

    private fun renderNeoBrutalKeycapGlyph(glyph: NotifGlyph): Bitmap {
        val s = 128
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val isPrimary = glyph == NotifGlyph.PLAY || glyph == NotifGlyph.PAUSE
        val isDimmed = glyph == NotifGlyph.REPEAT_OFF || glyph == NotifGlyph.SHUFFLE_OFF
        val baseAlpha = if (isDimmed) 145 else 255

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(baseAlpha, 255, 255, 255)
            style = Paint.Style.FILL
        }
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(baseAlpha, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = if (isPrimary) 8.5f else 6.5f
            strokeCap = Paint.Cap.SQUARE
            strokeJoin = Paint.Join.MITER
        }
        val shadowLedgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(if (isDimmed) 100 else 210, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 7.5f
            strokeCap = Paint.Cap.SQUARE
        }
        val innerStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(baseAlpha, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 7.5f
            strokeCap = Paint.Cap.SQUARE
            strokeJoin = Paint.Join.MITER
        }

        val pad = if (isPrimary) 14f else 18f
        val shOff = 8f
        val keycap = RectF(pad, pad, s - pad - shOff, s - pad - shOff)
        val corner = if (isPrimary) 18f else 14f
        c.drawRoundRect(keycap, corner, corner, framePaint)

        c.drawLine(
            keycap.left + corner * 0.7f,
            keycap.bottom + shOff,
            keycap.right + shOff,
            keycap.bottom + shOff,
            shadowLedgePaint
        )
        c.drawLine(
            keycap.right + shOff,
            keycap.top + corner * 0.7f,
            keycap.right + shOff,
            keycap.bottom + shOff,
            shadowLedgePaint
        )

        val cx = keycap.centerX()
        val cy = keycap.centerY()
        val r = keycap.width() * 0.28f

        when (glyph) {
            NotifGlyph.PLAY -> {
                val path = Path().apply {
                    moveTo(cx - r * 0.62f, cy - r * 0.92f)
                    lineTo(cx + r * 0.98f, cy)
                    lineTo(cx - r * 0.62f, cy + r * 0.92f)
                    close()
                }
                c.drawPath(path, fillPaint)
            }

            NotifGlyph.PAUSE -> {
                val bw = r * 0.56f
                val gap = r * 0.30f
                val hh = r * 0.88f
                c.drawRect(cx - gap * 0.5f - bw, cy - hh, cx - gap * 0.5f, cy + hh, fillPaint)
                c.drawRect(cx + gap * 0.5f, cy - hh, cx + gap * 0.5f + bw, cy + hh, fillPaint)
            }

            NotifGlyph.PREV -> {
                val hh = r * 0.82f
                c.drawRect(cx - r * 0.94f, cy - hh, cx - r * 0.58f, cy + hh, fillPaint)
                val path = Path().apply {
                    moveTo(cx - r * 0.44f, cy)
                    lineTo(cx + r * 0.92f, cy - hh)
                    lineTo(cx + r * 0.92f, cy + hh)
                    close()
                }
                c.drawPath(path, fillPaint)
            }

            NotifGlyph.NEXT -> {
                val hh = r * 0.82f
                c.drawRect(cx + r * 0.58f, cy - hh, cx + r * 0.94f, cy + hh, fillPaint)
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
                c.drawRect(cx - r * 0.88f, cy - r * 0.65f, cx + r * 0.88f, cy + r * 0.65f, innerStrokePaint)
                if (glyph == NotifGlyph.REPEAT_ONE) {
                    val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.WHITE
                        textSize = r * 0.95f
                        textAlign = Paint.Align.CENTER
                        isFakeBoldText = true
                    }
                    c.drawText("1", cx, cy + r * 0.32f, txt)
                }
            }

            NotifGlyph.SHUFFLE_OFF, NotifGlyph.SHUFFLE_ON -> {
                c.drawLine(cx - r * 0.85f, cy - r * 0.60f, cx + r * 0.85f, cy + r * 0.60f, innerStrokePaint)
                c.drawLine(cx - r * 0.85f, cy + r * 0.60f, cx + r * 0.85f, cy - r * 0.60f, innerStrokePaint)
                if (glyph == NotifGlyph.SHUFFLE_ON) {
                    c.drawRect(cx - 5f, cy + r * 0.85f, cx + 5f, cy + r * 0.85f + 10f, fillPaint)
                }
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
        val isRadio = p.currentMediaItem?.mediaId?.startsWith("stream_") == true
        val badgeText = resolveSubStatusLabel(p, isRadio)
        val key = "$title|$artist|$artUri|${if (coverFile.exists()) coverFile.lastModified() else 0L}|$activeThemeId|$lockScreenBlurArt|$badgeText"
        artLruCache[key]?.let { cached ->
            if (!cached.bitmap.isRecycled) return cached
        }

        val rawBmp: Bitmap? = p.mediaMetadata.artworkData
            ?.takeIf { it.isNotEmpty() }
            ?.let { bytes -> runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull() }
            ?: decodeLocalArtUri(p.mediaMetadata.artworkUri)
            ?: coverFile.takeIf { it.exists() }
                ?.let { f -> runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull() }

        val entry = if (rawBmp != null && !rawBmp.isRecycled) {
            val styled = renderStyledNotificationCover(rawBmp, ARTWORK_TARGET_PX, badgeText)
            val accent = extractVibrantAccentArgb(styled)
            val finalBmp = if (lockScreenBlurArt) fastDownscaleBlur(styled) else styled
            CachedArtEntry(finalBmp, compressBitmapToJpeg(finalBmp), accent)
        } else {
            val fallback = renderFallbackStudioCover(title, artist, badgeText)
            CachedArtEntry(fallback, compressBitmapToJpeg(fallback), null)
        }

        artLruCache[key] = entry
        return entry
    }

    private fun compressBitmapToJpeg(bmp: Bitmap): ByteArray {
        val baos = ByteArrayOutputStream()
        runCatching { bmp.compress(Bitmap.CompressFormat.JPEG, 82, baos) }
        return baos.toByteArray()
    }

    private fun decodeLocalArtUri(artUri: Uri?): Bitmap? {
        if (artUri == null) return null
        val uriStr = artUri.toString()
        if (uriStr.startsWith("http://") || uriStr.startsWith("https://")) return null
        return runCatching {
            when {
                artUri.scheme == "file" && !artUri.path.isNullOrBlank() ->
                    BitmapFactory.decodeFile(artUri.path)
                File(uriStr).exists() ->
                    BitmapFactory.decodeFile(uriStr)
                else ->
                    contentResolver.openInputStream(artUri)?.use { BitmapFactory.decodeStream(it) }
            }
        }.getOrNull()
    }

    private fun renderStyledNotificationCover(
        src: Bitmap,
        targetSize: Int,
        badgeText: String
    ): Bitmap {
        val w = src.width.coerceAtLeast(1)
        val h = src.height.coerceAtLeast(1)
        val minDim = min(w, h)
        val left = (w - minDim) / 2
        val top = (h - minDim) / 2

        val palette = OrngThemes.byId(activeThemeId)
        val bgArgb = palette.bg.toArgb()
        val accentArgb = palette.accent.toArgb()
        val inkArgb = palette.ink.toArgb()

        val out = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        canvas.drawColor(bgArgb)

        val pad = targetSize * 0.055f
        val shadowOff = targetSize * 0.036f
        val artRect = RectF(pad, pad, targetSize - pad - shadowOff, targetSize - pad - shadowOff)
        val shadowRect = RectF(
            artRect.left + shadowOff,
            artRect.top + shadowOff,
            artRect.right + shadowOff,
            artRect.bottom + shadowOff
        )

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkArgb
            style = Paint.Style.FILL
        }
        canvas.drawRect(shadowRect, shadowPaint)

        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(
            src,
            Rect(left, top, left + minDim, top + minDim),
            Rect(artRect.left.toInt(), artRect.top.toInt(), artRect.right.toInt(), artRect.bottom.toInt()),
            imgPaint
        )

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb
            style = Paint.Style.STROKE
            strokeWidth = targetSize * 0.030f
        }
        canvas.drawRect(artRect, borderPaint)

        val cleanBadge = badgeText.take(14).uppercase(Locale.US)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(17, 17, 17)
            textSize = targetSize * 0.058f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val textW = textPaint.measureText(cleanBadge)
        val pillPadH = targetSize * 0.032f
        val pillH = targetSize * 0.11f
        val pillLeft = artRect.left + targetSize * 0.035f
        val pillBottom = artRect.bottom - targetSize * 0.035f
        val pillRect = RectF(pillLeft, pillBottom - pillH, pillLeft + textW + pillPadH * 2f, pillBottom)

        val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb
            style = Paint.Style.FILL
        }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = targetSize * 0.012f
        }
        canvas.drawRect(pillRect, pillFill)
        canvas.drawRect(pillRect, pillBorder)
        val textY = pillRect.centerY() - ((textPaint.descent() + textPaint.ascent()) / 2f)
        canvas.drawText(cleanBadge, pillRect.left + pillPadH, textY, textPaint)

        return out
    }

    private fun fastDownscaleBlur(src: Bitmap): Bitmap {
        val small = Bitmap.createScaledBitmap(src, 28, 28, true)
        return Bitmap.createScaledBitmap(small, src.width, src.height, true)
    }

    private fun extractVibrantAccentArgb(bmp: Bitmap): Int {
        val sample = Bitmap.createScaledBitmap(bmp, 12, 12, true)
        var bestColor = Color(0xFFCCFF00).toArgb()
        var bestScore = -1f
        val hsv = FloatArray(3)
        for (y in 0 until sample.height) {
            for (x in 0 until sample.width) {
                val px = sample.getPixel(x, y)
                android.graphics.Color.colorToHSV(px, hsv)
                val sat = hsv[1]
                val valLum = hsv[2]
                val score = sat * 1.4f - abs(valLum - 0.55f)
                if (score > bestScore && valLum in 0.22f..0.88f) {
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
                val decoded = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
                if (decoded != null) {
                    val outFile = File(cacheDir, "widget_cover_active.png")
                    runCatching {
                        FileOutputStream(outFile).use { fos ->
                            decoded.compress(Bitmap.CompressFormat.PNG, 92, fos)
                        }
                    }
                    withContext(Dispatchers.Main) {
                        invalidateArtCache()
                        pushStyledArtToSessionAndNotification()
                    }
                }
            }
        }
    }

    private fun renderFallbackStudioCover(title: String, artist: String, badgeText: String): Bitmap {
        val size = ARTWORK_TARGET_PX
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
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
            strokeWidth = 10f
        }
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.34f, ringPaint)
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.22f, ringPaint)
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.08f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
        })
        return renderStyledNotificationCover(bmp, size, badgeText)
    }

    private fun invalidateArtCache() {
        artLruCache.clear()
    }

    private fun startWidgetProgressTicker() {
        if (widgetTickerJob?.isActive == true) return
        widgetTickerJob = serviceScope.launch {
            while (isActive && ::player.isInitialized && player.isPlaying) {
                delay(4_000L)
                syncWidgets(isPlaying = true)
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
                registerReceiver(audioRoutingReceiver, filter)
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
                    refreshSystemNotification()
                }
                ACTION_NOTIF_REPEAT -> {
                    player.repeatMode = when (player.repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        else -> Player.REPEAT_MODE_OFF
                    }
                    refreshSystemNotification()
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
                description = "Full-bleed album art & studio playback controls"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(ch)
        }
    }

    private fun syncWidgets(
        title: String? = null,
        artist: String? = null,
        isPlaying: Boolean = player.isPlaying
    ) {
        val resolvedTitle = title?.takeIf { it.isNotBlank() }
            ?: liveIcySongTitle?.takeIf { it.isNotBlank() }
            ?: player.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() }
            ?: "No track loaded"
        val resolvedArtist = artist?.takeIf { it.isNotBlank() }
            ?: liveIcySongArtist?.takeIf { it.isNotBlank() }
            ?: player.mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() }
            ?: "Import music to start"

        if (resolvedTitle == lastSyncedTitle && resolvedArtist == lastSyncedArtist && isPlaying == lastSyncedPlaying) {
            return
        }
        lastSyncedTitle = resolvedTitle
        lastSyncedArtist = resolvedArtist
        lastSyncedPlaying = isPlaying

        serviceScope.launch {
            runCatching {
                WidgetSyncManager.syncFromService(
                    context = applicationContext,
                    title = resolvedTitle,
                    artist = resolvedArtist,
                    isPlaying = isPlaying
                )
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
        if (routingReceiverRegistered) {
            runCatching { unregisterReceiver(audioRoutingReceiver) }
            routingReceiverRegistered = false
        }
        retryJob?.cancel()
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
        super.onDestroy()
    }
}
