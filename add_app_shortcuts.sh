#!/data/data/com.termux/files/usr/bin/bash
set -e

if [ ! -d ".git" ]; then
  echo "Error: Run this script inside your ~/Bounze repository folder."
  exit 1
fi

DRAW_DIR="app/src/main/res/drawable"
XML_DIR="app/src/main/res/xml"
VAL_DIR="app/src/main/res/values"
SHORTCUT_PKG_DIR="app/src/main/java/com/example/orng/shortcuts"
MANIFEST="app/src/main/AndroidManifest.xml"

mkdir -p "$DRAW_DIR" "$XML_DIR" "$VAL_DIR" "$SHORTCUT_PKG_DIR"

echo "1. Pulling latest main..."
git pull --rebase origin main || true

echo "2. Creating Neo-Brutalist shortcut vector icons..."

cat > "$DRAW_DIR/ic_shortcut_play.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="48dp"
    android:height="48dp"
    android:viewportWidth="48"
    android:viewportHeight="48">
    <path
        android:fillColor="#CCFF00"
        android:pathData="M24,2A22,22 0 1,1 2,24A22,22 0 0,1 24,2Z" />
    <path
        android:fillColor="#00000000"
        android:strokeColor="#141218"
        android:strokeWidth="2.5"
        android:pathData="M24,3.25A20.75,20.75 0 1,1 3.25,24A20.75,20.75 0 0,1 24,3.25Z" />
    <path
        android:fillColor="#141218"
        android:pathData="M19,15.5L34,24L19,32.5Z" />
</vector>
EOF

cat > "$DRAW_DIR/ic_shortcut_search.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="48dp"
    android:height="48dp"
    android:viewportWidth="48"
    android:viewportHeight="48">
    <path
        android:fillColor="#7CD4FF"
        android:pathData="M24,2A22,22 0 1,1 2,24A22,22 0 0,1 24,2Z" />
    <path
        android:fillColor="#00000000"
        android:strokeColor="#141218"
        android:strokeWidth="2.5"
        android:pathData="M24,3.25A20.75,20.75 0 1,1 3.25,24A20.75,20.75 0 0,1 24,3.25Z" />
    <path
        android:fillColor="#141218"
        android:pathData="M22,14a8,8 0 1,0 5.03,14.23l5.37,5.37 2.12,-2.12 -5.37,-5.37A8,8 0 0,0 22,14zM22,17a5,5 0 1,1 0,10 5,5 0 0,1 0,-10z" />
</vector>
EOF

cat > "$DRAW_DIR/ic_shortcut_karaoke.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="48dp"
    android:height="48dp"
    android:viewportWidth="48"
    android:viewportHeight="48">
    <path
        android:fillColor="#FF9DE2"
        android:pathData="M24,2A22,22 0 1,1 2,24A22,22 0 0,1 24,2Z" />
    <path
        android:fillColor="#00000000"
        android:strokeColor="#141218"
        android:strokeWidth="2.5"
        android:pathData="M24,3.25A20.75,20.75 0 1,1 3.25,24A20.75,20.75 0 0,1 24,3.25Z" />
    <path
        android:fillColor="#141218"
        android:pathData="M24,26c2.21,0 4,-1.79 4,-4v-7c0,-2.21 -1.79,-4 -4,-4s-4,1.79 -4,4v7c0,2.21 1.79,4 4,4zM31,22c0,3.87 -3.13,7 -7,7s-7,-3.13 -7,-7h-2.5c0,4.76 3.53,8.68 8.12,9.38V36h2.75v-4.62c4.59,-0.7 8.13,-4.62 8.13,-9.38H31z" />
</vector>
EOF

