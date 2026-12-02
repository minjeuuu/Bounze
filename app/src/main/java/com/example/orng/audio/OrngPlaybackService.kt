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
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import androidx.annotation.OptIn
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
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
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

@OptIn(UnstableApi::class)
class OrngPlaybackService : MediaSessionService() {

    companion object {
        const val CMD_UPDATE_DSP = "orng.UPDATE_DSP"
        const val CMD_SET_KARAOKE = "orng.SET_KARAOKE"
        const val CMD_REFRESH_NOTIFICATION = "orng.REFRESH_NOTIFICATION"
        const val CMD_SLEEP_FADE_STOP = "orng.SLEEP_FADE_STOP"

        private const val NOTIF_CHANNEL_ID = "bounze_brutal_playback"
        private const val NOTIF_ID = 2026

        private const val ACTION_NOTIF_PREV = "com.example.orng.NOTIF_PREV"
        private const val ACTION_NOTIF_TOGGLE = "com.example.orng.NOTIF_TOGGLE"
        private const val ACTION_NOTIF_NEXT = "com.example.orng.NOTIF_NEXT"

        private const val MAX_STREAM_RETRIES = 4
        private const val STREAM_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"

        val karaokeProcessor = KaraokeVocalRemovalProcessor()
        val dspProcessor = OrngDspAudioProcessor()
    }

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

    private var streamRetryCount = 0
    private var retryJob: Job? = null
    private var notifTickerJob: Job? = null
    private var fadeJob: Job? = null

    private var lastSyncedTitle: String = ""
    private var lastSyncedArtist: String = ""
    private var lastSyncedPlaying: Boolean = false
    private var wasPausedByDisconnect: Boolean = false

