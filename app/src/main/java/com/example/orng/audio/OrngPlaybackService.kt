package com.example.orng.audio

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.annotation.OptIn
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
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.orng.data.OrngPreferences
import com.example.orng.data.parseFloatList
import com.example.orng.widgets.WidgetSyncManager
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
import java.util.concurrent.TimeUnit

@OptIn(UnstableApi::class)
class OrngPlaybackService : MediaSessionService() {

    companion object {
        const val CMD_UPDATE_DSP = "orng.UPDATE_DSP"
        private const val MAX_STREAM_RETRIES = 3
        private const val STREAM_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        val dspProcessor = OrngDspAudioProcessor()
    }

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private lateinit var streamOkHttpClient: OkHttpClient
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var streamRetryCount = 0
    private var retryJob: Job? = null
    private var lastSyncedTitle: String = ""
    private var lastSyncedArtist: String = ""
    private var lastSyncedPlaying: Boolean = false

    override fun onCreate() {
        super.onCreate()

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
                .setAllowAudioMixedMimeTypeSupport(true)
                .setAllowAudioMixedSampleRateSupport(true)
                .setAllowAudioMixedChannelCountSupport(true)
                .build()
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 18_000,
                /* maxBufferMs = */ 60_000,
                /* bufferForPlaybackMs = */ 1_000,
                /* bufferForPlaybackAfterRebufferMs = */ 2_200
            )
            .setBackBuffer(
                /* backBufferDurationMs = */ 8_000,
                /* retainBackBufferFromKeyframe = */ true
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        // HTTP/2 connection-pooled OkHttp client with full cross-protocol redirects & ICY metadata headers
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
                /* handleAudioFocus = */ true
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
                // Capture inline Shoutcast/Icecast live "Now Airing" titles directly from active radio streams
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
                    // Stay paused on the current item so OrngViewModel can run CDN URL refresh
                    player.playWhenReady = false
                    syncWidgets(isPlaying = false)
                }
            }
        })

        // Keep DSP & skip silence synced with DataStore preferences
        val prefs = OrngPreferences(applicationContext)
        serviceScope.launch {
            prefs.settingsFlow.collectLatest { settings ->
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
                        reverbPreset = settings.reverbPreset,
                        reverbWet = settings.reverbWet,
                        loudnessGainDb = if (settings.loudnessNormalize) 2.5f else 0f
                    )
                )
                player.skipSilenceEnabled = settings.skipSilence
            }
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
