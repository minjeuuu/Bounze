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
import android.graphics.RectF
import android.graphics.Shader
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.AdaptiveTrackSelection
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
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
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.abs

@OptIn(UnstableApi::class)
class OrngPlaybackService : MediaSessionService() {

    companion object {
        const val CMD_UPDATE_DSP = "orng.UPDATE_DSP"
        const val CMD_SET_KARAOKE = "orng.SET_KARAOKE"
        const val CMD_SET_KARAOKE_PRESET = "orng.SET_KARAOKE_PRESET"
        const val CMD_REFRESH_NOTIFICATION = "orng.REFRESH_NOTIFICATION"
        const val CMD_SLEEP_FADE_STOP = "orng.SLEEP_FADE_STOP"
        const val CMD_SET_SPEED = "orng.SET_SPEED"
        const val CMD_SET_AB_LOOP = "orng.SET_AB_LOOP"
        const val CMD_CLEAR_AB_LOOP = "orng.CLEAR_AB_LOOP"
        const val CMD_SEEK_RELATIVE = "orng.SEEK_RELATIVE"

        const val ACTION_NOTIF_PREV = "com.example.orng.NOTIF_PREV"
        const val ACTION_NOTIF_TOGGLE = "com.example.orng.NOTIF_TOGGLE"
        const val ACTION_NOTIF_NEXT = "com.example.orng.NOTIF_NEXT"
        const val ACTION_NOTIF_REW = "com.example.orng.NOTIF_REW"
        const val ACTION_NOTIF_FWD = "com.example.orng.NOTIF_FWD"
        const val ACTION_NOTIF_STOP = "com.example.orng.NOTIF_STOP"

        private const val NOTIF_CHANNEL_ID = "bounze_media_playback_v3"
        private const val NOTIF_ID = 2026
        private const val MAX_STREAM_RETRIES = 4
        private const val SEEK_STEP_MS = 10_000L
        private const val STREAM_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"

        val karaokeProcessor = KaraokeVocalRemovalProcessor()
        val dspProcessor = OrngDspAudioProcessor()
    }

    private enum class BrutalNotifGlyph { PLAY, PAUSE, PREV, NEXT, REW10, FWD10 }

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private lateinit var streamOkHttpClient: OkHttpClient
    private lateinit var launchPendingIntent: PendingIntent
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var activeThemeId: String = "acid_lime_brutal"

    @Volatile
    private var keepPinnedWhenPaused: Boolean = true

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

    private var streamRetryCount = 0
    private var retryJob: Job? = null
    private var fadeJob: Job? = null
    private var widgetTickerJob: Job? = null
    private var abLoopMonitorJob: Job? = null
    private var artworkLoadJob: Job? = null

    private var lastSyncedTitle: String = ""
    private var lastSyncedArtist: String = ""
    private var lastSyncedPlaying: Boolean = false
    private var wasPausedByDisconnect: Boolean = false

    private var cachedArtKey: String = ""
    private var cachedArtBitmap: Bitmap? = null

    // Cached Neo-Brutalist notification button icons (rebuilt only on theme change)
    private var cachedButtonThemeKey: String = ""
    private var cachedPrevIcon: IconCompat? = null
    private var cachedPlayIcon: IconCompat? = null
    private var cachedPauseIcon: IconCompat? = null
    private var cachedNextIcon: IconCompat? = null
    private var cachedRewIcon: IconCompat? = null
    private var cachedFwdIcon: IconCompat? = null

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
                            delay(250L)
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
                            delay(450L)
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
        registerAudioRoutingReceiver()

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
                .setAllowAudioMixedMimeTypeAdaptiveness(true)
                .setAllowAudioMixedSampleRateAdaptiveness(true)
                .setAllowAudioMixedChannelCountAdaptiveness(true)
                .build()
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(18_000, 60_000, 1_000, 2_200)
            .setBackBuffer(8_000, true)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        streamOkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
            .build()

        val okHttpDataSourceFactory = OkHttpDataSource.Factory(streamOkHttpClient)
            .setUserAgent(STREAM_USER_AGENT)
            .setDefaultRequestProperties(
                mapOf(
                    "Icy-MetaData" to "1",
                    "Accept" to "*/*"
                )
            )
        val dataSourceFactory = DefaultDataSource.Factory(this, okHttpDataSourceFactory)