    // Cached artwork bitmaps to avoid repeated disk decoding on every 1.5s progress tick
    private var cachedArtSignature: String = ""
    private var cachedBgBitmap: Bitmap? = null
    private var cachedCoverBitmap: Bitmap? = null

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
                        playWithOptionalFade()
                    }
                }

                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1)
                    if (state == BluetoothProfile.STATE_DISCONNECTED && headsetPauseOnDisconnect && player.isPlaying) {
                        wasPausedByDisconnect = true
                        pauseWithOptionalFade()
                    } else if (state == BluetoothProfile.STATE_CONNECTED && bluetoothAutoPlay && player.mediaItemCount > 0 && !player.isPlaying) {
                        wasPausedByDisconnect = false
                        playWithOptionalFade()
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
                            refreshLiveNotification()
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
                        CMD_SLEEP_FADE_STOP -> {
                            val fadeMs = args.getLong("fade_ms", 8_000L).coerceIn(500L, 15_000L)
                            fadeOutAndPause(fadeMs)
                        }
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            })
            .build()

        setMediaNotificationProvider(object : MediaNotification.Provider {
            override fun createNotification(
                mediaSession: MediaSession,
                customLayout: ImmutableList<CommandButton>,
                actionFactory: MediaNotification.ActionFactory,
                onNotificationChangedCallback: MediaNotification.Provider.Callback
            ): MediaNotification {
                val notif = buildNowPlayingNotification(mediaSession.player)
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
                    startNotificationProgressTicker()
                } else {
                    AudioAnalysisBus.reset()
                    stopNotificationProgressTicker()
                }
                refreshLiveNotification()
                syncWidgets(isPlaying = isPlaying)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    streamRetryCount = 0
                    refreshLiveNotification()
                } else if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
                    AudioAnalysisBus.reset()
                    stopNotificationProgressTicker()
                    refreshLiveNotification()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                retryJob?.cancel()
                streamRetryCount = 0
                invalidateArtCache()
                refreshLiveNotification()
                syncWidgets(
                    title = mediaItem?.mediaMetadata?.title?.toString(),
                    artist = mediaItem?.mediaMetadata?.artist?.toString(),
                    isPlaying = player.isPlaying
                )
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                invalidateArtCache()
                refreshLiveNotification()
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
                            refreshLiveNotification()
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
                    refreshLiveNotification()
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
                }

                karaokeProcessor.updateConfig { cur ->
                    cur.copy(
                        strength = settings.karaokeStrength.coerceIn(0f, 1f),
                        mode = when (settings.lyricsStyleMode.uppercase()) {
                            "GUIDE", "GUIDE_VOCAL" -> KaraokeEngineMode.GUIDE_VOCAL
                            "ACAPELLA", "VOCAL_ISOLATE" -> KaraokeEngineMode.VOCAL_ISOLATE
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
                    refreshLiveNotification()
                }
            }
        }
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
            player.volume = 0.05f
            player.play()
            val steps = 10
            val stepDelay = (ramp / steps).coerceAtLeast(12L)
            for (s in 1..steps) {
                delay(stepDelay)
                player.volume = (s.toFloat() / steps).coerceIn(0.05f, 1f)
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
            val steps = 8
            val stepDelay = (ramp / steps).coerceAtLeast(12L)
            for (s in steps - 1 downTo 0) {
                delay(stepDelay)
                player.volume = (startVol * (s.toFloat() / steps)).coerceAtLeast(0.02f)
            }
            player.pause()
            player.volume = startVol
        }
    }

    private fun fadeOutAndPause(durationMs: Long) {
        fadeJob?.cancel()
        fadeJob = serviceScope.launch {
            val startVol = player.volume.coerceIn(0.1f, 1f)
            val steps = 20
            val stepDelay = (durationMs / steps).coerceAtLeast(30L)
            for (s in steps - 1 downTo 0) {
                if (!player.isPlaying) break
                delay(stepDelay)
                player.volume = (startVol * (s.toFloat() / steps)).coerceAtLeast(0.01f)
            }
            player.pause()
            player.volume = startVol
        }
    }

    private fun startNotificationProgressTicker() {
        if (notifTickerJob?.isActive == true) return
        notifTickerJob = serviceScope.launch {
            while (isActive && ::player.isInitialized && player.isPlaying) {
                delay(1_500L)
                refreshLiveNotification()
            }
        }
    }

    private fun stopNotificationProgressTicker() {
        notifTickerJob?.cancel()
        notifTickerJob = null
    }

    private fun invalidateArtCache() {
        cachedArtSignature = ""
    }

    private fun refreshLiveNotification() {
        if (!::player.isInitialized || player.mediaItemCount == 0) return
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIF_ID, buildNowPlayingNotification(player))
        }
    }

    private fun ensureNotificationArtBitmaps(accent: Color, fallbackBg: Color): Pair<Bitmap, Bitmap?> {
        val coverFile = File(cacheDir, "widget_cover_active.png")
        val sig = if (coverFile.exists()) "${coverFile.lastModified()}_${coverFile.length()}_$activeThemeId" else "none_$activeThemeId"
        val existingBg = cachedBgBitmap
        if (sig == cachedArtSignature && existingBg != null && !existingBg.isRecycled) {
            return existingBg to cachedCoverBitmap?.takeIf { !it.isRecycled }
        }

        val rawCoverBmp = if (coverFile.exists()) {
            runCatching { BitmapFactory.decodeFile(coverFile.absolutePath) }.getOrNull()
        } else null

        val nextBg = renderAlbumArtBackdropCard(rawCoverBmp, accent)
        val nextCover = renderNotifCoverBitmap(rawCoverBmp, Color(0xFF111111), fallbackBg)
        rawCoverBmp?.recycle()

        cachedBgBitmap?.let { if (!it.isRecycled) it.recycle() }
        cachedCoverBitmap?.let { if (!it.isRecycled) it.recycle() }
        cachedBgBitmap = nextBg
        cachedCoverBitmap = nextCover
        cachedArtSignature = sig

        return nextBg to nextCover
    }

    private fun buildNowPlayingNotification(p: Player): Notification {
        val title = p.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() } ?: "No Track Loaded"
        val artist = p.mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() } ?: "BOUNZE Studio"
        val isPlaying = p.isPlaying
        val dur = p.duration.coerceAtLeast(1L)
        val progress = if (p.duration > 0L) (p.currentPosition.toFloat() / dur).coerceIn(0f, 1f) else 0.04f

        val palette = OrngThemes.byId(activeThemeId)
        val (bgBmp, framedCover) = ensureNotificationArtBitmaps(palette.accent, palette.cardHighlight)

        val progBmp = renderNotifProgressBitmap(
            progress = progress,
            fill = Color(0xFFCCFF00),
            track = Color(0x55FFFFFF),
            border = Color(0xFF111111)
        )
        val prevBmp = renderNotifButtonBitmap(Color(0xEBFFFFFF), Color(0xFF111111), Color(0xFF111111), NotifGlyph.PREV)
        val playBmp = renderNotifButtonBitmap(Color(0xFFCCFF00), Color(0xFF111111), Color(0xFF111111), if (isPlaying) NotifGlyph.PAUSE else NotifGlyph.PLAY)
        val nextBmp = renderNotifButtonBitmap(Color(0xEBFFFFFF), Color(0xFF111111), Color(0xFF111111), NotifGlyph.NEXT)

        val views = RemoteViews(packageName, R.layout.notification_bounze_brutal).apply {
            setImageViewBitmap(R.id.notif_bg_canvas, bgBmp)
            setImageViewBitmap(R.id.notif_progress, progBmp)
            setImageViewBitmap(R.id.notif_prev, prevBmp)
            setImageViewBitmap(R.id.notif_play_pause, playBmp)
            setImageViewBitmap(R.id.notif_next, nextBmp)

            setTextViewText(R.id.notif_title, title)
            setTextColor(R.id.notif_title, Color.White.toArgb())

            setTextViewText(R.id.notif_artist, artist)
            setTextColor(R.id.notif_artist, Color(0xFFE2E4EE).toArgb())

            setOnClickPendingIntent(R.id.notif_prev, buildServiceActionIntent(ACTION_NOTIF_PREV, 101))
            setOnClickPendingIntent(R.id.notif_play_pause, buildServiceActionIntent(ACTION_NOTIF_TOGGLE, 102))
            setOnClickPendingIntent(R.id.notif_next, buildServiceActionIntent(ACTION_NOTIF_NEXT, 103))

            if (framedCover != null) {
                setImageViewBitmap(R.id.notif_cover, framedCover)
            }
        }

        val shouldPin = isPlaying || keepPinnedWhenPaused
        return NotificationCompat.Builder(this, NOTIF_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(artist)
            .setColor(palette.accent.toArgb())
            .setColorized(true)
            .setContentIntent(launchPendingIntent)
            .setCustomContentView(views)
            .setCustomBigContentView(views)
            .setOngoing(shouldPin)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    private enum class NotifGlyph { PLAY, PAUSE, PREV, NEXT }

    private fun renderAlbumArtBackdropCard(cover: Bitmap?, accent: Color): Bitmap {
        val w = 720
        val h = 216
        val radius = 34f
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())
        val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }

        c.save()
        c.clipPath(clipPath)

        if (cover != null) {
            val scale = maxOf(w.toFloat() / cover.width.coerceAtLeast(1), h.toFloat() / cover.height.coerceAtLeast(1))
            val scaledW = cover.width * scale
            val scaledH = cover.height * scale
            val dx = (w - scaledW) * 0.5f
            val dy = (h - scaledH) * 0.5f
            val m = Matrix().apply {
                postScale(scale, scale)
                postTranslate(dx, dy)
            }
            c.drawBitmap(cover, m, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

            val scrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(
                        android.graphics.Color.argb(180, 14, 15, 22),
                        android.graphics.Color.argb(148, 14, 15, 22),
                        android.graphics.Color.argb(205, 10, 11, 16)
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            c.drawRect(rect, scrim)
        } else {
            val grad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(Color(0xFF14151E).toArgb(), accent.copy(alpha = 0.35f).toArgb(), Color(0xFF101118).toArgb()),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            c.drawRect(rect, grad)
        }
        c.restore()

        c.drawRoundRect(
            RectF(2f, 2f, w - 2f, h - 2f),
            radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(72, 255, 255, 255)
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
        )
        return bmp
    }

    private fun renderNotifProgressBitmap(progress: Float, fill: Color, track: Color, border: Color): Bitmap {
        val w = 640
        val h = 28
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rect = RectF(4f, 7f, w - 4f, h - 7f)
        val frac = progress.coerceIn(0.03f, 1f)

        // Track background
        c.drawRoundRect(rect, 7f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = track.toArgb() })

        // Filled progress bar
        val fillRight = rect.left + rect.width() * frac
        c.drawRoundRect(
            RectF(rect.left, rect.top, fillRight, rect.bottom),
            7f, 7f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill.toArgb() }
        )

        // Neo-Brutalist crisp ink border around rail
        c.drawRoundRect(
            rect, 7f, 7f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = border.toArgb()
                style = Paint.Style.STROKE
                strokeWidth = 3.2f
            }
        )

        // Neo-Brutalist mechanical vertical thumb block
        val thumbW = 14f
        val tx = fillRight.coerceIn(rect.left + thumbW, rect.right - thumbW)
        c.drawRoundRect(
            RectF(tx - thumbW * 0.5f, 2f, tx + thumbW * 0.5f, h - 2f),
            4f, 4f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill.toArgb() }
        )
        c.drawRoundRect(
            RectF(tx - thumbW * 0.5f, 2f, tx + thumbW * 0.5f, h - 2f),
            4f, 4f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = border.toArgb()
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
        )
        return bmp
    }

    private fun renderNotifButtonBitmap(fill: Color, border: Color, glyphColor: Color, glyph: NotifGlyph): Bitmap {
        val s = 96
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = s / 2f
        val cy = s / 2f
        val rect = RectF(5f, 5f, s - 11f, s - 11f)
        val radius = 22f

        // Hard Neo-Brutalist offset shadow
        c.drawRoundRect(
            RectF(rect.left + 5f, rect.top + 5f, rect.right + 5f, rect.bottom + 5f),
            radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = border.toArgb() }
        )
        c.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill.toArgb() })
        c.drawRoundRect(
            rect, radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = border.toArgb()
                style = Paint.Style.STROKE
                strokeWidth = 4.5f
            }
        )

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = glyphColor.toArgb(); style = Paint.Style.FILL }
        when (glyph) {
            NotifGlyph.PLAY -> {
                val path = Path().apply { moveTo(cx - 10f, cy - 16f); lineTo(cx + 15f, cy - 2f); lineTo(cx - 10f, cy + 12f); close() }
                c.drawPath(path, p)
            }
            NotifGlyph.PAUSE -> {
                c.drawRoundRect(RectF(cx - 14f, cy - 16f, cx - 5f, cy + 12f), 3f, 3f, p)
                c.drawRoundRect(RectF(cx + 3f, cy - 16f, cx + 12f, cy + 12f), 3f, 3f, p)
            }
            NotifGlyph.PREV -> {
                c.drawRoundRect(RectF(cx - 17f, cy - 14f, cx - 11f, cy + 10f), 2f, 2f, p)
                val path = Path().apply { moveTo(cx - 9f, cy - 2f); lineTo(cx + 13f, cy - 14f); lineTo(cx + 13f, cy + 10f); close() }
                c.drawPath(path, p)
            }
            NotifGlyph.NEXT -> {
                c.drawRoundRect(RectF(cx + 8f, cy - 14f, cx + 14f, cy + 10f), 2f, 2f, p)
                val path = Path().apply { moveTo(cx + 6f, cy - 2f); lineTo(cx - 16f, cy - 14f); lineTo(cx - 16f, cy + 10f); close() }
                c.drawPath(path, p)
            }
        }
        return bmp
    }

    private fun renderNotifCoverBitmap(src: Bitmap?, border: Color, fallbackBg: Color): Bitmap? {
        if (src == null) return null
        val size = 144
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val scaled = Bitmap.createScaledBitmap(src, size - 8, size - 8, true)
        val rect = RectF(4f, 4f, size - 4f, size - 4f)
        val shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        shader.setLocalMatrix(Matrix().apply { setTranslate(4f, 4f) })
        c.drawRoundRect(rect, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fallbackBg.toArgb() })
        c.drawRoundRect(rect, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader })
        c.drawRoundRect(
            rect, 22f, 22f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = border.toArgb()
                style = Paint.Style.STROKE
                strokeWidth = 5.5f
            }
        )
        if (scaled !== src) scaled.recycle()
        return out
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_NOTIF_PREV -> if (::player.isInitialized) player.seekToPreviousMediaItem()
            ACTION_NOTIF_TOGGLE -> if (::player.isInitialized) {
                if (player.isPlaying) pauseWithOptionalFade() else playWithOptionalFade()
            }
            ACTION_NOTIF_NEXT -> if (::player.isInitialized) player.seekToNextMediaItem()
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
                description = "Pinned album-art playback controls"
                setShowBadge(false)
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
        stopNotificationProgressTicker()
        serviceScope.cancel()
        cachedBgBitmap?.let { if (!it.isRecycled) it.recycle() }
        cachedCoverBitmap?.let { if (!it.isRecycled) it.recycle() }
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