cat > "$DRAW_DIR/ic_shortcut_shuffle.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="48dp"
    android:height="48dp"
    android:viewportWidth="48"
    android:viewportHeight="48">
    <path
        android:fillColor="#FFD84D"
        android:pathData="M24,2A22,22 0 1,1 2,24A22,22 0 0,1 24,2Z" />
    <path
        android:fillColor="#00000000"
        android:strokeColor="#141218"
        android:strokeWidth="2.5"
        android:pathData="M24,3.25A20.75,20.75 0 1,1 3.25,24A20.75,20.75 0 0,1 24,3.25Z" />
    <path
        android:fillColor="#141218"
        android:pathData="M29,15h5v5l-1.8,-1.8 -3.9,3.9 -2.1,-2.1 3.9,-3.9L29,15zM15,17h3.2l4.2,4.2 -2.1,2.1L16.8,19.8H15V17zM29,33l1.1,-1.1 -3.9,-3.9 2.1,-2.1 3.9,3.9L34,28v5h-5zM15,28.2h1.8l10.2,-10.2 2.1,2.1L18.2,31H15v-2.8z" />
</vector>
EOF

cat > "$DRAW_DIR/ic_shortcut_radio.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="48dp"
    android:height="48dp"
    android:viewportWidth="48"
    android:viewportHeight="48">
    <path
        android:fillColor="#C7B8FF"
        android:pathData="M24,2A22,22 0 1,1 2,24A22,22 0 0,1 24,2Z" />
    <path
        android:fillColor="#00000000"
        android:strokeColor="#141218"
        android:strokeWidth="2.5"
        android:pathData="M24,3.25A20.75,20.75 0 1,1 3.25,24A20.75,20.75 0 0,1 24,3.25Z" />
    <path
        android:fillColor="#141218"
        android:pathData="M14,20c-1.1,0 -2,0.9 -2,2v10c0,1.1 0.9,2 2,2h20c1.1,0 2,-0.9 2,-2V22c0,-1.1 -0.9,-2 -2,-2H19.8l8.9,-3.6 -0.8,-2.1L14,20zM19,30.5a3.5,3.5 0 1,1 0,-7 3.5,3.5 0 0,1 0,7zM33,25h-7v-2h7v2zM33,29h-7v-2h7v2z" />
</vector>
EOF

echo "3. Creating shortcut string resources..."

cat > "$VAL_DIR/strings_shortcuts.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="shortcut_play_short">Play / Resume</string>
    <string name="shortcut_play_long">Resume BOUNZE! Playback</string>
    <string name="shortcut_search_short">Search Music</string>
    <string name="shortcut_search_long">Search Songs, Albums &amp; Artists</string>
    <string name="shortcut_karaoke_short">Karaoke Mode</string>
    <string name="shortcut_karaoke_long">Open Karaoke &amp; Live Lyrics</string>
    <string name="shortcut_shuffle_short">Shuffle Mix</string>
    <string name="shortcut_shuffle_long">Shuffle All Tracks</string>
    <string name="shortcut_disabled_msg">Shortcut unavailable</string>
</resources>
EOF

echo "4. Creating res/xml/shortcuts.xml..."

cat > "$XML_DIR/shortcuts.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shortcuts xmlns:android="http://schemas.android.com/apk/res/android">

    <shortcut
        android:shortcutId="shortcut_play_resume"
        android:enabled="true"
        android:icon="@drawable/ic_shortcut_play"
        android:shortcutShortLabel="@string/shortcut_play_short"
        android:shortcutLongLabel="@string/shortcut_play_long"
        android:shortcutDisabledMessage="@string/shortcut_disabled_msg">
        <intent
            android:action="com.example.orng.SHORTCUT_PLAY_RESUME"
            android:targetPackage="com.example.orng"
            android:targetClass="com.example.MainActivity" />
        <categories android:name="android.shortcut.conversation" />
    </shortcut>

    <shortcut
        android:shortcutId="shortcut_search"
        android:enabled="true"
        android:icon="@drawable/ic_shortcut_search"
        android:shortcutShortLabel="@string/shortcut_search_short"
        android:shortcutLongLabel="@string/shortcut_search_long"
        android:shortcutDisabledMessage="@string/shortcut_disabled_msg">
        <intent
            android:action="com.example.orng.SHORTCUT_SEARCH"
            android:targetPackage="com.example.orng"
            android:targetClass="com.example.MainActivity" />
    </shortcut>

    <shortcut
        android:shortcutId="shortcut_karaoke"
        android:enabled="true"
        android:icon="@drawable/ic_shortcut_karaoke"
        android:shortcutShortLabel="@string/shortcut_karaoke_short"
        android:shortcutLongLabel="@string/shortcut_karaoke_long"
        android:shortcutDisabledMessage="@string/shortcut_disabled_msg">
        <intent
            android:action="com.example.orng.SHORTCUT_KARAOKE"
            android:targetPackage="com.example.orng"
            android:targetClass="com.example.MainActivity" />
    </shortcut>

    <shortcut
        android:shortcutId="shortcut_shuffle"
        android:enabled="true"
        android:icon="@drawable/ic_shortcut_shuffle"
        android:shortcutShortLabel="@string/shortcut_shuffle_short"
        android:shortcutLongLabel="@string/shortcut_shuffle_long"
        android:shortcutDisabledMessage="@string/shortcut_disabled_msg">
        <intent
            android:action="com.example.orng.SHORTCUT_SHUFFLE"
            android:targetPackage="com.example.orng"
            android:targetClass="com.example.MainActivity" />
    </shortcut>

