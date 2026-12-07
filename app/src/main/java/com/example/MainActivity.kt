package com.example

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.SoundEffectConstants
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.CompositionLocalProvider
import com.example.orng.online.YtMusicItem
import com.example.orng.system.BounzeSystemActions
import com.example.orng.ui.BounzeSongDetectorModal
import com.example.orng.ui.LocalOrngVisualizerBackdropState
import com.example.orng.ui.OrngVisualizerBackdropState
import com.example.orng.ui.PowerampFullScreenVisualizerDialog
import kotlin.math.sqrt
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeMute
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.orng.OrngViewModel
import com.example.orng.audio.StreamPlaybackMode
import com.example.orng.audio.StreamPlaybackModeController
import com.example.orng.auth.GoogleAccountSnapshot
import com.example.orng.auth.GoogleAuthManager
import com.example.orng.data.TrackEntity
import com.example.orng.data.TrackSanitizer
import com.example.orng.lyrics.LrcParser
import com.example.orng.online.YouTubeMusicService
import com.example.orng.shortcuts.BounzeAppShortcutsManager
import com.example.orng.shortcuts.BounzeShortcutAction
import com.example.orng.ui.AudioSignalInfoDialog
import com.example.orng.ui.AuthSignInDialog
import com.example.orng.ui.BounzeAppIconManager
import com.example.orng.ui.BounzeCoachMarkOverlay
import com.example.orng.ui.BounzeCoachMarkStore
import com.example.orng.ui.BounzeMascotCanvas
import com.example.orng.ui.BounzeMascotNavPeek
import com.example.orng.ui.BounzeSplashScreen
import com.example.orng.ui.BounzyMood
import com.example.orng.ui.BrutalSlapStampOverlay
import com.example.orng.ui.BrutalistCommandPaletteOverlay
import com.example.orng.ui.BrutalistCreativeStudioScreen
import com.example.orng.ui.DspAndToolsScreen
import com.example.orng.ui.ExploreDestination
import com.example.orng.ui.ExploreStudioHub
import com.example.orng.ui.GenerativeAlbumCover
import com.example.orng.ui.LaunchWalkthroughScreen
import com.example.orng.ui.LibraryAndShelvesScreen
import com.example.orng.ui.MiniPlayerBar
import com.example.orng.ui.NativePictureInPictureHelper
import com.example.orng.ui.NativeStreamTheaterOverlay
import com.example.orng.ui.OrngBackdrop
import com.example.orng.ui.PlayerTabScreen
import com.example.orng.ui.QueueManagerFullScreen
import com.example.orng.ui.QuickJumpPaletteDialog
import com.example.orng.ui.RetroMuseIcons
import com.example.orng.ui.SearchTabScreen
import com.example.orng.ui.SettingsFullScreen
import com.example.orng.ui.SlapStampEvent
import com.example.orng.ui.TrackTagEditorDialog
import com.example.orng.ui.bouncyClick
import com.example.orng.ui.coachAnchor
import com.example.orng.visualizer.VisualizerRegistry
import com.example.ui.theme.ChromeStyle
import com.example.ui.theme.FontPairing
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

private data class NavDest(val label: String, val icon: ImageVector, val testTag: String)

class MainActivity : ComponentActivity() {
    private val viewModel: OrngViewModel by viewModels()
    private val volumePulseTrigger = mutableStateOf<Pair<Long, Boolean>?>(null)
    private val commandPaletteTrigger = mutableStateOf(0L)
    private val deviceVolumeState = mutableFloatStateOf(0.5f)
    private val deviceMutedState = mutableStateOf(false)
    private val isInPipModeState = mutableStateOf(false)
    private val authAccountState = mutableStateOf(GoogleAccountSnapshot())
    private val pendingShortcutActionState = mutableStateOf<Pair<Long, BounzeShortcutAction>?>(null)
    private val pendingSystemActionState = mutableStateOf<Pair<Long, String>?>(null)
    private val pendingPartyInviteState = mutableStateOf<Pair<Long, String>?>(null)

    private fun readSystemMusicVolume(): Pair<Float, Boolean> {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0.5f to false
        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVol)
        val isMuted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.isStreamMute(AudioManager.STREAM_MUSIC) || curVol == 0
        } else {
            curVol == 0
        }
        return (curVol.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f) to isMuted
    }

    private fun syncDeviceVolumeFromSystem() {
        val (frac, muted) = readSystemMusicVolume()
        deviceVolumeState.floatValue = frac
        deviceMutedState.value = muted
    }

    private fun setSystemMusicVolume(fraction: Float) {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val targetIndex = (fraction.coerceIn(0f, 1f) * maxVol).roundToInt().coerceIn(0, maxVol)
        runCatching {
            if (targetIndex > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && am.isStreamMute(AudioManager.STREAM_MUSIC)) {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
            }
            am.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
        }
        syncDeviceVolumeFromSystem()
    }

    private fun toggleSystemMusicMute() {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val currentlyMuted = am.isStreamMute(AudioManager.STREAM_MUSIC) || am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0
                if (currentlyMuted) {
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
                    if (am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) {
                        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                        am.setStreamVolume(AudioManager.STREAM_MUSIC, (maxVol * 0.35f).roundToInt().coerceAtLeast(1), 0)
                    }
                } else {
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, 0)
                }
            } else {
                val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                am.setStreamVolume(AudioManager.STREAM_MUSIC, if (cur > 0) 0 else (maxVol * 0.35f).roundToInt().coerceAtLeast(1), 0)
            }
        }
        syncDeviceVolumeFromSystem()
    }

    private fun handleIncomingIntent(incoming: Intent?) {
        if (incoming == null) return

        // Handle Quick Settings Tile & Android 11+ Device Controls actions
        when (incoming.action) {
            BounzeSystemActions.ACTION_OPEN_SONG_DETECTOR,
            BounzeSystemActions.ACTION_OPEN_FULLSCREEN_VIS,
            BounzeSystemActions.ACTION_TOGGLE_PLAYBACK,
            BounzeSystemActions.ACTION_TOGGLE_KARAOKE -> {
                pendingSystemActionState.value = System.nanoTime() to (incoming.action ?: "")
                return
            }
        }

        // Handle App Icon Long-Press & Pinned Home Screen Quick Shortcuts
        BounzeAppShortcutsManager.parseIntent(incoming)?.let { shortcutAction ->
            pendingShortcutActionState.value = System.nanoTime() to shortcutAction
            return
        }

        if (incoming.action == Intent.ACTION_SEND && incoming.type == "text/plain") {
            val sharedText = incoming.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
            if (sharedText.contains("bounze://party/", ignoreCase = true)) {
                pendingPartyInviteState.value = System.nanoTime() to sharedText
                return
            }
            if (sharedText.isNotBlank() && YouTubeMusicService.extractYouTubeVideoId(sharedText) != null) {
                runCatching {
                    viewModel.playYouTubeUrl(sharedText, openVideo = false) { _ ->
                        viewModel.showToast("Loaded shared stream!")
                    }
                }
                return
            }
        }

        val uri = incoming.data ?: return
        val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()

        if (scheme == "bounze" && uri.host.equals("party", ignoreCase = true)) {
            pendingPartyInviteState.value = System.nanoTime() to uri.toString()
            return
        }

        if (scheme == "bounze" || scheme == "com.anmnso.bounze") {
            val handled = GoogleAuthManager.handleOAuthCallbackUri(
                context = this,
                uri = uri,
                scope = lifecycleScope,
                onAuthSuccess = { snap ->
                    authAccountState.value = snap
                    val label = if (snap.hasYouTubeAccess) {
                        "YouTube Music linked as ${snap.displayName}!"
                    } else {
                        "Signed in as ${snap.displayName}!"
                    }
                    runCatching { viewModel.showToast(label) }
                }
            )
            if (handled) return
        }

        if (incoming.action == Intent.ACTION_VIEW && (scheme == "content" || scheme == "file")) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val uriLower = uri.toString().lowercase(Locale.US)
            val mimeLower = incoming.type?.lowercase(Locale.US).orEmpty()
            if (uriLower.contains(".bounzepack") || mimeLower == "application/octet-stream") {
                lifecycleScope.launch {
                    val imported = com.example.orng.system.LocalTrackLrcSharer.importBounzePackUri(this@MainActivity, uri)
                    if (imported != null) {
                        viewModel.importReceivedBounzePack(imported, playImmediately = true)
                    } else {
                        runCatching { viewModel.importFiles(listOf(uri)) }
                    }
                }
            } else {
                runCatching { viewModel.importFiles(listOf(uri)) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val videoActiveNow = NativePictureInPictureHelper.isTheaterVideoLive ||
            NativePictureInPictureHelper.isPlayerTabVideoActive
        NativePictureInPictureHelper.syncAutoEnterPiP(this, enabled = videoActiveNow)
        syncDeviceVolumeFromSystem()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        runCatching { handleIncomingIntent(intent) }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipModeState.value = isInPictureInPictureMode
        NativePictureInPictureHelper.isActivityInPipMode = isInPictureInPictureMode
        if (!isInPictureInPictureMode) {
            val videoActiveNow = NativePictureInPictureHelper.isTheaterVideoLive ||
                NativePictureInPictureHelper.isPlayerTabVideoActive
            NativePictureInPictureHelper.syncAutoEnterPiP(this, enabled = videoActiveNow)
        }
    }

    override fun onStop() {
        super.onStop()
        // If user leaves the app or turns off the screen while a video is playing (and not in PiP),
        // seamlessly continue the video's exact audio in the foreground OrngPlaybackService!
        val inPip = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) isInPictureInPictureMode else false
        if (!inPip && !isChangingConfigurations && com.example.orng.online.ActiveNativePlayerCoordinator.isVideoActivelyPlaying()) {
            runCatching { viewModel.continueVideoAudioInBackground(onlyIfPlaying = true) }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val session = runCatching { viewModel.nativeStreamSession.value }.getOrNull()
        val theaterVideoLive = session != null &&
            session.isTheaterOpen &&
            session.isVideoMode &&
            StreamPlaybackModeController.isVideoTheaterActive &&
            NativePictureInPictureHelper.isTheaterVideoLive
        val playerVideoLive = NativePictureInPictureHelper.isPlayerTabVideoActive
        if (theaterVideoLive || playerVideoLive) {
            NativePictureInPictureHelper.enterNativePiP(this, 16, 9)
        } else {
            NativePictureInPictureHelper.syncAutoEnterPiP(this, enabled = false)
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN -> {
                val isUp = keyCode == KeyEvent.KEYCODE_VOLUME_UP
                val longPressSkip = runCatching { viewModel.settings.value.gestureVolumeLongPressSkip }.getOrDefault(false)
                if (longPressSkip && event != null && event.repeatCount >= 5) {
                    if (event.repeatCount == 5) {
                        if (isUp) runCatching { viewModel.skipNext() } else runCatching { viewModel.skipPrevious() }
                    }
                    return true
                }
                val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                if (am != null) {
                    val direction = if (isUp) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                    runCatching {
                        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
                    }
                    syncDeviceVolumeFromSystem()
                    if (viewModel.playback.value.isMuted && !deviceMutedState.value) {
                        viewModel.toggleMute()
                    }
                    if (viewModel.playback.value.volume < 0.99f) {
                        viewModel.setVolume(1f)
                    }
                    volumePulseTrigger.value = System.nanoTime() to isUp
                    return true
                }
            }

            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK -> {
                runCatching { viewModel.togglePlayPause() }
                return true
            }

            KeyEvent.KEYCODE_MEDIA_NEXT -> {
                runCatching { viewModel.skipNext() }
                return true
            }

            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                runCatching { viewModel.skipPrevious() }
                return true
            }

            KeyEvent.KEYCODE_MEDIA_STOP -> {
                if (runCatching { viewModel.playback.value.isPlaying }.getOrDefault(false)) {
                    runCatching { viewModel.togglePlayPause() }
                }
                return true
            }

            KeyEvent.KEYCODE_K -> {
                if (event?.isCtrlPressed == true) {
                    commandPaletteTrigger.value = System.nanoTime()
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Persist uncaught runtime stack traces locally for instant on-device crash diagnosis
        val prevCrashHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
                val report = buildString {
                    append("TIME: ").append(stamp).append('\n')
                    append("THREAD: ").append(thread.name).append('\n')
                    append(throwable.stackTraceToString())
                }
                File(filesDir, "last_crash.txt").writeText(report)
            }
            prevCrashHandler?.uncaughtException(thread, throwable)
        }
        enableEdgeToEdge()
        syncDeviceVolumeFromSystem()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }

        handleIncomingIntent(intent)

        setContent {
            val vmResult = remember { runCatching { viewModel } }
            val vm = vmResult.getOrNull()
            if (vm == null) {
                val err = vmResult.exceptionOrNull()?.stackTraceToString() ?: "Unknown error"
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .statusBarsPadding()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "STARTUP CRASH:\n\n$err",
                        color = Color.White,
                        fontSize = 11.sp
                    )
                }
            } else {
                val windowSizeClass = calculateWindowSizeClass(this)
                val pulse by volumePulseTrigger
                val paletteTrigger by commandPaletteTrigger
                val deviceVol by deviceVolumeState
                val deviceMuted by deviceMutedState
                val inPip by isInPipModeState
                val account by authAccountState

                DisposableEffect(Unit) {
                    val receiver = object : BroadcastReceiver() {
                        override fun onReceive(ctx: Context?, intent: Intent?) {
                            syncDeviceVolumeFromSystem()
                        }
                    }
                    val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
                    ContextCompat.registerReceiver(
                        this@MainActivity,
                        receiver,
                        filter,
                        ContextCompat.RECEIVER_NOT_EXPORTED
                    )
                    onDispose {
                        runCatching { unregisterReceiver(receiver) }
                    }
                }

                RetroMuseRootApp(
                    vm = vm,
                    widthSizeClass = windowSizeClass.widthSizeClass,
                    volumePulse = pulse,
                    commandPaletteTrigger = paletteTrigger,
                    deviceVolume = deviceVol,
                    deviceMuted = deviceMuted,
                    onDeviceVolumeChange = { setSystemMusicVolume(it) },
                    onDeviceToggleMute = { toggleSystemMusicMute() },
                    isInPipMode = inPip,
                    account = account,
                    onAccountChanged = { authAccountState.value = it },
                    pendingShortcutAction = pendingShortcutActionState.value,
                    onShortcutActionConsumed = { pendingShortcutActionState.value = null },
                    pendingSystemAction = pendingSystemActionState.value,
                    onSystemActionConsumed = { pendingSystemActionState.value = null },
                    pendingPartyInvite = pendingPartyInviteState.value,
                    onPartyInviteConsumed = { pendingPartyInviteState.value = null }
                )
            }
        }
    }
}