        player = ExoPlayer.Builder(this, renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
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

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        launchPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(launchPendingIntent)
            .setCallback(object : MediaSession.Callback {
                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle
                ): ListenableFuture<SessionResult> {
                    when (customCommand.customAction) {
                        CMD_REFRESH_NOTIFICATION -> {
                            invalidateArtCache()
                            refreshSystemNotification()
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
                        }

                        CMD_SET_KARAOKE_PRESET -> {
                            val presetId = args.getString("preset", "studio_pop")
                            karaokeProcessor.applyPreset(KaraokeStudioPreset.byId(presetId))
                        }

                        CMD_SET_SPEED -> {
                            val spd = args.getFloat("speed", 1f).coerceIn(0.5f, 2.5f)
                            val pitch = args.getFloat("pitch", 1f).coerceIn(0.5f, 2.0f)
                            player.playbackParameters = PlaybackParameters(spd, pitch)
                        }

                        CMD_SET_AB_LOOP -> {
                            abLoopStartMs = args.getLong("start_ms", -1L)
                            abLoopEndMs = args.getLong("end_ms", -1L)
                            if (abLoopStartMs >= 0L && abLoopEndMs > abLoopStartMs + 400L) {
                                startAbLoopMonitor()
                            } else {
                                stopAbLoopMonitor()
                            }
                        }

                        CMD_CLEAR_AB_LOOP -> {
                            abLoopStartMs = -1L
                            abLoopEndMs = -1L
                            stopAbLoopMonitor()
                        }

                        CMD_SEEK_RELATIVE -> {
                            val deltaMs = args.getLong("delta_ms", 0L)
                            val dur = player.duration.coerceAtLeast(1L)
                            val target = (player.currentPosition + deltaMs).coerceIn(0L, dur)
                            player.seekTo(target)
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

        // Native Media3 MediaStyle Notification Provider:
        // - Full-bleed album cover fills the entire notification background (like Spotify / YT Music)
        // - Native draggable seekbar synced directly to MediaSession & ExoPlayer
        // - Pinned at the top of the notification shade & Quick Settings while playing
        // - Custom Neo-Brutalist hard-shadow vector transport buttons
        setMediaNotificationProvider(object : MediaNotification.Provider {
            override fun createNotification(
                session: MediaSession,
                customLayout: ImmutableList<CommandButton>,
                actionFactory: MediaNotification.ActionFactory,
                onNotificationChangedCallback: MediaNotification.Provider.Callback
            ): MediaNotification {
                val notif = buildMediaStyleNotification(session, actionFactory)
                return MediaNotification(NOTIF_ID, notif)
            }

            override fun handleCustomCommand(
                session: MediaSession,
                action: String,
                extras: Bundle
            ): Boolean = false
        })

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    streamRetryCount = 0
                    wasPausedByDisconnect = false
                    startWidgetProgressTicker()
                    if (abLoopStartMs >= 0L && abLoopEndMs > abLoopStartMs + 400L) {
                        startAbLoopMonitor()
                    }
                } else {
                    AudioAnalysisBus.reset()
                    stopWidgetProgressTicker()
                    stopAbLoopMonitor()
                }
                refreshSystemNotification()
                syncWidgets(isPlaying = isPlaying)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    streamRetryCount = 0
                    refreshSystemNotification()
                } else if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
                    AudioAnalysisBus.reset()
                    stopWidgetProgressTicker()
                    stopAbLoopMonitor()
                    refreshSystemNotification()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                retryJob?.cancel()
                streamRetryCount = 0
                abLoopStartMs = -1L
                abLoopEndMs = -1L
                stopAbLoopMonitor()
                invalidateArtCache()
                preloadTrackArtworkAsync(mediaItem)
                refreshSystemNotification()
                syncWidgets(
                    title = mediaItem?.mediaMetadata?.title?.toString(),
                    artist = mediaItem?.mediaMetadata?.artist?.toString(),
                    isPlaying = player.isPlaying
                )
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                invalidateArtCache()
                preloadTrackArtworkAsync(player.currentMediaItem)
                refreshSystemNotification()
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
                        if (rawTitle.isNotBlank()) {
                            val parts = rawTitle.split(" - ", limit = 2)
                            val icyArtist = if (parts.size == 2) parts[0].trim() else null
                            val icyTrack = if (parts.size == 2) parts[1].trim() else rawTitle
                            syncWidgets(
                                title = icyTrack,
                                artist = icyArtist ?: player.mediaMetadata.title?.toString(),
                                isPlaying = player.isPlaying
                            )
                            refreshSystemNotification()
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
                        delay(streamRetryCount * 1_100L)
                        if (isLive) {
                            player.seekToDefaultPosition()
                        } else if (resumePos > 0L) {
                            player.seekTo(resumePos)
                        }
                        player.prepare()
                        player.playWhenReady = true
                    }
                } else {
                    player.playWhenReady = false
                    refreshSystemNotification()
                    syncWidgets(isPlaying = false)
                }
            }
        })

        val prefs = OrngPreferences(applicationContext)
        serviceScope.launch {
            prefs.settingsFlow.collectLatest { settings ->
                val themeChanged = activeThemeId != settings.activeThemeId
                activeThemeId = settings.activeThemeId
                keepPinnedWhenPaused = settings.notificationKeepPinned
                headsetResumeOnConnect = settings.headsetResumeOnConnect
                headsetPauseOnDisconnect = settings.headsetPauseOnDisconnect
                bluetoothAutoPlay = settings.bluetoothAutoPlay
                fadePlayPauseMs = settings.fadePlayPauseMs.coerceIn(0, 1500)

                if (themeChanged) {
                    invalidateArtCache()
                    cachedButtonThemeKey = ""
                }

                karaokeProcessor.updateConfig { cur ->
                    cur.copy(
                        strength = settings.karaokeStrength.coerceIn(0f, 1f),
                        mode = when (settings.lyricsStyleMode.uppercase()) {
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
                    refreshSystemNotification()
                }
            }
        }
    }

    /**
     * Builds the native Android MediaStyle notification:
     * - Full-bleed album cover fills the entire background (no side cover).
     * - Interactive draggable seekbar natively synced to MediaSession.
     * - Pinned at the top of the notification shade & Quick Settings while playing.
     * - Custom Neo-Brutalist hard-shadow vector transport buttons.
     */
    private fun buildMediaStyleNotification(
        session: MediaSession,
        actionFactory: MediaNotification.ActionFactory?
    ): Notification {
        val p = session.player
        val title = p.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() } ?: "BOUNZE!"
        val artist = p.mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() } ?: "Studio Audio"
        val palette = OrngThemes.byId(activeThemeId)
        val artworkBmp = resolveNotificationArtwork(p, title, artist)
        ensureBrutalButtonIcons()

        val prevIcon = cachedPrevIcon ?: IconCompat.createWithResource(this, android.R.drawable.ic_media_previous)
        val playPauseIcon = (if (p.isPlaying) cachedPauseIcon else cachedPlayIcon)
            ?: IconCompat.createWithResource(this, if (p.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play)
        val nextIcon = cachedNextIcon ?: IconCompat.createWithResource(this, android.R.drawable.ic_media_next)
        val rewIcon = cachedRewIcon ?: IconCompat.createWithResource(this, android.R.drawable.ic_media_rew)
        val fwdIcon = cachedFwdIcon ?: IconCompat.createWithResource(this, android.R.drawable.ic_media_ff)

        val builder = NotificationCompat.Builder(this, NOTIF_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(artist)
            .setLargeIcon(artworkBmp)
            .setColor(palette.accent.toArgb())
            .setColorized(true)
            .setContentIntent(launchPendingIntent)
            .setOngoing(p.isPlaying || keepPinnedWhenPaused)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        if (actionFactory != null) {
            builder.addAction(actionFactory.createMediaAction(session, prevIcon, "Previous", Player.COMMAND_SEEK_TO_PREVIOUS))
            builder.addAction(actionFactory.createMediaAction(session, rewIcon, "Rewind 10s", Player.COMMAND_SEEK_BACK))
            builder.addAction(
                actionFactory.createMediaAction(
                    session,
                    playPauseIcon,
                    if (p.isPlaying) "Pause" else "Play",
                    Player.COMMAND_PLAY_PAUSE
                )
            )
            builder.addAction(actionFactory.createMediaAction(session, fwdIcon, "Forward 10s", Player.COMMAND_SEEK_FORWARD))
            builder.addAction(actionFactory.createMediaAction(session, nextIcon, "Next", Player.COMMAND_SEEK_TO_NEXT))
        } else {
            builder.addAction(NotificationCompat.Action.Builder(prevIcon, "Previous", buildServiceActionIntent(ACTION_NOTIF_PREV, 101)).build())
            builder.addAction(NotificationCompat.Action.Builder(rewIcon, "Rewind 10s", buildServiceActionIntent(ACTION_NOTIF_REW, 104)).build())
            builder.addAction(
                NotificationCompat.Action.Builder(
                    playPauseIcon,
                    if (p.isPlaying) "Pause" else "Play",
                    buildServiceActionIntent(ACTION_NOTIF_TOGGLE, 102)
                ).build()
            )
            builder.addAction(NotificationCompat.Action.Builder(fwdIcon, "Forward 10s", buildServiceActionIntent(ACTION_NOTIF_FWD, 105)).build())
            builder.addAction(NotificationCompat.Action.Builder(nextIcon, "Next", buildServiceActionIntent(ACTION_NOTIF_NEXT, 103)).build())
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

    private fun ensureBrutalButtonIcons() {
        val key = activeThemeId
        if (key == cachedButtonThemeKey && cachedPlayIcon != null) return
        cachedButtonThemeKey = key
        cachedPrevIcon = IconCompat.createWithBitmap(renderBrutalNotifGlyph(BrutalNotifGlyph.PREV, Color.White, Color(0xFF111111)))
        cachedPlayIcon = IconCompat.createWithBitmap(renderBrutalNotifGlyph(BrutalNotifGlyph.PLAY, Color(0xFFCCFF00), Color(0xFF111111)))
        cachedPauseIcon = IconCompat.createWithBitmap(renderBrutalNotifGlyph(BrutalNotifGlyph.PAUSE, Color(0xFFCCFF00), Color(0xFF111111)))
        cachedNextIcon = IconCompat.createWithBitmap(renderBrutalNotifGlyph(BrutalNotifGlyph.NEXT, Color.White, Color(0xFF111111)))
        cachedRewIcon = IconCompat.createWithBitmap(renderBrutalNotifGlyph(BrutalNotifGlyph.REW10, Color(0xFF7CD4FF), Color(0xFF111111)))
        cachedFwdIcon = IconCompat.createWithBitmap(renderBrutalNotifGlyph(BrutalNotifGlyph.FWD10, Color(0xFF7CD4FF), Color(0xFF111111)))
    }

    private fun renderBrutalNotifGlyph(glyph: BrutalNotifGlyph, fill: Color, ink: Color): Bitmap {
        val s = 96
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rect = RectF(8f, 8f, s - 14f, s - 14f)
        val radius = 20f

        // Neo-Brutalist hard offset shadow
        c.drawRoundRect(
            RectF(rect.left + 6f, rect.top + 6f, rect.right + 6f, rect.bottom + 6f),
            radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink.toArgb() }
        )
        c.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill.toArgb() })
        c.drawRoundRect(
            rect, radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ink.toArgb()
                style = Paint.Style.STROKE
                strokeWidth = 5f
            }
        )

        val cx = rect.centerX()
        val cy = rect.centerY()
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink.toArgb(); style = Paint.Style.FILL }

        when (glyph) {
            BrutalNotifGlyph.PLAY -> {
                val path = Path().apply {
                    moveTo(cx - 10f, cy - 16f)
                    lineTo(cx + 16f, cy)
                    lineTo(cx - 10f, cy + 16f)
                    close()
                }
                c.drawPath(path, p)
            }
            BrutalNotifGlyph.PAUSE -> {
                c.drawRoundRect(RectF(cx - 14f, cy - 15f, cx - 5f, cy + 15f), 3f, 3f, p)
                c.drawRoundRect(RectF(cx + 5f, cy - 15f, cx + 14f, cy + 15f), 3f, 3f, p)
            }
            BrutalNotifGlyph.PREV -> {
                c.drawRoundRect(RectF(cx - 18f, cy - 14f, cx - 12f, cy + 14f), 2f, 2f, p)
                val path = Path().apply {
                    moveTo(cx - 9f, cy)
                    lineTo(cx + 15f, cy - 14f)
                    lineTo(cx + 15f, cy + 14f)
                    close()
                }
                c.drawPath(path, p)
            }
            BrutalNotifGlyph.NEXT -> {
                c.drawRoundRect(RectF(cx + 12f, cy - 14f, cx + 18f, cy + 14f), 2f, 2f, p)
                val path = Path().apply {
                    moveTo(cx + 9f, cy)
                    lineTo(cx - 15f, cy - 14f)
                    lineTo(cx - 15f, cy + 14f)
                    close()
                }
                c.drawPath(path, p)
            }
            BrutalNotifGlyph.REW10 -> {
                val p1 = Path().apply { moveTo(cx - 16f, cy); lineTo(cx - 1f, cy - 12f); lineTo(cx - 1f, cy + 12f); close() }
                val p2 = Path().apply { moveTo(cx + 1f, cy); lineTo(cx + 16f, cy - 12f); lineTo(cx + 16f, cy + 12f); close() }
                c.drawPath(p1, p); c.drawPath(p2, p)
            }
            BrutalNotifGlyph.FWD10 -> {
                val p1 = Path().apply { moveTo(cx - 16f, cy - 12f); lineTo(cx - 1f, cy); lineTo(cx - 16f, cy + 12f); close() }
                val p2 = Path().apply { moveTo(cx + 1f, cy - 12f); lineTo(cx + 16f, cy); lineTo(cx + 1f, cy + 12f); close() }
                c.drawPath(p1, p); c.drawPath(p2, p)
            }
        }
        return bmp
    }

    private fun refreshSystemNotification() {
        val session = mediaSession ?: return
        if (!::player.isInitialized || player.mediaItemCount == 0) return
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIF_ID, buildMediaStyleNotification(session, null))
        }
    }

    private fun resolveNotificationArtwork(p: Player, title: String, artist: String): Bitmap {
        val coverFile = File(cacheDir, "widget_cover_active.png")
        val artUri = p.mediaMetadata.artworkUri?.toString().orEmpty()
        val key = "$title|$artist|$artUri|${if (coverFile.exists()) coverFile.lastModified() else 0L}|$activeThemeId"
        val cached = cachedArtBitmap
        if (key == cachedArtKey && cached != null && !cached.isRecycled) {
            return cached
        }

        val decoded: Bitmap? = p.mediaMetadata.artworkData
            ?.takeIf { it.isNotEmpty() }
            ?.let { bytes -> runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull() }
            ?: coverFile.takeIf { it.exists() }
                ?.let { f -> runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull() }

        val finalBmp = decoded ?: renderFallbackStudioCover(title, artist)
        cachedArtBitmap?.let { if (it !== finalBmp && !it.isRecycled) it.recycle() }
        cachedArtBitmap = finalBmp
        cachedArtKey = key
        return finalBmp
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
                val bmp = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
                if (bmp != null) {
                    val outFile = File(cacheDir, "widget_cover_active.png")
                    runCatching {
                        FileOutputStream(outFile).use { fos ->
                            bmp.compress(Bitmap.CompressFormat.PNG, 92, fos)
                        }
                    }
                    bmp.recycle()
                    withContext(Dispatchers.Main) {
                        invalidateArtCache()
                        refreshSystemNotification()
                    }
                }
            }
        }
    }

    private fun renderFallbackStudioCover(title: String, artist: String): Bitmap {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val palette = OrngThemes.byId(activeThemeId)
        val seed = abs((title + artist).hashCode())
        val topCol = if (seed % 2 == 0) palette.accent.toArgb() else Color(0xFFCCFF00).toArgb()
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
            color = android.graphics.Color.argb(95, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 10f
        }
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.30f, ringPaint)
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.08f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
        })
        return bmp
    }

    private fun invalidateArtCache() {
        cachedArtKey = ""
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
                description = "Pinned album-art media playback controls"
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
            ?: player.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() }
            ?: "No track loaded"
        val resolvedArtist = artist?.takeIf { it.isNotBlank() }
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
        fadeJob?.cancel()
        artworkLoadJob?.cancel()
        stopWidgetProgressTicker()
        stopAbLoopMonitor()
        serviceScope.cancel()
        cachedArtBitmap?.let { if (!it.isRecycled) it.recycle() }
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
