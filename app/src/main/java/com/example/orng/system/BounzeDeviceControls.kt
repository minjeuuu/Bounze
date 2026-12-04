package com.example.orng.system

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.service.controls.Control
import android.service.controls.ControlsProviderService
import android.service.controls.DeviceTypes
import android.service.controls.actions.BooleanAction
import android.service.controls.actions.ControlAction
import android.service.controls.templates.ControlButton
import android.service.controls.templates.StatelessTemplate
import android.service.controls.templates.ToggleTemplate
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import com.example.MainActivity
import com.example.R
import java.util.concurrent.Flow
import java.util.function.Consumer

object BounzeSystemActions {
    const val ACTION_OPEN_SONG_DETECTOR = "com.anmnso.bounze.ACTION_OPEN_SONG_DETECTOR"
    const val ACTION_OPEN_FULLSCREEN_VIS = "com.anmnso.bounze.ACTION_OPEN_FULLSCREEN_VIS"
    const val ACTION_TOGGLE_PLAYBACK = "com.anmnso.bounze.ACTION_TOGGLE_PLAYBACK"
    const val ACTION_TOGGLE_KARAOKE = "com.anmnso.bounze.ACTION_TOGGLE_KARAOKE"

    @Volatile
    var liveTrackTitle: String = "BOUNZE! Hi-Fi Deck"
    @Volatile
    var liveTrackArtist: String = "Ready to spin"
    @Volatile
    var liveIsPlaying: Boolean = false
    @Volatile
    var liveKaraokeOn: Boolean = false
}

/**
 * Android Quick Settings Shade Tile ("Detect Song · BOUNZE!").
 * Lets users launch BOUNZE!'s Acoustic Song Detector from anywhere on their phone
 * with a single pull-down tap!
 */
class BounzeSongDetectorTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            label = "Detect Song"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = "BOUNZE! Radar"
            }
            state = Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            action = BounzeSystemActions.ACTION_OPEN_SONG_DETECTOR
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                4011,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}

/**
 * Android 11+ Device Controls Provider ("Device Controls" in Quick Settings / Power Menu / Lockscreen).
 * Adds native OS Device Control cards for:
 *  1. Song Detector Radar (instant launch)
 *  2. BOUNZE! Playback (Play/Pause)
 *  3. Karaoke Vocal Strip (Toggle)
 *  4. Full-Screen Visualizer (Poweramp-style theater launch)
 */
@RequiresApi(Build.VERSION_CODES.R)
class BounzeDeviceControlsService : ControlsProviderService() {

    private companion object {
        const val CTRL_SONG_DETECTOR = "bounze_ctrl_song_detector"
        const val CTRL_PLAYBACK = "bounze_ctrl_playback"
        const val CTRL_KARAOKE = "bounze_ctrl_karaoke"
        const val CTRL_VISUALIZER = "bounze_ctrl_visualizer"
    }