</shortcuts>
EOF

echo "5. Creating BounzeAppShortcutsManager.kt..."

cat > "$SHORTCUT_PKG_DIR/BounzeAppShortcutsManager.kt" <<'EOF'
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
EOF

echo "6. Wiring shortcuts.xml into AndroidManifest.xml (and syncing targetPackage)..."

python3 - <<'PYEOF'
import re

manifest_path = "app/src/main/AndroidManifest.xml"
shortcuts_path = "app/src/main/res/xml/shortcuts.xml"

with open(manifest_path, "r", encoding="utf-8") as f:
    manifest = f.read()

# Detect real applicationId from build.gradle.kts if available so targetPackage matches 100%
app_id = "com.example.orng"
for gradle_file in ["app/build.gradle.kts", "app/build.gradle"]:
    try:
        with open(gradle_file, "r", encoding="utf-8") as gf:
            gtxt = gf.read()
        m = re.search(r'applicationId\s*=?\s*["\']([^"\']+)["\']', gtxt)
        if m:
            app_id = m.group(1)
            break
    except FileNotFoundError:
        pass

with open(shortcuts_path, "r", encoding="utf-8") as sf:
    sxml = sf.read()
sxml = sxml.replace('android:targetPackage="com.example.orng"', f'android:targetPackage="{app_id}"')
with open(shortcuts_path, "w", encoding="utf-8") as sf:
    sf.write(sxml)
print(f"Synced shortcuts.xml targetPackage -> {app_id}")

meta_tag = '            <meta-data\n                android:name="android.app.shortcuts"\n                android:resource="@xml/shortcuts" />\n'

if 'android.app.shortcuts' not in manifest:
    # Find the LAUNCHER activity block and insert meta-data before its closing </activity>
    launcher_idx = manifest.find("android.intent.category.LAUNCHER")
    assert launcher_idx != -1, "Could not find LAUNCHER activity in AndroidManifest.xml"
    close_idx = manifest.find("</activity>", launcher_idx)
    assert close_idx != -1, "Could not find closing </activity> for LAUNCHER activity"
    manifest = manifest[:close_idx] + meta_tag + "        " + manifest[close_idx:]
    with open(manifest_path, "w", encoding="utf-8") as f:
        f.write(manifest)
    print("Injected android.app.shortcuts meta-data into AndroidManifest.xml.")
else:
    print("android.app.shortcuts already present in AndroidManifest.xml.")
PYEOF

echo "7. Committing and pushing to main..."
git add "$DRAW_DIR" "$XML_DIR/shortcuts.xml" "$VAL_DIR/strings_shortcuts.xml" "$SHORTCUT_PKG_DIR/BounzeAppShortcutsManager.kt" "$MANIFEST"
git commit -m "feat(shortcuts): add long-press app icon quick buttons (Play, Search, Karaoke, Shuffle + dynamic shortcuts)"
git push origin main

echo "Done! Rebuild and install the APK, then long-press the BOUNZE! app icon."
