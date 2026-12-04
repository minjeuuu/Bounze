package com.example.orng.shortcuts

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R

/**
 * Typed actions dispatched when the user taps a long-press App Icon Shortcut
 * or a pinned Home Screen quick-action button.
 */
sealed class BounzeShortcutAction {
    data object PlayResume : BounzeShortcutAction()
    data object OpenSearch : BounzeShortcutAction()
    data object OpenKaraoke : BounzeShortcutAction()
    data object ShuffleAll : BounzeShortcutAction()
    data object OpenLiveRadio : BounzeShortcutAction()
    data class PlayTrackById(val trackId: String, val title: String) : BounzeShortcutAction()
}

/**
 * Manages Android App Shortcuts (Long-Press App Icon Quick Buttons) & Pinned Shortcuts:
 * - Static shortcuts live in `res/xml/shortcuts.xml` (Play/Resume, Search, Karaoke, Shuffle).
 * - Dynamic shortcuts update automatically with the user's latest played track + Live Radio.
 * - Supports pinning any quick action directly onto the Home Screen.
 */
object BounzeAppShortcutsManager {

    const val ACTION_PLAY_RESUME = "com.example.orng.SHORTCUT_PLAY_RESUME"
    const val ACTION_SEARCH = "com.example.orng.SHORTCUT_SEARCH"
    const val ACTION_KARAOKE = "com.example.orng.SHORTCUT_KARAOKE"
    const val ACTION_SHUFFLE = "com.example.orng.SHORTCUT_SHUFFLE"
    const val ACTION_RADIO = "com.example.orng.SHORTCUT_RADIO"
    const val ACTION_PLAY_TRACK = "com.example.orng.SHORTCUT_PLAY_TRACK"

    const val EXTRA_TRACK_ID = "extra_shortcut_track_id"
    const val EXTRA_TRACK_TITLE = "extra_shortcut_track_title"

    private const val DYN_ID_LAST_TRACK = "dyn_last_track"
    private const val DYN_ID_LIVE_RADIO = "dyn_live_radio"

    /**
     * Parses an incoming [Intent] in `MainActivity.onCreate` / `MainActivity.onNewIntent`.
     * Returns null if the intent is a normal app launch.
     */
    fun parseIntent(intent: Intent?): BounzeShortcutAction? {
        val action = intent?.action ?: return null
        return when (action) {
            ACTION_PLAY_RESUME -> BounzeShortcutAction.PlayResume
            ACTION_SEARCH -> BounzeShortcutAction.OpenSearch
            ACTION_KARAOKE -> BounzeShortcutAction.OpenKaraoke
            ACTION_SHUFFLE -> BounzeShortcutAction.ShuffleAll
            ACTION_RADIO -> BounzeShortcutAction.OpenLiveRadio
            ACTION_PLAY_TRACK -> {
                val id = intent.getStringExtra(EXTRA_TRACK_ID).orEmpty()
                val title = intent.getStringExtra(EXTRA_TRACK_TITLE).orEmpty()
                if (id.isNotBlank()) BounzeShortcutAction.PlayTrackById(id, title)
                else BounzeShortcutAction.PlayResume
            }
            else -> null
        }
    }

    /**
     * Publishes dynamic long-press shortcuts (e.g. Live Radio + the user's most recent track
     * with its album artwork). Safe to call on every track change.
     */
    fun updateDynamicShortcuts(
        context: Context,
        lastTrackId: String? = null,
        lastTrackTitle: String? = null,
        lastTrackArtist: String? = null,
        lastTrackArtwork: Bitmap? = null
    ) {
        runCatching {
            val dynamicList = mutableListOf<ShortcutInfoCompat>()

            if (!lastTrackId.isNullOrBlank() && !lastTrackTitle.isNullOrBlank()) {
                val trackIntent = Intent(context, MainActivity::class.java).apply {
                    action = ACTION_PLAY_TRACK
                    putExtra(EXTRA_TRACK_ID, lastTrackId)
                    putExtra(EXTRA_TRACK_TITLE, lastTrackTitle)
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val icon = if (lastTrackArtwork != null && !lastTrackArtwork.isRecycled) {
                    IconCompat.createWithAdaptiveBitmap(lastTrackArtwork)
                } else {
                    IconCompat.createWithResource(context, R.drawable.ic_shortcut_play)
                }
                val shortLabel = lastTrackTitle.take(22)
                val longLabel = if (!lastTrackArtist.isNullOrBlank()) {
                    "Play $lastTrackTitle · $lastTrackArtist".take(42)
                } else {
                    "Play $lastTrackTitle".take(42)
                }
                dynamicList.add(
                    ShortcutInfoCompat.Builder(context, DYN_ID_LAST_TRACK)
                        .setShortLabel(shortLabel)
                        .setLongLabel(longLabel)
                        .setIcon(icon)
                        .setIntent(trackIntent)
                        .setRank(0)
                        .build()
                )
            }

            val radioIntent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_RADIO
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            dynamicList.add(
                ShortcutInfoCompat.Builder(context, DYN_ID_LIVE_RADIO)
                    .setShortLabel("Live Radio")
                    .setLongLabel("Open Live Radio & Lyrics")
                    .setIcon(IconCompat.createWithResource(context, R.drawable.ic_shortcut_radio))
                    .setIntent(radioIntent)
                    .setRank(1)
                    .build()
            )

            ShortcutManagerCompat.setDynamicShortcuts(context, dynamicList)
        }
    }

    /**
     * Requests the launcher (Samsung One UI / Pixel) to pin a dedicated quick button
     * directly onto the user's Home Screen.
     */
    fun requestPinQuickButton(
        context: Context,
        shortcutId: String,
        shortLabel: String,
        action: String,
        iconResId: Int
    ): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val intent = Intent(context, MainActivity::class.java).apply {
            this.action = action
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val info = ShortcutInfoCompat.Builder(context, shortcutId)
            .setShortLabel(shortLabel)
            .setLongLabel(shortLabel)
            .setIcon(IconCompat.createWithResource(context, iconResId))
            .setIntent(intent)
            .build()
        return runCatching {
            ShortcutManagerCompat.requestPinShortcut(context, info, null)
        }.getOrDefault(false)
    }
}