    private fun pendingIntentFor(action: String, reqCode: Int): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            this.action = action
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(
            this,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildStatelessControls(): List<Control> {
        val icon = Icon.createWithResource(this, R.drawable.ic_launcher_foreground)
        return listOf(
            Control.StatelessBuilder(CTRL_SONG_DETECTOR, pendingIntentFor(BounzeSystemActions.ACTION_OPEN_SONG_DETECTOR, 5001))
                .setTitle("Song Detector")
                .setSubtitle("Identify playing music")
                .setStructure("BOUNZE!")
                .setZone("Audio Radar")
                .setDeviceType(DeviceTypes.TYPE_REMOTE_CONTROL)
                .setCustomIcon(icon)
                .build(),
            Control.StatelessBuilder(CTRL_PLAYBACK, pendingIntentFor(BounzeSystemActions.ACTION_TOGGLE_PLAYBACK, 5002))
                .setTitle("BOUNZE! Deck")
                .setSubtitle("Play / Pause music")
                .setStructure("BOUNZE!")
                .setZone("Hi-Fi Player")
                .setDeviceType(DeviceTypes.TYPE_TV)
                .setCustomIcon(icon)
                .build(),
            Control.StatelessBuilder(CTRL_KARAOKE, pendingIntentFor(BounzeSystemActions.ACTION_TOGGLE_KARAOKE, 5003))
                .setTitle("Karaoke Mode")
                .setSubtitle("Vocal remover DSP")
                .setStructure("BOUNZE!")
                .setZone("Studio DSP")
                .setDeviceType(DeviceTypes.TYPE_GENERIC_ON_OFF)
                .setCustomIcon(icon)
                .build(),
            Control.StatelessBuilder(CTRL_VISUALIZER, pendingIntentFor(BounzeSystemActions.ACTION_OPEN_FULLSCREEN_VIS, 5004))
                .setTitle("Full-Screen Visualizer")
                .setSubtitle("Live reactive theater")
                .setStructure("BOUNZE!")
                .setZone("Visuals")
                .setDeviceType(DeviceTypes.TYPE_DISPLAY)
                .setCustomIcon(icon)
                .build()
        )
    }

    private fun buildStatefulControl(controlId: String): Control {
        val icon = Icon.createWithResource(this, R.drawable.ic_launcher_foreground)
        return when (controlId) {
            CTRL_SONG_DETECTOR -> Control.StatefulBuilder(
                CTRL_SONG_DETECTOR,
                pendingIntentFor(BounzeSystemActions.ACTION_OPEN_SONG_DETECTOR, 5001)
            )
                .setTitle("Song Detector")
                .setSubtitle("Tap to identify song")
                .setStructure("BOUNZE!")
                .setZone("Audio Radar")
                .setDeviceType(DeviceTypes.TYPE_REMOTE_CONTROL)
                .setStatus(Control.STATUS_OK)
                .setStatusText("Ready")
                .setCustomIcon(icon)
                .setControlTemplate(StatelessTemplate("detect_btn"))
                .build()

            CTRL_PLAYBACK -> Control.StatefulBuilder(
                CTRL_PLAYBACK,
                pendingIntentFor(BounzeSystemActions.ACTION_TOGGLE_PLAYBACK, 5002)
            )
                .setTitle(BounzeSystemActions.liveTrackTitle.take(28))
                .setSubtitle(BounzeSystemActions.liveTrackArtist.take(28))
                .setStructure("BOUNZE!")
                .setZone("Hi-Fi Player")
                .setDeviceType(DeviceTypes.TYPE_TV)
                .setStatus(Control.STATUS_OK)
                .setStatusText(if (BounzeSystemActions.liveIsPlaying) "Playing" else "Paused")
                .setCustomIcon(icon)
                .setControlTemplate(
                    ToggleTemplate(
                        "play_toggle",
                        ControlButton(BounzeSystemActions.liveIsPlaying, "Play or Pause")
                    )
                )
                .build()

            CTRL_KARAOKE -> Control.StatefulBuilder(
                CTRL_KARAOKE,
                pendingIntentFor(BounzeSystemActions.ACTION_TOGGLE_KARAOKE, 5003)
            )
                .setTitle("Karaoke Mode")
                .setSubtitle("Real-time vocal strip")
                .setStructure("BOUNZE!")
                .setZone("Studio DSP")
                .setDeviceType(DeviceTypes.TYPE_GENERIC_ON_OFF)
                .setStatus(Control.STATUS_OK)
                .setStatusText(if (BounzeSystemActions.liveKaraokeOn) "Active" else "Off")
                .setCustomIcon(icon)
                .setControlTemplate(
                    ToggleTemplate(
                        "karaoke_toggle",
                        ControlButton(BounzeSystemActions.liveKaraokeOn, "Toggle Karaoke")
                    )
                )
                .build()

            else -> Control.StatefulBuilder(
                CTRL_VISUALIZER,
                pendingIntentFor(BounzeSystemActions.ACTION_OPEN_FULLSCREEN_VIS, 5004)
            )
                .setTitle("Full-Screen Visualizer")
                .setSubtitle("Poweramp-style canvas")
                .setStructure("BOUNZE!")
                .setZone("Visuals")
                .setDeviceType(DeviceTypes.TYPE_DISPLAY)
                .setStatus(Control.STATUS_OK)
                .setStatusText("Launch")
                .setCustomIcon(icon)
                .setControlTemplate(StatelessTemplate("vis_btn"))
                .build()
        }
    }

    override fun createPublisherForAllAvailable(): Flow.Publisher<Control> =
        Flow.Publisher { subscriber ->
            subscriber.onSubscribe(object : Flow.Subscription {
                private var sent = false
                override fun request(n: Long) {
                    if (!sent && n > 0) {
                        sent = true
                        buildStatelessControls().forEach { subscriber.onNext(it) }
                        subscriber.onComplete()
                    }
                }
                override fun cancel() = Unit
            })
        }

    override fun createPublisherFor(controlIds: MutableList<String>): Flow.Publisher<Control> =
        Flow.Publisher { subscriber ->
            subscriber.onSubscribe(object : Flow.Subscription {
                private var sent = false
                override fun request(n: Long) {
                    if (!sent && n > 0) {
                        sent = true
                        controlIds.forEach { id -> subscriber.onNext(buildStatefulControl(id)) }
                        subscriber.onComplete()
                    }
                }
                override fun cancel() = Unit
            })
        }

    override fun performControlAction(
        controlId: String,
        action: ControlAction,
        consumer: Consumer<Int>
    ) {
        when (controlId) {
            CTRL_SONG_DETECTOR -> {
                val i = Intent(this, MainActivity::class.java).apply {
                    this.action = BounzeSystemActions.ACTION_OPEN_SONG_DETECTOR
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                runCatching { startActivity(i) }
                consumer.accept(ControlAction.RESPONSE_OK)
            }
            CTRL_PLAYBACK -> {
                if (action is BooleanAction) {
                    BounzeSystemActions.liveIsPlaying = action.newState
                }
                val i = Intent(this, MainActivity::class.java).apply {
                    this.action = BounzeSystemActions.ACTION_TOGGLE_PLAYBACK
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                runCatching { startActivity(i) }
                consumer.accept(ControlAction.RESPONSE_OK)
            }
            CTRL_KARAOKE -> {
                if (action is BooleanAction) {
                    BounzeSystemActions.liveKaraokeOn = action.newState
                }
                val i = Intent(this, MainActivity::class.java).apply {
                    this.action = BounzeSystemActions.ACTION_TOGGLE_KARAOKE
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                runCatching { startActivity(i) }
                consumer.accept(ControlAction.RESPONSE_OK)
            }
            CTRL_VISUALIZER -> {
                val i = Intent(this, MainActivity::class.java).apply {
                    this.action = BounzeSystemActions.ACTION_OPEN_FULLSCREEN_VIS
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                runCatching { startActivity(i) }
                consumer.accept(ControlAction.RESPONSE_OK)
            }
            else -> consumer.accept(ControlAction.RESPONSE_FAIL)
        }
    }
}

/**
 * Helper to query active audio output devices and launch the Android System Media Output Switcher.
 */
object BounzeAudioOutputHelper {
    data class OutputRouteInfo(
        val label: String,
        val detail: String,
        val isBluetooth: Boolean,
        val isUsbOrWired: Boolean
    )

    fun activeOutputRoute(context: Context): OutputRouteInfo {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return OutputRouteInfo("Phone Speaker", "Internal DAC", false, false)
        val devices = runCatching { am.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull().orEmpty()
        val bt = devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && it.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
        }
        if (bt != null) {
            return OutputRouteInfo(
                label = bt.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio",
                detail = "Wireless BT A2DP",
                isBluetooth = true,
                isUsbOrWired = false
            )
        }
        val usb = devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_DEVICE
        }
        if (usb != null) {
            return OutputRouteInfo(
                label = usb.productName?.toString()?.takeIf { it.isNotBlank() } ?: "USB Hi-Res DAC",
                detail = "Direct USB Audio",
                isBluetooth = false,
                isUsbOrWired = true
            )
        }
        val wired = devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
        }
        if (wired != null) {
            return OutputRouteInfo("Wired Headphones", "3.5mm Analog Jack", false, true)
        }
        return OutputRouteInfo("Device Speaker", "Built-in Output", false, false)
    }

    fun openSystemOutputSwitcher(context: Context) {
        val switcherIntent = Intent("com.android.systemui.action.LAUNCH_MEDIA_OUTPUT_DIALOG").apply {
            setPackage("com.android.systemui")
            putExtra("package_name", context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(switcherIntent)
            true
        }.getOrDefault(false)
        if (launched) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val volPanel = Intent(Settings.Panel.ACTION_VOLUME).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(volPanel); true }.getOrDefault(false)) return
        }
        runCatching {
            context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
