package com.example.orng.audio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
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
import kotlinx.coroutines.launch
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

@OptIn(UnstableApi::class)
class OrngPlaybackService : MediaSessionService() {

    companion object {
        const val CMD_UPDATE_DSP = "orng.UPDATE_DSP"
        private const val NOTIF_CHANNEL_ID = "bounze_brutal_playback"
        private const val NOTIF_ID = 2026
        private const val ACTION_NOTIF_PREV = "com.example.orng.NOTIF_PREV"
        private const val ACTION_NOTIF_TOGGLE = "com.example.orng.NOTIF_TOGGLE"
        private const val ACTION_NOTIF_NEXT = "com.example.orng.NOTIF_NEXT"
        private const val MAX_STREAM_RETRIES = 3
        private const val STREAM_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        val dspProcessor = OrngDspAudioProcessor()
    }

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private lateinit var streamOkHttpClient: OkHttpClient
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var activeThemeId: String = "acid_lime_brutal"

    private var streamRetryCount = 0
    private var retryJob: Job? = null
    private var lastSyncedTitle: String = ""
    private var lastSyncedArtist: String = ""
    private var lastSyncedPlaying: Boolean = false

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(dspProcessor))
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
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(pendingIntent)
            .setCallback(object : MediaSession.Callback {
                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle
                ): ListenableFuture<SessionResult> {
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
                val p = mediaSession.player
                val title = p.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() } ?: "No Track Loaded"
                val artist = p.mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() } ?: "BOUNZE Studio"
                val isPlaying = p.isPlaying
                val dur = p.duration.coerceAtLeast(1L)
                val progress = if (p.duration > 0L) (p.currentPosition.toFloat() / dur).coerceIn(0f, 1f) else 0.35f

                val palette = OrngThemes.byId(activeThemeId)
                val bgBmp = renderNotifCardBitmap(palette.surface, palette.ink)
                val progBmp = renderNotifProgressBitmap(progress, palette.accent, palette.surface2, palette.ink)
                val prevBmp = renderNotifButtonBitmap(palette.surface2, palette.ink, palette.ink, NotifGlyph.PREV)
                val playBmp = renderNotifButtonBitmap(palette.accent, palette.ink, palette.onAccent, if (isPlaying) NotifGlyph.PAUSE else NotifGlyph.PLAY)
                val nextBmp = renderNotifButtonBitmap(palette.surface2, palette.ink, palette.ink, NotifGlyph.NEXT)

                val views = RemoteViews(packageName, R.layout.notification_bounze_brutal).apply {
                    setImageViewBitmap(R.id.notif_bg_canvas, bgBmp)
                    setImageViewBitmap(R.id.notif_progress, progBmp)
                    setImageViewBitmap(R.id.notif_prev, prevBmp)
                    setImageViewBitmap(R.id.notif_play_pause, playBmp)
                    setImageViewBitmap(R.id.notif_next, nextBmp)

                    setTextViewText(R.id.notif_title, title)
                    setTextColor(R.id.notif_title, palette.ink.toArgb())

                    setTextViewText(R.id.notif_artist, artist)
                    setTextColor(R.id.notif_artist, palette.inkMuted.toArgb())

                    setTextViewText(R.id.notif_badge, if (isPlaying) "BOUNZE! ON AIR" else "BOUNZE! PAUSED")
                    setInt(R.id.notif_badge, "setBackgroundColor", palette.cardHighlight.toArgb())
                    setTextColor(R.id.notif_badge, Color(0xFF111111).toArgb())

                    setOnClickPendingIntent(R.id.notif_prev, buildServiceActionIntent(ACTION_NOTIF_PREV, 101))
                    setOnClickPendingIntent(R.id.notif_play_pause, buildServiceActionIntent(ACTION_NOTIF_TOGGLE, 102))
                    setOnClickPendingIntent(R.id.notif_next, buildServiceActionIntent(ACTION_NOTIF_NEXT, 103))

                    val coverFile = File(cacheDir, "widget_cover_active.png")
                    val framedCover = renderNotifCoverBitmap(coverFile, palette.ink, palette.cardHighlight)
                    if (framedCover != null) {
                        setImageViewBitmap(R.id.notif_cover, framedCover)
                    }
                }

                val notif = NotificationCompat.Builder(this@OrngPlaybackService, NOTIF_CHANNEL_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(title)
                    .setContentText(artist)
                    .setColor(palette.accent.toArgb())
                    .setColorized(true)
                    .setContentIntent(pendingIntent)
                    .setCustomContentView(views)
                    .setCustomBigContentView(views)
                    .setOngoing(isPlaying)
                    .setOnlyAlertOnce(true)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .build()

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
                } else {
                    AudioAnalysisBus.reset()
                }
                syncWidgets(isPlaying = isPlaying)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    streamRetryCount = 0
                } else if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
                    AudioAnalysisBus.reset()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                retryJob?.cancel()
                streamRetryCount = 0
                syncWidgets(
                    title = mediaItem?.mediaMetadata?.title?.toString(),
                    artist = mediaItem?.mediaMetadata?.artist?.toString(),
                    isPlaying = player.isPlaying
                )
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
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
                    syncWidgets(isPlaying = false)
                }
            }
        })

        val prefs = OrngPreferences(applicationContext)
        serviceScope.launch {
            prefs.settingsFlow.collectLatest { settings ->
                activeThemeId = settings.activeThemeId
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
                        karaokeStrength = settings.karaokeStrength,
                        karaokeMode = settings.lyricsStyleMode.ifBlank { "Full" },
                        reverbPreset = settings.reverbPreset,
                        reverbWet = settings.reverbWet,
                        loudnessGainDb = if (settings.loudnessNormalize) 2.5f else 0f
                    )
                )
                player.skipSilenceEnabled = settings.skipSilence
            }
        }
    }

    private enum class NotifGlyph { PLAY, PAUSE, PREV, NEXT }

    private fun renderNotifCardBitmap(surface: Color, border: Color): Bitmap {
        val w = 720
        val h = 210
        val shadow = 10f
        val stroke = 6f
        val radius = 30f
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawRoundRect(
            RectF(shadow, shadow, w.toFloat(), h.toFloat()),
            radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = border.toArgb() }
        )
        val face = RectF(stroke * 0.5f, stroke * 0.5f, w - shadow - stroke * 0.5f, h - shadow - stroke * 0.5f)
        c.drawRoundRect(face, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = surface.toArgb() })
        c.drawRoundRect(
            face, radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = border.toArgb()
                style = Paint.Style.STROKE
                strokeWidth = stroke
            }
        )
        return bmp
    }

    private fun renderNotifProgressBitmap(progress: Float, fill: Color, track: Color, border: Color): Bitmap {
        val w = 640
        val h = 22
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rect = RectF(2f, 2f, w - 2f, h - 2f)
        val frac = progress.coerceIn(0.04f, 1f)
        c.drawRoundRect(rect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = track.toArgb() })
        c.drawRoundRect(
            RectF(rect.left, rect.top, rect.left + rect.width() * frac, rect.bottom),
            10f, 10f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill.toArgb() }
        )
        c.drawRoundRect(
            rect, 10f, 10f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = border.toArgb()
                style = Paint.Style.STROKE
                strokeWidth = 3.5f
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
        val r = s * 0.43f
        c.drawCircle(cx + 4f, cy + 4f, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = border.toArgb() })
        c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill.toArgb() })
        c.drawCircle(
            cx, cy, r,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = border.toArgb()
                style = Paint.Style.STROKE
                strokeWidth = 5f
            }
        )
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = glyphColor.toArgb(); style = Paint.Style.FILL }
        when (glyph) {
            NotifGlyph.PLAY -> {
                val path = Path().apply { moveTo(cx - 10f, cy - 16f); lineTo(cx + 16f, cy); lineTo(cx - 10f, cy + 16f); close() }
                c.drawPath(path, p)
            }
            NotifGlyph.PAUSE -> {
                c.drawRoundRect(RectF(cx - 13f, cy - 15f, cx - 4f, cy + 15f), 3f, 3f, p)
                c.drawRoundRect(RectF(cx + 4f, cy - 15f, cx + 13f, cy + 15f), 3f, 3f, p)
            }
            NotifGlyph.PREV -> {
                c.drawRoundRect(RectF(cx - 16f, cy - 13f, cx - 10f, cy + 13f), 2f, 2f, p)
                val path = Path().apply { moveTo(cx - 8f, cy); lineTo(cx + 14f, cy - 14f); lineTo(cx + 14f, cy + 14f); close() }
                c.drawPath(path, p)
            }
            NotifGlyph.NEXT -> {
                c.drawRoundRect(RectF(cx + 10f, cy - 13f, cx + 16f, cy + 13f), 2f, 2f, p)
                val path = Path().apply { moveTo(cx + 8f, cy); lineTo(cx - 14f, cy - 14f); lineTo(cx - 14f, cy + 14f); close() }
                c.drawPath(path, p)
            }
        }
        return bmp
    }

    private fun renderNotifCoverBitmap(file: File, border: Color, fallbackBg: Color): Bitmap? {
        if (!file.exists()) return null
        val src = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull() ?: return null
        val size = 144
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val scaled = Bitmap.createScaledBitmap(src, size - 8, size - 8, true)
        if (scaled !== src) src.recycle()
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
        scaled.recycle()
        return out
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_NOTIF_PREV -> if (::player.isInitialized) player.seekToPreviousMediaItem()
            ACTION_NOTIF_TOGGLE -> if (::player.isInitialized) {
                if (player.isPlaying) player.pause() else player.play()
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
                description = "Theme-matched Neo-Brutalist playback controls"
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
        retryJob?.cancel()
        serviceScope.cancel()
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