@Composable
private fun RetroMuseRootApp(
    vm: OrngViewModel,
    widthSizeClass: WindowWidthSizeClass,
    volumePulse: Pair<Long, Boolean>? = null,
    commandPaletteTrigger: Long = 0L,
    deviceVolume: Float = 0.5f,
    deviceMuted: Boolean = false,
    onDeviceVolumeChange: (Float) -> Unit = {},
    onDeviceToggleMute: () -> Unit = {},
    isInPipMode: Boolean = false,
    account: GoogleAccountSnapshot = GoogleAccountSnapshot(),
    onAccountChanged: (GoogleAccountSnapshot) -> Unit = {},
    pendingShortcutAction: Pair<Long, BounzeShortcutAction>? = null,
    onShortcutActionConsumed: () -> Unit = {},
    pendingSystemAction: Pair<Long, String>? = null,
    onSystemActionConsumed: () -> Unit = {},
    pendingPartyInvite: Pair<Long, String>? = null,
    onPartyInviteConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val hostActivity = remember(context) { context as? Activity }
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(Unit) {
        if (!account.isSignedIn) {
            GoogleAuthManager.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { snap -> onAccountChanged(snap) },
                onUnauthenticated = {},
                scope = scope
            )
        }
        if (BounzeAppIconManager.isAutoTimeThemeEnabled(context)) {
            val hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val timeTheme = when (hr) {
                in 6..16 -> "acid_lime_brutal"
                in 17..19 -> "brodish_cream_poster"
                else -> "poweramp_dark_pro"
            }
            vm.selectTheme(timeTheme)
        }
    }

    val settings by vm.settings.collectAsStateWithLifecycle()
    val palette by vm.activePalette.collectAsStateWithLifecycle()
    val playback by vm.playback.collectAsStateWithLifecycle()
    val nativeStreamSession by vm.nativeStreamSession.collectAsStateWithLifecycle()
    val streamMode by StreamPlaybackModeController.mode.collectAsStateWithLifecycle()
    val isVideoTheaterVisible = nativeStreamSession.isTheaterOpen && streamMode == StreamPlaybackMode.VIDEO_THEATER

    val rawTracks by vm.tracks.collectAsStateWithLifecycle()
    val tracks = remember(rawTracks) { TrackSanitizer.filterCleanTracks(rawTracks) }
    val allLyrics by vm.allLyrics.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val playlistRefs by vm.playlistRefs.collectAsStateWithLifecycle()
    val shelves by vm.shelves.collectAsStateWithLifecycle()
    val shelfItems by vm.shelfItems.collectAsStateWithLifecycle()
    val shelfDecor by vm.shelfDecor.collectAsStateWithLifecycle()
    val companion by vm.companionState.collectAsStateWithLifecycle()
    val coinLedger by vm.coinLedger.collectAsStateWithLifecycle()
    val arcadeScores by vm.arcadeScores.collectAsStateWithLifecycle()
    val listeningEvents by vm.listeningEvents.collectAsStateWithLifecycle()
    val customThemes by vm.customThemes.collectAsStateWithLifecycle()
    val customEqPresets by vm.customEqPresets.collectAsStateWithLifecycle()
    val visPresets by vm.visualizerPresets.collectAsStateWithLifecycle()
    val widgetLayouts by vm.widgetLayouts.collectAsStateWithLifecycle()
    val visConfig by vm.visualizerConfig.collectAsStateWithLifecycle()
    val telemetry by vm.telemetry.collectAsStateWithLifecycle()
    val importProgress by vm.importProgress.collectAsStateWithLifecycle()
    val autoScanStatus by vm.autoScanStatus.collectAsStateWithLifecycle()
    val hasAudioPermission by vm.hasAudioPermission.collectAsStateWithLifecycle()
    val toastMsg by vm.toast.collectAsStateWithLifecycle()
    val companionSnapshot by vm.companionUiState.collectAsStateWithLifecycle()
    val lyricsFetchStatus by vm.lyricsFetchStatus.collectAsStateWithLifecycle()
    val offlineDownloads by vm.offlineDownloads.collectAsStateWithLifecycle()
    val activeDownloadTasks by vm.activeDownloadTasks.collectAsStateWithLifecycle()
    val pronunciationByTrack by vm.pronunciationByTrack.collectAsStateWithLifecycle()
    val youtubeFallbackEvent by vm.youtubeFallbackEvent.collectAsStateWithLifecycle()
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    val currentTrackId = playback.currentTrack?.id ?: ""
    val currentBookmarks by remember(currentTrackId) {
        vm.db.bookmarkDao().observeBookmarksForTrack(currentTrackId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val currentLyricsEntity = remember(currentTrackId, allLyrics) {
        allLyrics.firstOrNull { it.trackId == currentTrackId }
    }
    val activeLyricLine = remember(currentLyricsEntity, playback.positionMs) {
        currentLyricsEntity?.let { ent ->
            val parsed = LrcParser.parse(ent.lrcText, ent.translationText)
            val idx = LrcParser.activeLineIndex(parsed, playback.positionMs, ent.offsetMs)
            parsed.lines.getOrNull(idx)?.text.orEmpty()
        }.orEmpty()
    }

    val fontPairing = remember(settings.fontPairingId) {
        FontPairing.entries.firstOrNull { it.id == settings.fontPairingId } ?: FontPairing.AUTO_THEME
    }
    val equippedAccessories = remember(companion.equippedAccessoriesJson) {
        runCatching { Json.decodeFromString<List<String>>(companion.equippedAccessoriesJson).toSet() }
            .getOrDefault(emptySet())
    }
    val allGeomIds = remember { VisualizerRegistry.geometries.map { it.id }.toSet() }

    val visibleLibraryCategoriesOrdered = remember(settings.libraryVisibleCategoriesJson) {
        runCatching { Json.decodeFromString<List<String>>(settings.libraryVisibleCategoriesJson) }
            .getOrDefault(emptyList())
    }
    val visibleLibraryCategories = remember(visibleLibraryCategoriesOrdered) {
        visibleLibraryCategoriesOrdered.toSet()
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var exploreRequestedDestination by remember { mutableStateOf<ExploreDestination?>(null) }
    var isNowPlayingOpen by remember { mutableStateOf(false) }
    var nowPlayingInitialMode by remember { mutableStateOf("DECK") }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var settingsInitialCategory by remember { mutableStateOf<String?>(null) }
    var showQueueManager by remember { mutableStateOf(false) }
    var showAudioInfo by remember { mutableStateOf(false) }
    var showQuickJump by remember { mutableStateOf(false) }
    var showCommandPalette by remember { mutableStateOf(false) }
    var showCreativeStudio by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var creativeStudioTab by remember { mutableStateOf("RECEIPT") }
    var slapStampEvent by remember { mutableStateOf<SlapStampEvent?>(null) }
    var editingTrack by remember { mutableStateOf<TrackEntity?>(null) }
    var isNavBarVisible by remember { mutableStateOf(true) }
    var showSplash by remember { mutableStateOf(true) }
    var autoPopupReplay by remember { mutableStateOf<com.example.orng.ui.BounzeReplayAutoPopupScheduler.ReadyReplayTrigger?>(null) }
    var lastBackPressMs by remember { mutableLongStateOf(0L) }

    // Automatically pop up Weekly / Monthly / Quarterly / Yearly (December) Replay when ready
    LaunchedEffect(showSplash, settings.walkthroughCompleted, listeningEvents.size, isInPipMode) {
        if (!showSplash && settings.walkthroughCompleted && !isInPipMode && autoPopupReplay == null && listeningEvents.size >= 3) {
            kotlinx.coroutines.delay(900L)
            val ready = com.example.orng.ui.BounzeReplayAutoPopupScheduler.checkReadyReplay(context, listeningEvents)
            if (ready != null) {
                com.example.orng.ui.BounzeReplayAutoPopupScheduler.markShown(context, ready.periodKey)
                autoPopupReplay = ready
            }
        }
    }

    LaunchedEffect(commandPaletteTrigger) {
        if (commandPaletteTrigger > 0L) {
            showCommandPalette = !showCommandPalette
        }
    }

    var showGlobalSongDetector by remember { mutableStateOf(false) }
    var showGlobalFullScreenVis by remember { mutableStateOf(false) }
    var bounzeDropTrack by remember { mutableStateOf<TrackEntity?>(null) }
    var showBounzeDropModal by remember { mutableStateOf(false) }

    // Sync live playback state to Android 11+ Device Controls AND Catalog Floating Now Playing Bar
    LaunchedEffect(playback.currentTrack?.id, playback.currentTrack?.title, playback.currentTrack?.artUri, playback.isPlaying, settings.karaokeStrength) {
        val curTrack = playback.currentTrack
        BounzeSystemActions.liveTrackTitle = curTrack?.title ?: "BOUNZE! Hi-Fi Deck"
        BounzeSystemActions.liveTrackArtist = curTrack?.artist ?: "Ready to spin"
        BounzeSystemActions.liveIsPlaying = playback.isPlaying
        BounzeSystemActions.liveKaraokeOn = settings.karaokeStrength > 0.1f
        com.example.orng.online.CatalogNowPlayingBridge.publish(
            title = curTrack?.title.orEmpty(),
            artist = curTrack?.artist.orEmpty(),
            artworkUrl = curTrack?.artUri.orEmpty(),
            isPlaying = playback.isPlaying,
            togglePlayPause = { vm.togglePlayPause() },
            skipNext = { vm.nextTrack() },
            openNowPlaying = {
                nowPlayingInitialMode = "DECK"
                isNowPlayingOpen = true
            }
        )
    }

    // Handle Quick Settings Tile & Device Controls intents
    LaunchedEffect(pendingSystemAction?.first) {
        val act = pendingSystemAction?.second ?: return@LaunchedEffect
        when (act) {
            BounzeSystemActions.ACTION_OPEN_SONG_DETECTOR -> {
                showSplash = false
                showGlobalSongDetector = true
            }
            BounzeSystemActions.ACTION_OPEN_FULLSCREEN_VIS -> {
                showSplash = false
                showGlobalFullScreenVis = true
            }
            BounzeSystemActions.ACTION_TOGGLE_PLAYBACK -> {
                vm.togglePlayPause()
            }
            BounzeSystemActions.ACTION_TOGGLE_KARAOKE -> {
                val next = if (settings.karaokeStrength > 0.1f) 0f else 0.85f
                vm.setKaraokeStrength(next)
            }
        }
        onSystemActionConsumed()
    }

    // Real runtime wiring: Immersive Fullscreen setting
    LaunchedEffect(settings.immersiveFullscreen) {
        val window = hostActivity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (settings.immersiveFullscreen) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Real runtime wiring: Lock Screen Show-When-Locked setting
    LaunchedEffect(settings.lockScreenWakeOnTrack) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            hostActivity?.setShowWhenLocked(settings.lockScreenWakeOnTrack)
        }
    }

    // Real runtime wiring: Shake to Shuffle accelerometer listener
    DisposableEffect(settings.gestureShakeToShuffle) {
        if (!settings.gestureShakeToShuffle) {
            onDispose {}
        } else {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val accel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            var lastShakeMs = 0L
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent?) {
                    val vals = event?.values ?: return
                    val gForce = sqrt(vals[0] * vals[0] + vals[1] * vals[1] + vals[2] * vals[2]) / SensorManager.GRAVITY_EARTH
                    val now = System.currentTimeMillis()
                    if (gForce > 2.65f && now - lastShakeMs > 1_800L) {
                        lastShakeMs = now
                        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                        vm.skipNext()
                        vm.showToast("Shake-to-Shuffle: Next Track!")
                    }
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            if (sm != null && accel != null) {
                sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
            }
            onDispose {
                if (sm != null) runCatching { sm.unregisterListener(listener) }
            }
        }
    }

    var showCenteredVolumeHud by remember { mutableStateOf(false) }
    LaunchedEffect(volumePulse?.first) {
        if (volumePulse != null) {
            showCenteredVolumeHud = true
            delay(1800L)
            showCenteredVolumeHud = false
        }
    }

    LaunchedEffect(youtubeFallbackEvent?.first) {
        if (youtubeFallbackEvent != null && StreamPlaybackModeController.isVideoTheaterActive) {
            vm.openNativeStreamTheater(videoMode = true)
        }
    }

    // Execute App Icon Long-Press & Pinned Home Screen Quick Shortcuts immediately
    LaunchedEffect(pendingShortcutAction?.first, tracks.isNotEmpty()) {
        val action = pendingShortcutAction?.second ?: return@LaunchedEffect
        if (action is BounzeShortcutAction.PlayTrackById && tracks.isEmpty()) return@LaunchedEffect
        showSplash = false
        showSettingsDialog = false
        showQueueManager = false
        showCommandPalette = false
        showCreativeStudio = false
        showAuthDialog = false
        vm.closeNativeStreamTheater()
        when (action) {
            BounzeShortcutAction.PlayResume -> {
                if (playback.currentTrack != null) {
                    if (!playback.isPlaying) vm.togglePlayPause()
                } else if (tracks.isNotEmpty()) {
                    vm.playTrack(tracks.first(), tracks)
                }
                nowPlayingInitialMode = "DECK"
                isNowPlayingOpen = true
            }
            BounzeShortcutAction.OpenSearch -> {
                isNowPlayingOpen = false
                selectedTab = 2
                isNavBarVisible = true
            }
            BounzeShortcutAction.OpenKaraoke -> {
                if (playback.currentTrack == null && tracks.isNotEmpty()) {
                    vm.playTrack(tracks.first(), tracks)
                }
                vm.setKaraokeStrength(0.85f)
                nowPlayingInitialMode = "LYRICS"
                isNowPlayingOpen = true
            }
            BounzeShortcutAction.ShuffleAll -> {
                if (tracks.isNotEmpty()) {
                    val shuffled = tracks.shuffled()
                    vm.playTrack(shuffled.first(), shuffled)
                    nowPlayingInitialMode = "DECK"
                    isNowPlayingOpen = true
                } else {
                    vm.showToast("Import music to shuffle!")
                }
            }
            BounzeShortcutAction.OpenLiveRadio -> {
                isNowPlayingOpen = false
                exploreRequestedDestination = ExploreDestination.RADIO
                selectedTab = 3
                isNavBarVisible = true
            }
            is BounzeShortcutAction.PlayTrackById -> {
                val found = tracks.firstOrNull { it.id == action.trackId }
                if (found != null) {
                    vm.playTrack(found, tracks)
                    nowPlayingInitialMode = "DECK"
                    isNowPlayingOpen = true
                } else if (playback.currentTrack != null) {
                    if (!playback.isPlaying) vm.togglePlayPause()
                    nowPlayingInitialMode = "DECK"
                    isNowPlayingOpen = true
                }
            }
        }
        onShortcutActionConsumed()
    }

    fun triggerSlapStamp(label: String, color: Color = Color(0xFFCCFF00)) {
        slapStampEvent = SlapStampEvent(
            id = System.nanoTime(),
            text = label,
            bgColor = color
        )
    }

    val navBarScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -6f) {
                    isNavBarVisible = false
                } else if (available.y > 4f) {
                    isNavBarVisible = true
                }
                return Offset.Zero
            }
        }
    }

    var pendingTrimRange by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var pendingLrcExport by remember { mutableStateOf<String?>(null) }
    var pendingCardLines by remember { mutableStateOf<List<String>?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMsg?.id) {
        val msg = toastMsg ?: return@LaunchedEffect
        val res = snackbarHostState.showSnackbar(
            message = msg.text,
            actionLabel = msg.actionLabel,
            duration = SnackbarDuration.Short
        )
        if (res == SnackbarResult.ActionPerformed) msg.onAction?.invoke()
        vm.dismissToast()
    }

    val openFilesLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        vm.importFiles(uris)
    }

    val openFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
        if (treeUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            vm.importFolder(treeUri)
        }
    }

    val mediaPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        val audioPerm = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (results[audioPerm] == true) {
            vm.refreshAudioPermissionAndAutoScan()
        } else {
            vm.showToast("Audio permission denied — use Sync Folder or Files / Drive instead")
        }
    }

    val importFontLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importTtBluescreensFont(uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importBackup(uri)
    }

    val exportWavLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/wav")) { uri ->
        val range = pendingTrimRange
        if (uri != null && range != null) {
            vm.exportWavTrim(uri, range.first, range.second)
        }
        pendingTrimRange = null
    }

    val exportLrcLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val text = pendingLrcExport
        if (uri != null && text != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                }.onSuccess {
                    withContext(Dispatchers.Main) { vm.showToast("Exported .lrc file") }
                }.onFailure { err ->
                    withContext(Dispatchers.Main) { vm.showToast("LRC export failed: ${err.message}") }
                }
            }
        }
        pendingLrcExport = null
    }

    val exportCardLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        val lines = pendingCardLines
        if (uri != null && lines != null) {
            vm.exportLyricCard(uri, lines)
        }
        pendingCardLines = null
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportBackupJson(uri)
    }

    val exportZipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) vm.exportBackupZip(uri)
    }

    val coverPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val target = editingTrack ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val savedUri = runCatching {
                    val dir = File(context.filesDir, "covers").apply { mkdirs() }
                    val outFile = File(dir, "cover_${target.id}_${UUID.randomUUID().toString().take(6)}.jpg")
                    context.contentResolver.openInputStream(uri)?.use { inp ->
                        outFile.outputStream().use { inp.copyTo(it) }
                    }
                    android.net.Uri.fromFile(outFile).toString()
                }.getOrNull()
                if (savedUri != null) {
                    withContext(Dispatchers.Main) {
                        val updated = target.copy(artUri = savedUri)
                        editingTrack = updated
                        vm.updateTrackMetadata(updated)
                    }
                }
            }
        }
    }

    fun requestScanWithPermission() {
        val audioPerm = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        val audioGranted = ContextCompat.checkSelfPermission(context, audioPerm) == PackageManager.PERMISSION_GRANTED
        val imagesGranted = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
        if (audioGranted && imagesGranted) {
            vm.scanDeviceMusic()
        } else {
            val perms = buildList {
                add(audioPerm)
                if (Build.VERSION.SDK_INT >= 33) {
                    add(Manifest.permission.READ_MEDIA_IMAGES)
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            mediaPermLauncher.launch(perms)
        }
    }

    fun playClickFeedback() {
        if (settings.tactileUiSounds) {
            view.playSoundEffect(SoundEffectConstants.CLICK)
        }
    }

    val destinations = remember {
        listOf(
            NavDest("Library", RetroMuseIcons.NavLibraryGrid, "nav_library"),
            NavDest("Equalizer", RetroMuseIcons.NavEqualizerBars, "nav_dsp"),
            NavDest("Search", RetroMuseIcons.NavSearchLens, "nav_search"),
            NavDest("Menu", RetroMuseIcons.NavMenuBars, "nav_explore")
        )
    }

    var mascotNavNonce by remember { mutableIntStateOf(0) }
    var mascotNavLabel by remember { mutableStateOf("LIBRARY") }

    fun switchTab(idx: Int) {
        if (idx == selectedTab) return
        playClickFeedback()
        selectedTab = idx
        isNavBarVisible = true
        mascotNavLabel = destinations.getOrNull(idx)?.label?.uppercase(Locale.US) ?: "BOUNZE!"
        mascotNavNonce++
    }

    val noOverlayOpen = !isVideoTheaterVisible &&
        !isNowPlayingOpen &&
        !showSettingsDialog &&
        !showQueueManager &&
        !showCommandPalette &&
        !showCreativeStudio &&
        !showAuthDialog &&
        !showBounzeDropModal

    BackHandler(enabled = !settings.walkthroughCompleted) {
        // Unskippable first-launch walkthrough
    }
    BackHandler(enabled = settings.walkthroughCompleted && showBounzeDropModal) {
        showBounzeDropModal = false
    }
    BackHandler(enabled = settings.walkthroughCompleted && showCommandPalette) {
        showCommandPalette = false
    }
    BackHandler(enabled = settings.walkthroughCompleted && isVideoTheaterVisible) {
        vm.closeNativeStreamTheater()
    }
    BackHandler(
        enabled = settings.walkthroughCompleted &&
            !isVideoTheaterVisible &&
            isNowPlayingOpen &&
            !showSettingsDialog &&
            !showQueueManager &&
            !showCommandPalette &&
            !showCreativeStudio &&
            !showAuthDialog &&
            !showBounzeDropModal
    ) {
        isNowPlayingOpen = false
    }
    BackHandler(enabled = settings.walkthroughCompleted && noOverlayOpen && selectedTab != 0) {
        selectedTab = 0
        isNavBarVisible = true
    }
    BackHandler(enabled = settings.walkthroughCompleted && noOverlayOpen && selectedTab == 0) {
        val now = System.currentTimeMillis()
        if (now - lastBackPressMs < 2_000L) {
            hostActivity?.moveTaskToBack(true)
        } else {
            lastBackPressMs = now
            vm.showToast("Press back again to minimize BOUNZE!")
        }
    }

    val visualizerBackdropState = OrngVisualizerBackdropState(
        appWideEnabled = settings.appWideVisualizerBg,
        opacity = settings.appWideVisualizerOpacity,
        bgDimOpacity = settings.bgDimOpacity,
        fpsCap = settings.visFpsCap,
        reducedMotion = settings.reducedMotion,
        config = visConfig,
        telemetry = telemetry,
        isPlaying = playback.isPlaying,
        bpm = playback.currentTrack?.bpm ?: 92,
        trackTitle = playback.currentTrack?.title ?: ""
    )

    // BOUNZE! PARTY live collaborative listening session wiring (Host + Guest real-time audio/LRC sync!)
    val partyState by com.example.orng.party.BounzePartyEngine.state.collectAsStateWithLifecycle()

    LaunchedEffect(pendingPartyInvite?.first) {
        val inviteLink = pendingPartyInvite?.second ?: return@LaunchedEffect
        showSplash = false
        isNowPlayingOpen = false
        exploreRequestedDestination = ExploreDestination.BOUNZE_PARTY
        selectedTab = 3
        com.example.orng.party.BounzePartyEngine.joinPartyGuest(
            rawInviteOrEndpoint = inviteLink,
            guestName = account.displayName.ifBlank { "Party Guest" },
            moodKey = "UPBEAT_PARTY_JUMP"
        )
        vm.showToast("Joining BOUNZE! Party...")
        onPartyInviteConsumed()
    }

    DisposableEffect(Unit) {
        com.example.orng.party.BounzePartyEngine.setHostCallbacks(
            object : com.example.orng.party.BounzePartyHostCallbacks {
                override fun onRemoteControl(action: String, seekMs: Long) {
                    when (action.uppercase(Locale.US)) {
                        "TOGGLE" -> vm.togglePlayPause()
                        "PLAY" -> if (!vm.playback.value.isPlaying) vm.togglePlayPause()
                        "PAUSE" -> if (vm.playback.value.isPlaying) vm.togglePlayPause()
                        "NEXT" -> vm.skipNext()
                        "PREV" -> vm.skipPrevious()
                        "SEEK" -> vm.seekTo(seekMs)
                    }
                }
                override fun onRemoteQueueTrackAdded(item: com.example.orng.party.BounzePartyQueueItem) {
                    vm.enqueuePartyItem(item)
                }
            }
        )
        com.example.orng.party.BounzePartyEngine.setGuestCallbacks(
            object : com.example.orng.party.BounzePartyGuestCallbacks {
                override fun onSyncHostPlayback(
                    nowPlaying: com.example.orng.party.BounzePartyNowPlaying,
                    streamUrl: String?,
                    lrcText: String?,
                    targetPosMs: Long
                ) {
                    vm.syncGuestPartyPlayback(nowPlaying, streamUrl, lrcText, targetPosMs)
                }
            }
        )
        onDispose {
            com.example.orng.party.BounzePartyEngine.setHostCallbacks(null)
            com.example.orng.party.BounzePartyEngine.setGuestCallbacks(null)
        }
    }

    LaunchedEffect(
        partyState.role,
        playback.currentTrack?.id,
        playback.isPlaying,
        playback.positionMs / 750L,
        currentLyricsEntity?.lrcText,
        currentLyricsEntity?.offsetMs
    ) {
        if (partyState.role == com.example.orng.party.BounzePartyRole.HOST) {
            com.example.orng.party.BounzePartyEngine.updateHostPlayback(
                track = playback.currentTrack,
                positionMs = playback.positionMs,
                isPlaying = playback.isPlaying,
                lrcText = currentLyricsEntity?.lrcText.orEmpty(),
                translationText = currentLyricsEntity?.translationText.orEmpty(),
                offsetMs = currentLyricsEntity?.offsetMs ?: 0L
            )
        }
    }

    CompositionLocalProvider(
        LocalOrngVisualizerBackdropState provides visualizerBackdropState,
        com.example.orng.ui.LocalOpenBounzeDrop provides { trk ->
            bounzeDropTrack = trk ?: playback.currentTrack
            showBounzeDropModal = true
        }
    ) {
    OrngTheme(
        palette = palette,
        gridPaperOverride = settings.gridPaperEnabled,
        paperBackdropStyle = settings.paperBackdropStyle,
        stickersOverride = settings.stickersEnabled,
        fontPairing = fontPairing,
        autoThemeFont = settings.autoThemeFont,
        fontScale = settings.fontScale,
        borderThicknessOverrideDp = settings.borderThicknessOverrideDp,
        shadowOffsetOverrideDp = settings.shadowOffsetOverrideDp,
        customAccentHex = settings.customAccentHex,
        chromeStyleOverrideId = settings.chromeStyleOverrideId
    ) {
        val tokens = LocalOrngTokens.current
        val screenWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
        val isCompact = widthSizeClass == WindowWidthSizeClass.Compact
        // Never crowd tablets (including wide landscape tablets) with a narrow right sidebar;
        // always use full-width editorial content + sleek 3-zone Spotify/Apple-Music bottom player bar
        val showRightStudioDeck = false
        val sidebarTotalWidthDp = when {
            isCompact || isInPipMode -> 0.dp
            else -> 96.dp
        }
        val progress = (playback.positionMs.toFloat() / playback.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)

        OrngBackdrop {
            Box(modifier = Modifier.fillMaxSize()) {
                if (!settings.walkthroughCompleted) {
                    LaunchWalkthroughScreen(
                        settings = settings,
                        onUpdateSettings = { vm.updateSettings(it) },
                        onSelectTheme = { vm.selectTheme(it) },
                        onFinishWalkthrough = {
                            playClickFeedback()
                            vm.completeWalkthrough()
                        }
                    )
                } else {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (!isCompact && !isInPipMode) {
                            // SLEEK ICON-only NEO-BRUTALIST TABLET LEFT DOCK RAIL (Matches phone capsule dock cleanly, zero text clutter!)
                            val railColors = listOf(
                                Color(0xFFCCFF00),
                                Color(0xFF7CD4FF),
                                Color(0xFFFF9DE2),
                                Color(0xFFFFD84D)
                            )
                            val railWidth = 80.dp
                            val consoleShape = RoundedCornerShape(24.dp)
                            Box(
                                modifier = Modifier
                                    .width(railWidth + 16.dp)
                                    .fillMaxHeight()
                                    .statusBarsPadding()
                                    .navigationBarsPadding()
                                    .padding(start = 10.dp, top = 10.dp, bottom = 12.dp, end = 6.dp)
                            ) {
                                // Hard Neo-Brutal Rail Drop Shadow
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .padding(end = 5.dp, bottom = 5.dp)
                                        .offset(x = 5.dp, y = 5.dp)
                                        .clip(consoleShape)
                                        .background(tokens.palette.ink)
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(end = 5.dp, bottom = 5.dp)
                                        .clip(consoleShape)
                                        .background(tokens.palette.surface)
                                        .border(2.8.dp, tokens.palette.ink, consoleShape)
                                        .padding(vertical = 12.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Bounzy Studio Brand Crest with live VU bars (Tap for Command Palette)
                                    Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .offset(x = 3.dp, y = 3.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(Color(0xFF111111))
                                        )
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(Color(0xFFCCFF00))
                                                .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                                                .bouncyClick {
                                                    playClickFeedback()
                                                    showCommandPalette = true
                                                }
                                                .padding(horizontal = 6.dp, vertical = 7.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            val energyBucket = (telemetry.overallEnergy * 5f).toInt()
                                            val railMood = remember(
                                                playback.currentTrack?.id,
                                                playback.isPlaying,
                                                activeLyricLine,
                                                settings.karaokeStrength,
                                                settings.playbackSpeed,
                                                settings.reverbWet,
                                                energyBucket
                                            ) {
                                                com.example.orng.ui.BounzyMusicReactor.resolveMoodForTrack(
                                                    track = playback.currentTrack,
                                                    isPlaying = playback.isPlaying,
                                                    telemetry = telemetry,
                                                    activeLyricLine = activeLyricLine,
                                                    karaokeStrength = settings.karaokeStrength,
                                                    reverbWet = settings.reverbWet,
                                                    playbackSpeed = settings.playbackSpeed
                                                )
                                            }
                                            BounzeMascotCanvas(
                                                mood = railMood,
                                                accentColor = Color(0xFFFFD84D),
                                                secondaryColor = Color(0xFFFF4D9E),
                                                stableBodyColor = true,
                                                beatPulse = if (playback.isPlaying) telemetry.beatPulse else 0f,
                                                vocalLevel = if (playback.isPlaying) telemetry.centerVocalEnergy.coerceAtLeast(telemetry.midEnergy * 0.6f) else 0f,
                                                energy = if (playback.isPlaying) telemetry.overallEnergy else 0.25f,
                                                choreoSeed = com.example.orng.ui.BounzyMusicReactor.trackChoreoSeed(playback.currentTrack),
                                                modifier = Modifier.size(40.dp)
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                                                verticalAlignment = Alignment.Bottom,
                                                modifier = Modifier.height(9.dp)
                                            ) {
                                                val levels = listOf(
                                                    telemetry.bassEnergy,
                                                    (telemetry.bassEnergy + telemetry.midEnergy) * 0.5f,
                                                    telemetry.midEnergy,
                                                    (telemetry.midEnergy + telemetry.trebleEnergy) * 0.5f,
                                                    telemetry.trebleEnergy
                                                )
                                                levels.forEach { lv ->
                                                    val barH = if (playback.isPlaying) (3f + lv.coerceIn(0f, 1f) * 6f).dp else 3.dp
                                                    Box(
                                                        modifier = Modifier
                                                            .width(4.dp)
                                                            .height(barH)
                                                            .clip(RoundedCornerShape(2.dp))
                                                            .background(Color(0xFF111111))
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.75f)
                                            .height(2.dp)
                                            .background(tokens.palette.ink.copy(alpha = 0.22f))
                                    )

                                    // Clean Icon-Only Neo-Brutalist Navigation Pads (Zero text clutter!)
                                    destinations.forEachIndexed { idx, dest ->
                                        val sel = selectedTab == idx
                                        val tabPop = railColors[idx % railColors.size]
                                        val padShape = RoundedCornerShape(16.dp)
                                        val padScale by animateFloatAsState(
                                            targetValue = if (sel) 1.04f else 0.96f,
                                            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
                                            label = "tablet_rail_scale_$idx"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .graphicsLayer {
                                                    scaleX = padScale
                                                    scaleY = padScale
                                                }
                                                .padding(end = if (sel) 3.dp else 0.dp, bottom = if (sel) 3.dp else 0.dp)
                                        ) {
                                            if (sel) {
                                                Box(
                                                    modifier = Modifier
                                                        .matchParentSize()
                                                        .offset(x = 3.dp, y = 3.dp)
                                                        .clip(padShape)
                                                        .background(tokens.palette.ink)
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(52.dp)
                                                    .clip(padShape)
                                                    .background(if (sel) tabPop else tokens.palette.surface2)
                                                    .border(
                                                        width = if (sel) 2.6.dp else 1.8.dp,
                                                        color = if (sel) Color(0xFF111111) else tokens.palette.borderColor,
                                                        shape = padShape
                                                    )
                                                    .bouncyClick {
                                                        isNowPlayingOpen = false
                                                        vm.closeNativeStreamTheater()
                                                        switchTab(idx)
                                                    }
                                                    .testTag(dest.testTag),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (sel) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.CenterStart)
                                                            .padding(start = 5.dp)
                                                            .width(3.5.dp)
                                                            .height(18.dp)
                                                            .clip(RoundedCornerShape(99.dp))
                                                            .background(Color(0xFF111111))
                                                    )
                                                }
                                                Icon(
                                                    imageVector = dest.icon,
                                                    contentDescription = dest.label,
                                                    tint = if (sel) Color(0xFF111111) else tokens.palette.ink,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.weight(1f))

                                    // Bottom Studio Quick-Action Hardware Icon Buttons (Dice Drop + Creative Studio + Settings)
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .matchParentSize()
                                                    .offset(x = 3.dp, y = 3.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color(0xFF111111))
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(46.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color(0xFFFFD84D))
                                                    .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                                                    .bouncyClick {
                                                        playClickFeedback()
                                                        val rolled = vm.playRandomDiceTrack()
                                                        if (rolled != null) {
                                                            triggerSlapStamp("DICE DROP!", Color(0xFFFFD84D))
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Casino, contentDescription = "Dice Roll", tint = Color(0xFF111111), modifier = Modifier.size(22.dp))
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFFFF9DE2))
                                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                                .bouncyClick {
                                                    playClickFeedback()
                                                    creativeStudioTab = "RECEIPT"
                                                    showCreativeStudio = true
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.DesignServices, contentDescription = "Creative Studio", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFFC7B8FF))
                                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                                .bouncyClick {
                                                    playClickFeedback()
                                                    settingsInitialCategory = null
                                                    showSettingsDialog = true
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }

                        Scaffold(
                            modifier = Modifier.weight(1f),
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            snackbarHost = {
                                val hasMini = playback.currentTrack != null && !isNowPlayingOpen && !isVideoTheaterVisible
                                val snackbarBottom = (if (isCompact) 76.dp else 0.dp) + (if (hasMini) 92.dp else 14.dp)
                                SnackbarHost(
                                    hostState = snackbarHostState,
                                    modifier = Modifier
                                        .navigationBarsPadding()
                                        .padding(horizontal = 14.dp)
                                        .padding(bottom = snackbarBottom),
                                    snackbar = { data ->
                                        NeoBrutalToastBanner(data = data)
                                    }
                                )
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                                    .nestedScroll(navBarScrollConnection)
                                    .pointerInput(selectedTab) {
                                        var edgeStartX = 0f
                                        var dragTotal = 0f
                                        detectHorizontalDragGestures(
                                            onDragStart = { pos ->
                                                edgeStartX = pos.x
                                                dragTotal = 0f
                                            },
                                            onHorizontalDrag = { _, dragAmount ->
                                                dragTotal += dragAmount
                                            },
                                            onDragEnd = {
                                                val edgeThresholdPx = 72.dp.toPx()
                                                val fromLeftEdge = edgeStartX <= edgeThresholdPx
                                                val fromRightEdge = edgeStartX >= (size.width - edgeThresholdPx)
                                                if (fromLeftEdge && dragTotal > 90f && selectedTab > 0) {
                                                    switchTab(selectedTab - 1)
                                                } else if (fromRightEdge && dragTotal < -90f && selectedTab < destinations.lastIndex) {
                                                    switchTab(selectedTab + 1)
                                                }
                                                dragTotal = 0f
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .widthIn(max = if (isCompact) 780.dp else 1520.dp)
                                        .fillMaxSize()
                                ) {
                                    AnimatedContent(
                                        targetState = selectedTab,
                                        transitionSpec = {
                                            val dir = if (targetState > initialState) 1 else -1
                                            val enter = slideInHorizontally(
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                            ) { dir * (it / 4) } + fadeIn(tween(220))
                                            val exit = slideOutHorizontally(tween(180)) { -dir * (it / 5) } + fadeOut(tween(150))
                                            enter togetherWith exit
                                        },
                                        label = "retromuse_tab_transition"
                                    ) { activeTab ->
                                        when (activeTab) {
                                            0 -> LibraryAndShelvesScreen(
                                                tracks = tracks,
                                                lyrics = allLyrics,
                                                playlists = playlists,
                                                playlistRefs = playlistRefs,
                                                shelves = shelves,
                                                shelfItems = shelfItems,
                                                shelfDecor = shelfDecor,
                                                shelfStyleId = settings.shelfStyleId,
                                                spineViewEnabled = settings.spineViewEnabled,
                                                currentTrackId = playback.currentTrack?.id,
                                                importProgress = importProgress,
                                                autoScanStatus = autoScanStatus,
                                                hasAudioPermission = hasAudioPermission,
                                                visibleCategories = visibleLibraryCategories,
                                                orderedCategories = visibleLibraryCategoriesOrdered,
                                                libraryViewMode = settings.libraryViewMode,
                                                librarySortOrder = settings.librarySortOrder,
                                                librarySortReversed = settings.librarySortReversed,
                                                showTrackCounters = settings.showTrackCounters,
                                                onToggleCategoryVisibility = { vm.toggleLibraryCategory(it) },
                                                onMoveCategory = { cat, delta -> vm.moveLibraryCategory(cat, delta) },
                                                onChangeViewMode = { mode -> vm.updateSettings { it.copy(libraryViewMode = mode) } },
                                                onChangeSortOrder = { sort, rev ->
                                                    vm.updateSettings { it.copy(librarySortOrder = sort, librarySortReversed = rev) }
                                                },
                                                onToggleTrackCounters = { on -> vm.updateSettings { it.copy(showTrackCounters = on) } },
                                                onPlayTrack = { t, q ->
                                                    playClickFeedback()
                                                    vm.playTrack(t, q)
                                                },
                                                onPlayNext = { vm.playNextInQueue(it) },
                                                onAddToQueue = { vm.addToQueue(it) },
                                                onToggleFavorite = { vm.toggleFavorite(it) },
                                                onEditTags = { editingTrack = it },
                                                onDeleteTrack = { vm.deleteTrack(it) },
                                                onPickFiles = {
                                                    openFilesLauncher.launch(arrayOf("audio/*", "*/*"))
                                                },
                                                onPickFolder = {
                                                    openFolderLauncher.launch(null)
                                                },
                                                onScanDevice = { requestScanWithPermission() },
                                                onAutoRescan = { vm.runAutoDiscovery(showFeedback = true) },
                                                onChangeShelfStyle = { id -> vm.updateSettings { it.copy(shelfStyleId = id) } },
                                                onToggleSpineView = { vm.updateSettings { it.copy(spineViewEnabled = !it.spineViewEnabled) } },
                                                onMoveShelfItem = { item, targetShelf -> vm.moveShelfItem(item, targetShelf) },
                                                onAutoSortShelves = { mode -> vm.autoSortShelfItems(mode) },
                                                onUnlockDecor = { decor -> vm.unlockOrToggleDecor(decor) },
                                                onCreatePlaylist = { name, ids, isSmart, rules -> vm.createPlaylist(name, ids, isSmart, rules) },
                                                onAddTracksToPlaylist = { pid, ids -> ids.forEach { tid -> vm.addTrackToPlaylist(pid, tid) } },
                                                onOpenSearchTab = { switchTab(2) },
                                                companionBuddyId = companion.selectedBuddy,
                                                equippedAccessories = equippedAccessories,
                                                companionSnapshot = companionSnapshot,
                                                onPetCompanion = { vm.onPetCompanion() },
                                                onSmartAutoDj = { vm.startSmartAutoDjQueue() },
                                                onBatchTagMood = { folderLabel, moodTag -> vm.batchTagFolderMood(folderLabel, moodTag) },
                                                onOpenYouTubeMusic = {
                                                    playClickFeedback()
                                                    exploreRequestedDestination = ExploreDestination.YOUTUBE_MUSIC
                                                    switchTab(3)
                                                },
                                                onOpenAnalytics = {
                                                    playClickFeedback()
                                                    exploreRequestedDestination = ExploreDestination.ANALYTICS
                                                    switchTab(3)
                                                },
                                                currentTrack = playback.currentTrack,
                                                isPlaying = playback.isPlaying,
                                                listeningEvents = listeningEvents,
                                                onDiceRoll = {
                                                    playClickFeedback()
                                                    val rolled = vm.playRandomDiceTrack()
                                                    if (rolled != null) {
                                                        triggerSlapStamp("DICE DROP!", Color(0xFFFFD84D))
                                                    }
                                                },
                                                onOpenCreativeStudio = { tool ->
                                                    playClickFeedback()
                                                    creativeStudioTab = tool
                                                    showCreativeStudio = true
                                                },
                                                onOpenCommandPalette = {
                                                    playClickFeedback()
                                                    showCommandPalette = true
                                                },
                                                onOpenNowPlaying = {
                                                    playClickFeedback()
                                                    nowPlayingInitialMode = "DECK"
                                                    isNowPlayingOpen = true
                                                },
                                                onTriggerSlapStamp = { lbl, col -> triggerSlapStamp(lbl, col) },
                                                isDarkTheme = palette.isDark,
                                                onToggleDarkMode = {
                                                    playClickFeedback()
                                                    vm.toggleQuickDarkMode()
                                                }
                                            )

                                            1 -> DspAndToolsScreen(
                                                settings = settings,
                                                playback = playback,
                                                telemetry = telemetry,
                                                customEqPresets = customEqPresets,
                                                tracks = tracks,
                                                listeningEvents = listeningEvents,
                                                onUpdateSettings = { vm.updateSettings(it) },
                                                onApplyEqPreset = { vm.applyNamedEqPreset(it) },
                                                onUpdateEqBand = { idx, dbVal -> vm.updateEqBand(idx, dbVal) },
                                                onSaveCustomEq = { vm.saveCustomEqPreset(it) },
                                                onDeleteCustomEq = { vm.deleteCustomEqPreset(it) },
                                                onRenameCustomEq = { preset, newName -> vm.renameCustomEqPreset(preset, newName) },
                                                onDuplicateCustomEq = { vm.duplicateCustomEqPreset(it) },
                                                onImportCustomEqJson = { json -> vm.importCustomEqPresetJson(json) },
                                                onApplyEqBandsDirect = { name, preamp, bands -> vm.applyEqBandsDirect(name, preamp, bands) },
                                                onAssignEqToTrack = { vm.assignEqToCurrentTrack() },
                                                onUpdateTrackBpm = { trackId, bpm -> vm.updateTrackBpm(trackId, bpm) },
                                                onSpeedChange = { sp, pp -> vm.setPlaybackSpeed(sp, pp) },
                                                onApplyVibe = { vm.applyVibePreset(it) },
                                                onStartSleepTimer = { vm.startSleepTimer(it) },
                                                onTogglePomodoro = { vm.togglePomodoro() },
                                                onResetPomodoro = { vm.resetPomodoro(it) },
                                                companionBuddyId = companion.selectedBuddy,
                                                equippedAccessories = equippedAccessories,
                                                companionSnapshot = companionSnapshot,
                                                onPetCompanion = { vm.onPetCompanion() },
                                                onOpenAudioInfo = {
                                                    playClickFeedback()
                                                    showAudioInfo = true
                                                },
                                                onOpenAudioSettings = {
                                                    playClickFeedback()
                                                    settingsInitialCategory = "AUDIO"
                                                    showSettingsDialog = true
                                                },
                                                onShowToast = { vm.showToast(it) }
                                            )

                                            2 -> SearchTabScreen(
                                                tracks = tracks,
                                                lyrics = allLyrics,
                                                playlists = playlists,
                                                playlistRefs = playlistRefs,
                                                currentTrackId = playback.currentTrack?.id,
                                                companionBuddyId = companion.selectedBuddy,
                                                googleAccount = account,
                                                offlineDownloads = offlineDownloads,
                                                activeDownloads = activeDownloadTasks,
                                                recentSearchesJson = settings.recentSearchesJson,
                                                onSaveRecentSearches = { json -> vm.updateSettings { it.copy(recentSearchesJson = json) } },
                                                onPlayTrack = { t, q ->
                                                    playClickFeedback()
                                                    nowPlayingInitialMode = "DECK"
                                                    vm.playTrack(t, q)
                                                },
                                                onPlayNext = { vm.playNextInQueue(it) },
                                                onAddToQueue = { vm.addToQueue(it) },
                                                onToggleFavorite = { vm.toggleFavorite(it) },
                                                onEditTags = { editingTrack = it },
                                                onPickFiles = {
                                                    openFilesLauncher.launch(arrayOf("audio/*", "*/*"))
                                                },
                                                onSignInGoogle = {
                                                    playClickFeedback()
                                                    showAuthDialog = true
                                                },
                                                onPlayYouTubeAudio = { yt ->
                                                    playClickFeedback()
                                                    vm.playYouTubeMusicItem(yt, openVideo = false) { _ ->
                                                        nowPlayingInitialMode = "DECK"
                                                        isNowPlayingOpen = true
                                                    }
                                                },
                                                onWatchYouTubeVideo = { yt ->
                                                    playClickFeedback()
                                                    vm.playYouTubeMusicItem(yt.copy(isVideo = true), openVideo = true)
                                                },
                                                onDownloadYouTubeMedia = { yt, isVid ->
                                                    vm.downloadYouTubeMedia(yt, isVid)
                                                },
                                                onOpenSongDetector = {
                                                    playClickFeedback()
                                                    showGlobalSongDetector = true
                                                }
                                            )

                                            3 -> ExploreStudioHub(
                                                settings = settings,
                                                paletteName = palette.name,
                                                playback = playback,
                                                telemetry = telemetry,
                                                tracks = tracks,
                                                lyrics = allLyrics,
                                                listeningEvents = listeningEvents,
                                                customThemes = customThemes,
                                                widgetLayouts = widgetLayouts,
                                                companion = companion,
                                                equippedAccessories = equippedAccessories,
                                                coinLedger = coinLedger,
                                                arcadeScores = arcadeScores,
                                                activeLyricLine = activeLyricLine,
                                                account = account,
                                                onOpenAccount = {
                                                    playClickFeedback()
                                                    showAuthDialog = true
                                                },
                                                onSelectTheme = { themeId ->
                                                    vm.selectTheme(themeId)
                                                },
                                                onSaveCustomTheme = { n, dark, bg, surf, ink, a1, a2, r, b, ov ->
                                                    vm.saveCustomTheme(n, dark, bg, surf, ink, a1, a2, r, b, ov)
                                                },
                                                onUpdateSettings = { vm.updateSettings(it) },
                                                onImportTtBluescreensFont = {
                                                    importFontLauncher.launch(
                                                        arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/octet-stream", "*/*")
                                                    )
                                                },
                                                onSaveWidgetLayout = { vm.saveWidgetLayout(it) },
                                                onSelectBuddy = { vm.selectCompanionBuddy(it) },
                                                onSetPlacement = { vm.setCompanionPlacement(it) },
                                                onToggleChatter = { vm.toggleIdleChatter() },
                                                onPetCompanion = { vm.onPetCompanion() },
                                                onBuyOrEquipWardrobe = { id, cost, name -> vm.buyOrEquipWardrobe(id, cost, name) },
                                                onTogglePlay = { vm.togglePlayPause() },
                                                onSeekStart = { vm.seekTo(0L) },
                                                onPlaySnippetTrack = { t -> vm.playTrack(t) },
                                                onPauseAudio = { if (playback.isPlaying) vm.togglePlayPause() },
                                                onRecordArcadeScore = { gid, tid, sc, acc, grade, coinsWon ->
                                                    vm.recordArcadeResult(gid, tid, sc, acc, grade, coinsWon)
                                                },
                                                onOpenEqualizer = { switchTab(1) },
                                                onOpenQuickJump = {
                                                    playClickFeedback()
                                                    showQuickJump = true
                                                },
                                                onOpenSettings = {
                                                    playClickFeedback()
                                                    settingsInitialCategory = null
                                                    showSettingsDialog = true
                                                },
                                                onOpenSettingsCategory = { cat ->
                                                    playClickFeedback()
                                                    settingsInitialCategory = cat
                                                    showSettingsDialog = true
                                                },
                                                onReplayWalkthrough = {
                                                    playClickFeedback()
                                                    vm.resetWalkthrough()
                                                },
                                                onPlayRadioStream = { title, url, genre ->
                                                    playClickFeedback()
                                                    nowPlayingInitialMode = "DECK"
                                                    vm.playOnlineRadioStream(
                                                        stationName = title,
                                                        genre = genre,
                                                        streamUrl = url,
                                                        country = "LIVE"
                                                    )
                                                    isNowPlayingOpen = true
                                                },
                                                onPlayYouTubeAudio = { yt ->
                                                    playClickFeedback()
                                                    vm.playYouTubeMusicItem(yt, openVideo = false) { _ ->
                                                        nowPlayingInitialMode = "DECK"
                                                        isNowPlayingOpen = true
                                                    }
                                                },
                                                onWatchYouTubeVideo = { yt ->
                                                    playClickFeedback()
                                                    vm.playYouTubeMusicItem(yt.copy(isVideo = true), openVideo = true)
                                                },
                                                offlineDownloads = offlineDownloads,
                                                activeDownloadTasks = activeDownloadTasks,
                                                onDownloadYouTubeMedia = { yt, isVid -> vm.downloadYouTubeMedia(yt, isVid) },
                                                onPlayOfflineDownload = { dl ->
                                                    playClickFeedback()
                                                    vm.playOfflineDownload(dl) { isVid ->
                                                        if (isVid) {
                                                            vm.openNativeStreamTheater(videoMode = true)
                                                        } else {
                                                            nowPlayingInitialMode = "DECK"
                                                            isNowPlayingOpen = true
                                                        }
                                                    }
                                                },
                                                onDeleteOfflineDownload = { dl -> vm.deleteOfflineDownload(dl) },
                                                onShowToast = { vm.showToast(it) },
                                                onOpenQueue = {
                                                    playClickFeedback()
                                                    showQueueManager = true
                                                },
                                                onOpenAudioInfo = {
                                                    playClickFeedback()
                                                    showAudioInfo = true
                                                },
                                                companionSnapshot = companionSnapshot,
                                                dailyQuestClaimedToday = settings.dailyQuestClaimedDay == todayKey,
                                                onClaimDailyQuest = { vm.claimDailyQuestCoins() },
                                                onOpenCreativeStudio = { tool ->
                                                    playClickFeedback()
                                                    creativeStudioTab = tool
                                                    showCreativeStudio = true
                                                },
                                                isDarkTheme = palette.isDark,
                                                onToggleDarkMode = {
                                                    playClickFeedback()
                                                    vm.toggleQuickDarkMode()
                                                },
                                                onImportedSharedTrack = { pack ->
                                                    vm.importReceivedBounzePack(pack, playImmediately = true)
                                                },
                                                requestedDestination = exploreRequestedDestination,
                                                onConsumeRequestedDestination = { exploreRequestedDestination = null }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Dedicated Floating Neo-Brutal Hardware Studio Deck Pane only on ultra-wide desktop monitors (>= 1280dp)
                        // so normal & large tablets (600..1279dp) get Spotify/Apple-Music full-width content + sleek bottom player bar
                        if (showRightStudioDeck && !isInPipMode) {
                            TabletDockedStudioDeckPane(
                                track = playback.currentTrack,
                                queue = playback.queue,
                                queueIndex = playback.queueIndex,
                                isPlaying = playback.isPlaying,
                                progress = progress,
                                bassEnergy = telemetry.bassEnergy,
                                onTogglePlay = {
                                    playClickFeedback()
                                    vm.togglePlayPause()
                                },
                                onSkipPrev = {
                                    playClickFeedback()
                                    vm.skipPrevious()
                                },
                                onSkipNext = {
                                    playClickFeedback()
                                    vm.skipNext()
                                },
                                onOpenFullStage = {
                                    playClickFeedback()
                                    nowPlayingInitialMode = "DECK"
                                    isNowPlayingOpen = true
                                },
                                onOpenLyrics = {
                                    playClickFeedback()
                                    nowPlayingInitialMode = "LYRICS"
                                    isNowPlayingOpen = true
                                },
                                onOpenQueue = {
                                    playClickFeedback()
                                    showQueueManager = true
                                },
                                onSelectTrack = { t ->
                                    playClickFeedback()
                                    vm.playTrack(t, playback.queue)
                                }
                            )
                        }
                    }
                }

                // Bottom MiniPlayer & Capsule Dock (Spotify/Apple-Music full-width bottom bar beside Left Sidebar on tablets!)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(start = sidebarTotalWidthDp)
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedVisibility(
                        visible = settings.walkthroughCompleted &&
                            !showSplash &&
                            !isInPipMode &&
                            !showRightStudioDeck &&
                            !isVideoTheaterVisible &&
                            !isNowPlayingOpen &&
                            !showSettingsDialog &&
                            !showQueueManager &&
                            !showAuthDialog &&
                            !showBounzeDropModal &&
                            playback.currentTrack != null,
                        enter = slideInVertically(tween(200)) { it } + fadeIn(tween(180)),
                        exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(140))
                    ) {
                        val isYtStream = playback.currentTrack?.id?.startsWith("yt_") == true
                        Box(modifier = Modifier.coachAnchor("coach_mini_player")) {
                        MiniPlayerBar(
                            track = playback.currentTrack,
                            isPlaying = playback.isPlaying,
                            progress = progress,
                            onTogglePlay = {
                                playClickFeedback()
                                vm.togglePlayPause()
                            },
                            onSkipNext = {
                                playClickFeedback()
                                vm.skipNext()
                            },
                            onSkipPrev = {
                                playClickFeedback()
                                vm.skipPrevious()
                            },
                            onOpenQueue = {
                                playClickFeedback()
                                showQueueManager = true
                            },
                            onOpenVideo = if (isYtStream) {
                                {
                                    playClickFeedback()
                                    vm.openNativeStreamTheater(videoMode = true)
                                }
                            } else null,
                            onOpenParty = {
                                playClickFeedback()
                                exploreRequestedDestination = ExploreDestination.BOUNZE_PARTY
                                switchTab(3)
                            },
                            isPartyActive = partyState.role != com.example.orng.party.BounzePartyRole.IDLE,
                            onOpenLyrics = {
                                playClickFeedback()
                                nowPlayingInitialMode = "LYRICS"
                                isNowPlayingOpen = true
                            },
                            onExpand = {
                                playClickFeedback()
                                nowPlayingInitialMode = "DECK"
                                isNowPlayingOpen = true
                            }
                        )
                        }
                    }
                    AnimatedVisibility(
                        visible = settings.walkthroughCompleted &&
                            !showSplash &&
                            !isInPipMode &&
                            !isVideoTheaterVisible &&
                            isCompact &&
                            !isNowPlayingOpen &&
                            !showSettingsDialog &&
                            !showQueueManager &&
                            !showCreativeStudio &&
                            !showAuthDialog &&
                            !showBounzeDropModal &&
                            (!settings.hideNavOnScroll || isNavBarVisible),
                        enter = slideInVertically(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { it + 48 } + fadeIn(tween(180)),
                        exit = slideOutVertically(tween(190)) { it + 48 } + fadeOut(tween(150))
                    ) {
                        Box(modifier = Modifier.coachAnchor("coach_bottom_dock")) {
                        RetroMuseCapsuleDock(
                            destinations = destinations,
                            selectedTab = selectedTab,
                            onSelectTab = { idx -> switchTab(idx) },
                            onOpenCommandPalette = {
                                playClickFeedback()
                                showCommandPalette = true
                            },
                            onDiceRoll = {
                                playClickFeedback()
                                val rolled = vm.playRandomDiceTrack()
                                if (rolled != null) {
                                    triggerSlapStamp("DICE DROP!", Color(0xFFFFD84D))
                                }
                            }
                        )
                        }
                    }
                }

                // Now playing full screen
                AnimatedVisibility(
                    visible = isNowPlayingOpen && !isVideoTheaterVisible,
                    enter = slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { it } + fadeIn(tween(220)),
                    exit = slideOutVertically(tween(240)) { it } + fadeOut(tween(180))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(tokens.palette.bg),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = if (isCompact) 740.dp else 1440.dp)
                                .fillMaxSize()
                        ) {
                            PlayerTabScreen(
                                playback = playback,
                                settings = settings,
                                telemetry = telemetry,
                                visConfig = visConfig,
                                visFavorites = visPresets,
                                unlockedGeometryIds = allGeomIds,
                                bookmarks = currentBookmarks,
                                playlists = playlists,
                                lyricsEntity = currentLyricsEntity,
                                companionBuddyId = companion.selectedBuddy,
                                equippedAccessories = equippedAccessories,
                                showCompanionOnStage = false,
                                coins = 0,
                                companionSnapshot = companionSnapshot,
                                onSelectSkin = { id -> vm.updateSettings { it.copy(activeSkinId = id) } },
                                onSelectSeekbarStyle = { id -> vm.updateSettings { it.copy(seekbarStyleId = id) } },
                                onSetStageMode = { mode -> vm.setNowPlayingStageMode(mode) },
                                onScrubbingChanged = { scrubbing -> vm.setScrubbing(scrubbing) },
                                onCycleMood = {
                                    val order = listOf("Cozy", "Focus", "Dreamy", "Hype")
                                    val nextMood = order[(order.indexOf(settings.moodBadge) + 1) % order.size]
                                    vm.updateSettings { it.copy(moodBadge = nextMood) }
                                },
                                onCycleVisualizerMode = {
                                    val nextMode = when (settings.visualizerMode) {
                                        "OFF" -> "DIM"
                                        "DIM" -> "FULL_BLEED"
                                        else -> "OFF"
                                    }
                                    vm.updateSettings {
                                        it.copy(
                                            visualizerMode = nextMode,
                                            visualizerOnPlayer = nextMode != "OFF"
                                        )
                                    }
                                },
                                onSetVisualizerMode = { mode ->
                                    vm.updateSettings {
                                        it.copy(
                                            visualizerMode = mode,
                                            visualizerOnPlayer = mode != "OFF"
                                        )
                                    }
                                },
                                onUpdateVisualizer = { vm.updateVisualizer(it) },
                                onUnlockGeometry = { geomId, _, _ ->
                                    vm.updateVisualizer { c -> c.copy(geometryId = geomId) }
                                },
                                onSaveVisualizerFavorite = { vm.saveVisualizerFavorite(it) },
                                onRandomizeVisualizer = {
                                    vm.updateVisualizer { c ->
                                        c.copy(
                                            geometryId = VisualizerRegistry.geometries.random().id,
                                            motionId = VisualizerRegistry.motions.random().id,
                                            paletteId = VisualizerRegistry.palettes.random().id,
                                            reactivityId = VisualizerRegistry.reactivities.random().id
                                        )
                                    }
                                },
                                onTogglePlay = { vm.togglePlayPause() },
                                onNext = { vm.skipNext() },
                                onPrev = { vm.skipPrevious() },
                                onSeekMs = { vm.seekTo(it) },
                                onSkipDelta = { vm.skipDeltaSeconds(it) },
                                onCycleRepeat = { vm.cycleRepeatMode() },
                                onCycleShuffle = { vm.cycleShuffleMode() },
                                onSpeedChange = { vm.setPlaybackSpeed(it) },
                                onVolumeChange = { onDeviceVolumeChange(it) },
                                onToggleMute = { onDeviceToggleMute() },
                                onToggleFavorite = { vm.toggleFavorite(it) },
                                onToggleDislike = { id -> vm.toggleDislike(id) },
                                onDeleteTrack = { trk -> vm.deleteTrack(trk) },
                                onEditTags = { trk -> editingTrack = trk },
                                onAddTrackToPlaylist = { pid, tid -> vm.addTrackToPlaylist(pid, tid) },
                                onSetAbLoop = { a, b -> vm.setAbPoints(a, b) },
                                onAddBookmark = { tid, pos, note -> vm.addBookmark(tid, pos, note) },
                                onExportWavTrim = { startMs, endMs ->
                                    pendingTrimRange = startMs to endMs
                                    val name = playback.currentTrack?.title?.replace(' ', '_') ?: "clip"
                                    exportWavLauncher.launch("${name}_trim.wav")
                                },
                                onSelectTrack = { vm.playTrack(it) },
                                onMoveQueueItem = { from, to -> vm.moveQueueItem(from, to) },
                                onSaveQueueAsPlaylist = { vm.saveQueueAsPlaylist(it) },
                                onNudgeLyricsOffset = { tid, delta -> vm.nudgeLyricsOffset(tid, delta) },
                                onSaveLyrics = { tid, txt, off -> vm.saveLyrics(tid, txt, off) },
                                onExportLrc = { lrcText ->
                                    pendingLrcExport = lrcText
                                    val title = playback.currentTrack?.title ?: "lyrics"
                                    exportLrcLauncher.launch("${title.replace(' ', '_')}.lrc")
                                },
                                onExportLyricCard = { lines ->
                                    pendingCardLines = lines
                                    val title = playback.currentTrack?.title ?: "lyric_card"
                                    exportCardLauncher.launch("${title.replace(' ', '_')}_card.png")
                                },
                                onPetCompanion = { vm.onPetCompanion() },
                                onCollapse = {
                                    playClickFeedback()
                                    isNowPlayingOpen = false
                                },
                                onOpenLibrary = {
                                    playClickFeedback()
                                    isNowPlayingOpen = false
                                    selectedTab = 0
                                },
                                onOpenQuickJump = {
                                    playClickFeedback()
                                    showQuickJump = true
                                },
                                onOpenSettings = {
                                    playClickFeedback()
                                    settingsInitialCategory = null
                                    showSettingsDialog = true
                                },
                                onOpenTimer = {
                                    playClickFeedback()
                                    isNowPlayingOpen = false
                                    selectedTab = 1
                                },
                                lyricsFetchStatus = lyricsFetchStatus,
                                onSelectLyricsProviderAndFetch = { provider, customTitle, customArtist ->
                                    vm.updateSettings { it.copy(preferredLyricsProviderId = provider.id) }
                                    playback.currentTrack?.let { trk ->
                                        vm.fetchOnlineLyricsForTrack(
                                            track = trk,
                                            provider = provider,
                                            customTitle = customTitle,
                                            customArtist = customArtist,
                                            silent = false
                                        )
                                    }
                                },
                                initialMode = nowPlayingInitialMode,
                                pronunciationLrc = pronunciationByTrack[currentTrackId].orEmpty(),
                                onTogglePronunciation = { on -> vm.updateSettings { it.copy(lyricsShowPronunciation = on) } },
                                onGeneratePronunciation = { vm.generatePronunciationForCurrentTrack() },
                                onDownloadCurrentTrack = { isVid -> vm.downloadCurrentTrackOrVideo(isVid) },
                                onDownloadVideoById = { vid -> vm.downloadCurrentTrackOrVideo(downloadVideo = true, overrideVideoId = vid) },
                                onTranslateLyrics = { lang -> vm.translateLyricsForCurrentTrack(lang) },
                                onKaraokeChange = { strength ->
                                    vm.setKaraokeStrength(strength)
                                },
                                onOpenFullDsp = {
                                    playClickFeedback()
                                    isNowPlayingOpen = false
                                    selectedTab = 1
                                },
                                onStartTrackRadio = { trk ->
                                    playClickFeedback()
                                    vm.startSmartAutoDjQueue()
                                    vm.showToast("Started radio mix from ${trk.title}")
                                },
                                onUpdateLyricsStyle = { mode ->
                                    vm.updateSettings { it.copy(lyricsStyleMode = mode) }
                                },
                                onPitchChange = { st -> vm.setPitchShiftSemitones(st) },
                                onReverbChange = { preset, wet -> vm.setReverbEffect(preset, wet) },
                                onApplyEffectsPreset = { preset -> vm.applyEffectsPreset(preset) },
                                onSetLyricsOffsetMs = { tid, off -> vm.setLyricsOffsetMs(tid, off) },
                                onSetSleepTimerMinutes = { mins -> vm.startSleepTimer(mins) },
                                sleepTimerRemainingSec = playback.sleepRemainingSec,
                                onShowToast = { vm.showToast(it) },
                                onOpenCreativeStudio = {
                                    playClickFeedback()
                                    creativeStudioTab = "RECEIPT"
                                    showCreativeStudio = true
                                },
                                onTriggerSlapStamp = { lbl, col -> triggerSlapStamp(lbl, col) },
                                onEnrichTrackCredits = { trk -> vm.enrichTrackCreditsOnline(trk) },
                                isDarkTheme = palette.isDark,
                                onToggleDarkMode = {
                                    playClickFeedback()
                                    vm.toggleQuickDarkMode()
                                },
                                onOpenSongDetector = {
                                    playClickFeedback()
                                    showGlobalSongDetector = true
                                },
                                onOpenFullScreenVisualizer = {
                                    playClickFeedback()
                                    showGlobalFullScreenVis = true
                                },
                                onOpenParty = {
                                    playClickFeedback()
                                    isNowPlayingOpen = false
                                    exploreRequestedDestination = ExploreDestination.BOUNZE_PARTY
                                    switchTab(3)
                                },
                                onSetAppWideVisualizer = { on ->
                                    vm.updateSettings { it.copy(appWideVisualizerBg = on) }
                                },
                                onSetAppWideVisualizerOpacity = { op ->
                                    vm.updateSettings { it.copy(appWideVisualizerOpacity = op) }
                                },
                                isInPipMode = isInPipMode,
                                onSwitchToOfficialAudio = { posMs ->
                                    vm.switchCurrentTrackToOfficialAudio(posMs)
                                }
                            )
                        }
                    }
                }

                // Video theater fullscreen overlay
                AnimatedVisibility(
                    visible = isVideoTheaterVisible,
                    enter = slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { it } + fadeIn(tween(200)),
                    exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(160))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(tokens.palette.bg)
                            .then(if (isInPipMode) Modifier else Modifier.statusBarsPadding().navigationBarsPadding()),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = if (widthSizeClass == WindowWidthSizeClass.Expanded) 1360.dp else 1120.dp)
                                .fillMaxSize()
                        ) {
                            NativeStreamTheaterOverlay(
                                session = nativeStreamSession,
                                telemetry = telemetry,
                                isPlayingAudio = playback.isPlaying,
                                onSelectStream = { item ->
                                    playClickFeedback()
                                    vm.playYouTubeMusicItem(item.copy(isVideo = true), openVideo = true)
                                },
                                onNextStream = {
                                    playClickFeedback()
                                    vm.skipNextOnlineStream(openVideo = true)
                                },
                                onPreviousStream = {
                                    playClickFeedback()
                                    vm.skipPreviousOnlineStream(openVideo = true)
                                },
                                onDownloadVideo = { vid ->
                                    vm.downloadCurrentTrackOrVideo(downloadVideo = true, overrideVideoId = vid)
                                },
                                onEnterPiP = {
                                    NativePictureInPictureHelper.enterNativePiP(hostActivity, 16, 9)
                                },
                                onClose = {
                                    playClickFeedback()
                                    vm.closeNativeStreamTheater()
                                },
                                isInPipMode = isInPipMode
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showSettingsDialog,
                    enter = slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { it / 2 } + fadeIn(tween(180)),
                    exit = slideOutVertically(tween(190)) { it / 2 } + fadeOut(tween(150))
                ) {
                    SettingsFullScreen(
                        settings = settings,
                        trackCount = tracks.size,
                        initialCategory = settingsInitialCategory,
                        account = account,
                        onOpenAccount = {
                            playClickFeedback()
                            showAuthDialog = true
                        },
                        onDismiss = { showSettingsDialog = false },
                        onUpdateSettings = { vm.updateSettings(it) },
                        onScanDevice = { requestScanWithPermission() },
                        onPickFolder = { openFolderLauncher.launch(null) },
                        onExportJson = { exportJsonLauncher.launch("bounze_backup.json") },
                        onExportZip = { exportZipLauncher.launch("bounze_backup.zip") },
                        onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "application/zip", "*/*")) },
                        onClearCache = { vm.clearImageCache() },
                        onReplayWalkthrough = {
                            showSettingsDialog = false
                            BounzeCoachMarkStore.resetAll(context)
                            vm.resetWalkthrough()
                        },
                        onWipeProfile = { vm.wipeProfile() },
                        isDarkTheme = palette.isDark,
                        onToggleDarkMode = {
                            playClickFeedback()
                            vm.toggleQuickDarkMode()
                        }
                    )
                }

                AnimatedVisibility(
                    visible = showQueueManager,
                    enter = slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { it } + fadeIn(tween(180)),
                    exit = slideOutVertically(tween(190)) { it } + fadeOut(tween(150))
                ) {
                    QueueManagerFullScreen(
                        playback = playback,
                        onDismiss = { showQueueManager = false },
                        onSelectTrack = { trk ->
                            playClickFeedback()
                            vm.playTrack(trk, playback.queue)
                        },
                        onMoveItem = { from, to -> vm.moveQueueItem(from, to) },
                        onRemoveItem = { idx -> vm.removeQueueItem(idx) },
                        onShuffleQueue = { vm.shuffleCurrentQueue() },
                        onClearQueue = { vm.clearQueue() },
                        onSaveAsPlaylist = { name -> vm.saveQueueAsPlaylist(name) }
                    )
                }

                AnimatedVisibility(
                    visible = showCreativeStudio,
                    enter = slideInVertically(tween(220)) { it } + fadeIn(tween(180)),
                    exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(150))
                ) {
                    BrutalistCreativeStudioScreen(
                        initialTool = creativeStudioTab,
                        tracks = tracks,
                        currentTrack = playback.currentTrack,
                        listeningEvents = listeningEvents,
                        onSaveMixtapePlaylist = { name, ids ->
                            vm.createPlaylist(name, ids, false, "")
                            triggerSlapStamp("MIXTAPE SAVED!", Color(0xFFFF9DE2))
                        },
                        onShowToast = { vm.showToast(it) },
                        onDismiss = { showCreativeStudio = false }
                    )
                }

                AnimatedVisibility(
                    visible = showCommandPalette,
                    enter = fadeIn(tween(140)),
                    exit = fadeOut(tween(120))
                ) {
                    BrutalistCommandPaletteOverlay(
                        tracks = tracks,
                        onPlayTrack = { t ->
                            playClickFeedback()
                            vm.playTrack(t)
                            triggerSlapStamp("SPINNING!", Color(0xFFCCFF00))
                        },
                        onSelectTheme = { themeId ->
                            vm.selectTheme(themeId)
                            triggerSlapStamp("THEME SWAPPED!", Color(0xFFC7B8FF))
                        },
                        onApplyEqPreset = { presetName ->
                            vm.applyNamedEqPreset(presetName)
                            triggerSlapStamp("EQ: ${presetName.uppercase(Locale.US)}", Color(0xFF7CD4FF))
                        },
                        onStartSleepTimer = { mins ->
                            vm.startSleepTimer(mins)
                            triggerSlapStamp("SLEEP ${mins}M", Color(0xFFFFD84D))
                        },
                        onOpenCreativeTool = { tool ->
                            creativeStudioTab = tool
                            showCreativeStudio = true
                        },
                        onLaunchYouTubeUrl = { url ->
                            vm.playYouTubeUrl(url, openVideo = false) { _ ->
                                nowPlayingInitialMode = "DECK"
                                isNowPlayingOpen = true
                                triggerSlapStamp("STREAM!", Color(0xFFFF785A))
                            }
                        },
                        onDismiss = { showCommandPalette = false }
                    )
                }

                AnimatedVisibility(
                    visible = showCenteredVolumeHud && !isInPipMode,
                    enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(120)),
                    exit = scaleOut(tween(140)) + fadeOut(tween(140)),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    CenteredVolumeHud(
                        volume = if (deviceMuted) 0f else deviceVolume,
                        isMuted = deviceMuted,
                        onVolumeChange = { v -> onDeviceVolumeChange(v) },
                        onToggleMute = { onDeviceToggleMute() }
                    )
                }

                // Cute Neo-Brutal Bounzy Mascot peek badge when navigating between sections
                BounzeMascotNavPeek(
                    destinationLabel = mascotNavLabel,
                    triggerNonce = mascotNavNonce.toLong(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 12.dp)
                )

                // Poweramp-style first-time hand-drawn arrow coach marks per screen
                // Smart guards: never show Now Playing guide until user actually plays a track;
                // point directly to Scan & Import when library has zero clean tracks
                val hasActiveTrackPlayback = playback.currentTrack != null && (playback.isPlaying || playback.positionMs > 0L)
                val coachScreenId = when {
                    isNowPlayingOpen && !isVideoTheaterVisible && hasActiveTrackPlayback -> "player"
                    isNowPlayingOpen && !isVideoTheaterVisible -> "none"
                    selectedTab == 0 && tracks.isEmpty() -> "library_empty"
                    selectedTab == 0 -> "library"
                    selectedTab == 1 -> "dsp"
                    selectedTab == 2 -> "search"
                    else -> "explore"
                }
                val coachSteps = when (coachScreenId) {
                    "player" -> BounzeCoachMarkStore.playerSteps
                    "library_empty" -> BounzeCoachMarkStore.libraryEmptySteps
                    "library" -> if (hasActiveTrackPlayback) {
                        BounzeCoachMarkStore.librarySteps
                    } else {
                        BounzeCoachMarkStore.librarySteps.filter { it.anchorId != "coach_mini_player" }
                    }
                    "dsp" -> BounzeCoachMarkStore.dspSteps
                    "search" -> BounzeCoachMarkStore.searchSteps
                    "explore" -> BounzeCoachMarkStore.exploreSteps
                    else -> emptyList()
                }
                BounzeCoachMarkOverlay(
                    screenId = coachScreenId,
                    steps = coachSteps,
                    enabled = coachScreenId != "none" &&
                        settings.walkthroughCompleted &&
                        !showSplash &&
                        !isInPipMode &&
                        !isVideoTheaterVisible &&
                        !showSettingsDialog &&
                        !showQueueManager &&
                        !showCommandPalette &&
                        !showCreativeStudio &&
                        !showAuthDialog
                )

                BrutalSlapStampOverlay(
                    event = slapStampEvent,
                    onFinished = { slapStampEvent = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 18.dp, end = 18.dp)
                )

                BounzeSplashScreen(
                    visible = showSplash,
                    onFinished = { showSplash = false }
                )
            }

            autoPopupReplay?.let { trigger ->
                com.example.orng.ui.BounzeReplayStoryOverlay(
                    tracks = tracks,
                    history = listeningEvents,
                    initialPeriod = trigger.period,
                    initialYear = trigger.year,
                    onPlayTrack = { trk ->
                        autoPopupReplay = null
                        vm.playTrack(trk, tracks)
                        isNowPlayingOpen = true
                    },
                    onDismiss = { autoPopupReplay = null }
                )
            }

            if (showAuthDialog) {
                AuthSignInDialog(
                    account = account,
                    onDismiss = { showAuthDialog = false },
                    onAccountChanged = { snap ->
                        onAccountChanged(snap)
                        if (snap.isSignedIn) {
                            triggerSlapStamp("SIGNED IN!", Color(0xFFCCFF00))
                        }
                    },
                    onShowToast = { msg -> vm.showToast(msg) }
                )
            }

            if (showAudioInfo) {
                AudioSignalInfoDialog(
                    track = playback.currentTrack,
                    settings = settings,
                    onDismiss = { showAudioInfo = false },
                    onOpenAudioSettings = {
                        settingsInitialCategory = "AUDIO"
                        showSettingsDialog = true
                    },
                    onEditTags = { trk ->
                        editingTrack = trk
                    },
                    onUpdateTrack = { updated ->
                        vm.updateTrackMetadata(updated)
                    }
                )
            }

            if (showQuickJump) {
                QuickJumpPaletteDialog(
                    tracks = tracks,
                    onDismiss = { showQuickJump = false },
                    onPlayTrack = { vm.playTrack(it) },
                    onNavigateTab = {
                        selectedTab = it.coerceIn(0, 3)
                        isNavBarVisible = true
                    },
                    onSelectTheme = { vm.selectTheme(it) },
                    onOpenNowPlaying = { isNowPlayingOpen = true }
                )
            }

            editingTrack?.let { target ->
                TrackTagEditorDialog(
                    track = target,
                    onDismiss = { editingTrack = null },
                    onPickCoverArt = {
                        coverPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onSave = { updated ->
                        vm.updateTrackMetadata(updated)
                        editingTrack = null
                    }
                )
            }

            if (showGlobalSongDetector) {
                BounzeSongDetectorModal(
                    isOpen = true,
                    activeStreamUrl = playback.currentTrack?.uriString?.takeIf { it.startsWith("http") },
                    activeRadioStationName = playback.currentTrack?.album.orEmpty(),
                    localTracks = tracks,
                    onPlayDetectedSong = { detected ->
                        showGlobalSongDetector = false
                        val ytItem = YtMusicItem(
                            videoId = detected.youtubeVideoId.orEmpty(),
                            title = detected.title,
                            artist = detected.artist,
                            album = detected.album,
                            durationSec = 0L,
                            thumbnailUrl = detected.artworkUrl,
                            isVideo = false
                        )
                        if (ytItem.videoId.isNotBlank()) {
                            vm.playYouTubeMusicItem(ytItem, openVideo = false) { _ ->
                                nowPlayingInitialMode = "DECK"
                                isNowPlayingOpen = true
                            }
                        } else {
                            vm.showToast("Detected: ${detected.title} — ${detected.artist}")
                        }
                    },
                    onOpenDetectedLyrics = { detected ->
                        showGlobalSongDetector = false
                        vm.showToast("Loaded lyrics for ${detected.title}")
                        nowPlayingInitialMode = "LYRICS"
                        isNowPlayingOpen = true
                    },
                    onDismiss = { showGlobalSongDetector = false }
                )
            }

            // BOUNZE! IT — Swipe-Up Audio + Complete Tags + Art + Synced LRC Thrower & Catcher
            if (showBounzeDropModal) {
                val targetDropTrack = bounzeDropTrack ?: playback.currentTrack
                val dropLyrics = remember(targetDropTrack?.id, allLyrics) {
                    targetDropTrack?.let { t -> allLyrics.firstOrNull { it.trackId == t.id } }
                }
                com.example.orng.ui.BounzeDropModalScreen(
                    track = targetDropTrack,
                    lrcText = dropLyrics?.lrcText.orEmpty(),
                    translationText = dropLyrics?.translationText.orEmpty(),
                    lrcOffsetMs = dropLyrics?.offsetMs ?: 0L,
                    defaultDisplayName = account.displayName.ifBlank { "Bounzer" },
                    onImportedTrack = { pack ->
                        vm.importReceivedBounzePack(pack, playImmediately = false)
                    },
                    onShowToast = { vm.showToast(it) },
                    onDismiss = { showBounzeDropModal = false }
                )
            }

            if (showGlobalFullScreenVis) {
                PowerampFullScreenVisualizerDialog(
                    config = visConfig,
                    telemetry = telemetry,
                    track = playback.currentTrack,
                    isPlaying = playback.isPlaying,
                    reducedMotion = settings.reducedMotion,
                    activeLyricLine = activeLyricLine,
                    fpsCap = settings.visFpsCap,
                    fadeControlsSec = settings.visFadeControlsSec,
                    keepScreenOn = settings.visKeepScreenOn,
                    appWideEnabled = settings.appWideVisualizerBg,
                    onToggleAppWide = {
                        val next = !settings.appWideVisualizerBg
                        vm.updateSettings { it.copy(appWideVisualizerBg = next) }
                        vm.showToast(if (next) "Applied Visualizer Across Entire App!" else "App-Wide Visualizer OFF")
                    },
                    onShufflePreset = {
                        vm.updateVisualizer {
                            it.copy(
                                geometryId = VisualizerRegistry.geometries.random().id,
                                motionId = VisualizerRegistry.motions.random().id,
                                paletteId = VisualizerRegistry.palettes.random().id,
                                reactivityId = VisualizerRegistry.reactivities.random().id
                            )
                        }
                    },
                    onCycleGeometry = { delta ->
                        val list = VisualizerRegistry.geometries
                        val curIdx = list.indexOfFirst { it.id == visConfig.geometryId }.coerceAtLeast(0)
                        val nextIdx = (curIdx + delta + list.size) % list.size
                        vm.updateVisualizer { it.copy(geometryId = list[nextIdx].id) }
                    },
                    onTogglePlay = { vm.togglePlayPause() },
                    onSkipPrev = { vm.skipPrevious() },
                    onSkipNext = { vm.skipNext() },
                    onDismiss = { showGlobalFullScreenVis = false }
                )
            }
        }
    }
    }
}

/**
 * Dedicated Neo-Brutalist Right-Hand Studio Deck & Live Queue Split Pane for Tablets / Expanded Screens.
 * Gives large displays a genuine dual-pane workstation layout rather than a stretched phone UI
 */
@Composable
private fun TabletDockedStudioDeckPane(
    track: TrackEntity?,
    queue: List<TrackEntity>,
    queueIndex: Int,
    isPlaying: Boolean,
    progress: Float,
    bassEnergy: Float,
    onTogglePlay: () -> Unit,
    onSkipPrev: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenFullStage: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onSelectTrack: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val upcoming = remember(queue, queueIndex) {
        if (queue.isEmpty()) emptyList()
        else queue.drop((queueIndex + 1).coerceAtLeast(0)).take(5)
    }

    val deckShape = RoundedCornerShape(24.dp)
    val isLiveRadio = track?.id?.startsWith("stream_") == true

    Box(
        modifier = Modifier
            .width(310.dp)
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 6.dp, top = 10.dp, bottom = 12.dp, end = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(end = 5.dp, bottom = 5.dp)
                .offset(x = 5.dp, y = 5.dp)
                .clip(deckShape)
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 5.dp, bottom = 5.dp)
                .clip(deckShape)
                .background(tokens.palette.surface)
                .border(2.8.dp, tokens.palette.ink, deckShape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isLiveRadio) Color(0xFFFF4D9E) else Color(0xFFCCFF00))
                        .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = when {
                            isLiveRadio && isPlaying -> "● ON AIR · RADIO"
                            isPlaying -> "▶ STUDIO DECK · PLAYING"
                            else -> "STUDIO DECK · READY"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.5.sp
                        ),
                        color = Color(0xFF111111),
                        maxLines = 1,
                        softWrap = false
                    )
                }
                if (track != null) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFFD84D))
                            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            .bouncyClick { onOpenFullStage() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.OpenInFull, contentDescription = "Expand Stage", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                    }
                }
            }

        if (track == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.palette.surface2)
                    .border(2.4.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BounzeMascotCanvas(
                        mood = BounzyMood.HAPPY_BOUNCE,
                        accentColor = Color(0xFFCCFF00),
                        secondaryColor = Color(0xFFFF9DE2),
                        modifier = Modifier.size(86.dp)
                    )
                    Text(
                        text = "SELECT ANY TRACK TO SPIN",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                }
            }
        } else {
            // Framed uncropped square cover card with hard Neo-Brutal ink shadow
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 5.dp, bottom = 5.dp)
                    .bouncyClick { onOpenFullStage() }
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 5.dp, y = 5.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(tokens.palette.ink)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
                ) {
                    GenerativeAlbumCover(track = track, size = 260.dp, cornerRadius = 18.dp, modifier = Modifier.fillMaxSize())
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = tokens.palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${track.artist} · ${track.album}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont),
                    color = tokens.palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Crisp tactile progress ribbon
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(tokens.palette.surface2)
                    .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(5.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress.coerceIn(0.02f, 1f))
                        .background(Color(0xFFCCFF00))
                )
            }

            // Tactile Neo-Brutal transport deck
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.palette.surface2)
                        .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                        .bouncyClick { onSkipPrev() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = tokens.palette.ink)
                }
                Box(
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isPlaying) Color(0xFFFF9DE2) else Color(0xFFCCFF00))
                        .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                        .bouncyClick { onTogglePlay() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(26.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.palette.surface2)
                        .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                        .bouncyClick { onSkipNext() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = tokens.palette.ink)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF7CD4FF))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                        .bouncyClick { onOpenLyrics() }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("LYRICS", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFFD84D))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                        .bouncyClick { onOpenQueue() }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("QUEUE (${queue.size})", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                }
            }

            // Upcoming queue preview
            if (upcoming.isNotEmpty()) {
                Text(
                    text = "UP NEXT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    ),
                    color = tokens.palette.inkMuted
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    upcoming.forEach { up ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.palette.surface2)
                                .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                .bouncyClick { onSelectTrack(up) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GenerativeAlbumCover(track = up, size = 34.dp, cornerRadius = 6.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(up.title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(up.artist, style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun NeoBrutalToastBanner(data: SnackbarData) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .padding(end = 4.dp, bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(shape)
                .background(Color(0xFF111111))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Color(0xFFFFFBF0))
                .border(2.6.dp, Color(0xFF111111), shape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFCCFF00))
                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = data.visuals.message,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color(0xFF111111),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            data.visuals.actionLabel?.let { actionText ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF111111))
                        .clickable { data.performAction() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = actionText.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = Color(0xFFCCFF00)
                    )
                }
            }
        }
    }
}

@Composable
private fun CenteredVolumeHud(
    volume: Float,
    isMuted: Boolean,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val clamped = (if (isMuted) 0f else volume).coerceIn(0f, 1f)
    val pct = (clamped * 100).roundToInt()
    val segments = 16
    val activeSegs = ((pct / 100f) * segments).roundToInt().coerceIn(0, segments)
    val cardShape = RoundedCornerShape(22.dp)
    val levelAccent = when {
        isMuted || pct == 0 -> Color(0xFFFF6B6B)
        pct >= 82 -> Color(0xFFFF4D9E)
        pct >= 55 -> Color(0xFFFFD84D)
        else -> Color(0xFFCCFF00)
    }

    Box(modifier = Modifier.padding(end = 6.dp, bottom = 6.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 6.dp, y = 6.dp)
                .clip(cardShape)
                .background(Color(0xFF111111))
        )
        Column(
            modifier = Modifier
                .widthIn(min = 248.dp, max = 294.dp)
                .clip(cardShape)
                .background(Color(0xFF14151D))
                .border(3.dp, levelAccent, cardShape)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(levelAccent)
                        .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                        .clickable { onToggleMute() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isMuted || pct == 0) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = "Toggle Mute",
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = if (isMuted || pct == 0) "MUTE" else "$pct%",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    ),
                    color = Color.White
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF232533))
                        .border(1.6.dp, levelAccent, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isMuted || pct == 0) "0 dB" else "${((clamped - 1f) * 36f).roundToInt()} dB",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.5.sp
                        ),
                        color = levelAccent
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF0A0B10))
                    .border(2.dp, Color(0xFF2E3142), RoundedCornerShape(9.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { pos ->
                            val f = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onVolumeChange(f)
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onVolumeChange(f)
                        }
                    }
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until segments) {
                    val lit = i < activeSegs
                    val segColor = when {
                        !lit -> Color(0xFF222431)
                        i >= 13 -> Color(0xFFFF4D9E)
                        i >= 10 -> Color(0xFFFFD84D)
                        else -> Color(0xFFCCFF00)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(segColor)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(25 to 0.25f, 50 to 0.50f, 75 to 0.75f, 100 to 1.0f).forEach { (labelPct, frac) ->
                    val isNear = !isMuted && abs(pct - labelPct) <= 6
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (isNear) levelAccent else Color(0xFF232533))
                            .clickable { onVolumeChange(frac) }
                            .padding(vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$labelPct%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.sp
                            ),
                            color = if (isNear) Color(0xFF111111) else Color.White
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RetroMuseCapsuleDock(
    destinations: List<NavDest>,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onOpenCommandPalette: () -> Unit = {},
    onDiceRoll: () -> Unit = {}
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val isIosGlass = tokens.chromeStyle == ChromeStyle.IOS_LIQUID_GLASS
    val isObsidian = tokens.chromeStyle == ChromeStyle.POWERAMP_PRO
    val dockShape = RoundedCornerShape(if (isIosGlass) 32.dp else 28.dp)
    val shadowDp = when {
        isIosGlass -> 0.dp
        isObsidian -> 2.dp
        else -> 4.dp
    }
    val dockBg = when {
        isIosGlass && tokens.palette.isDark -> Color(0xD91A1626)
        isIosGlass -> Color(0xF0FFFFFF)
        tokens.palette.isDark -> Color(0xFF15161B)
        else -> Color(0xFF121216)
    }
    val dockBorderColor = when {
        isIosGlass && tokens.palette.isDark -> Color.White.copy(alpha = 0.24f)
        isIosGlass -> Color.Black.copy(alpha = 0.12f)
        tokens.palette.isDark -> tokens.palette.borderColor
        else -> Color(0xFF0A0A0D)
    }
    val dockBorderWidth = if (isIosGlass) 1.2.dp else 2.4.dp
    val dockIconIdle = if (isIosGlass && !tokens.palette.isDark) Color(0xFF5D5F70) else Color(0xFFC2C6D4)
    val activePillBg = if (isIosGlass) tokens.palette.accent.copy(alpha = if (tokens.palette.isDark) 0.30f else 0.16f) else tokens.palette.accent
    val activePillInk = if (isIosGlass) tokens.palette.accent else tokens.palette.onAccent

    var diceSpins by remember { mutableIntStateOf(0) }
    val diceRotation by animateFloatAsState(
        targetValue = diceSpins * 360f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "floating_dice_roll_rot"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .widthIn(max = 300.dp)
                .padding(end = shadowDp, bottom = shadowDp)
                .pointerInput(Unit) {
                    var dragY = 0f
                    detectVerticalDragGestures(
                        onDragStart = { dragY = 0f },
                        onVerticalDrag = { _, dragAmount -> dragY += dragAmount },
                        onDragEnd = {
                            if (dragY < -44f) {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                onOpenCommandPalette()
                            }
                            dragY = 0f
                        }
                    )
                }
        ) {
            if (shadowDp > 0.dp) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = shadowDp, y = shadowDp)
                        .background(
                            if (tokens.palette.isDark) tokens.palette.accent.copy(alpha = 0.72f) else Color(0xFF000000),
                            dockShape
                        )
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(dockShape)
                    .background(dockBg, dockShape)
                    .border(dockBorderWidth, dockBorderColor, dockShape)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { idx, dest ->
                    val selected = selectedTab == idx
                    val pillScale by animateFloatAsState(
                        targetValue = if (selected) 1.05f else 0.94f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
                        label = "dock_scale_$idx"
                    )
                    val bgCol by animateColorAsState(
                        targetValue = if (selected) activePillBg else Color.Transparent,
                        animationSpec = tween(180),
                        label = "dock_bg_$idx"
                    )
                    val fgCol = if (selected) activePillInk else dockIconIdle
                    val itemShape = RoundedCornerShape(22.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .graphicsLayer {
                                scaleX = pillScale
                                scaleY = pillScale
                            }
                            .clip(itemShape)
                            .background(bgCol, itemShape)
                            .then(
                                if (selected && !isIosGlass) {
                                    Modifier.border(2.dp, Color(0xFFFFFFFF).copy(alpha = 0.85f), itemShape)
                                } else Modifier
                            )
                            .combinedClickable(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onSelectTab(idx)
                                },
                                onLongClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    onOpenCommandPalette()
                                }
                            )
                            .testTag(dest.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = dest.icon,
                            contentDescription = dest.label,
                            tint = fgCol,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        val diceShape = RoundedCornerShape(18.dp)
        Box(modifier = Modifier.padding(end = shadowDp, bottom = shadowDp)) {
            if (shadowDp > 0.dp) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .offset(x = shadowDp, y = shadowDp)
                        .background(Color(0xFF000000), diceShape)
                )
            }
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(diceShape)
                    .background(Color(0xFFFFD84D), diceShape)
                    .border(2.4.dp, Color(0xFF111111), diceShape)
                    .combinedClickable(
                        onClick = {
                            diceSpins += 1
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onDiceRoll()
                        },
                        onLongClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            onOpenCommandPalette()
                        }
                    )
                    .testTag("floating_dice_roll_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Casino,
                    contentDescription = "Roll Random Track Dice",
                    tint = Color(0xFF111111),
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer { rotationZ = diceRotation }
                )
            }
        }
    }
}
