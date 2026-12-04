#!/data/data/com.termux/files/usr/bin/bash
set -e

if [ ! -d ".git" ]; then
  echo "Error: Run this script inside your ~/Bounze repository folder."
  exit 1
fi

DRAW_DIR="app/src/main/res/drawable"
LAY_DIR="app/src/main/res/layout"
SVC_FILE="app/src/main/java/com/example/orng/audio/OrngPlaybackService.kt"

git pull --rebase origin main || true

echo "1. Creating real vector icons for Karaoke & Speed notification buttons..."

cat > "$DRAW_DIR/ic_notif_karaoke_off.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#B3FFFFFF"
        android:pathData="M12,14c1.66,0 3,-1.34 3,-3V5c0,-1.66 -1.34,-3 -3,-3S9,3.34 9,5v6C9,12.66 10.34,14 12,14zM17.3,11c0,3 -2.54,5.1 -5.3,5.1S6.7,14 6.7,11H5c0,3.41 2.72,6.23 6,6.72V21h2v-3.28c3.28,-0.49 6,-3.31 6,-6.72H17.3z" />
</vector>
EOF

cat > "$DRAW_DIR/ic_notif_karaoke_on.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#FFFFFFFF"
        android:pathData="M12,14c1.66,0 3,-1.34 3,-3V5c0,-1.66 -1.34,-3 -3,-3S9,3.34 9,5v6C9,12.66 10.34,14 12,14zM17.3,11c0,3 -2.54,5.1 -5.3,5.1S6.7,14 6.7,11H5c0,3.41 2.72,6.23 6,6.72V21h2v-3.28c3.28,-0.49 6,-3.31 6,-6.72H17.3zM19,3.5a2,2 0 1,0 0,4a2,2 0 1,0 0,-4z" />
</vector>
EOF

cat > "$DRAW_DIR/ic_notif_speed.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#FFFFFFFF"
        android:pathData="M20.38,8.57l-1.23,1.85a8,8 0 0,1 -0.22,7.58H5.07A8,8 0 0,1 15.58,6.85l1.85,-1.23A10,10 0 0,0 3.35,19a2,2 0 0,0 1.72,1h13.85a2,2 0 0,0 1.74,-1 10,10 0 0,0 -0.27,-10.44zM10.59,15.41a2,2 0 0,0 2.83,0l5.66,-8.49 -8.49,5.66a2,2 0 0,0 0,2.83z" />
</vector>
EOF

echo "2. Fixing the 3 RemoteViews-safe widget preview layouts..."

cat > "$LAY_DIR/widget_preview_studio_deck_pro.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_card_obsidian_lime"
    android:orientation="vertical"
    android:padding="14dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:gravity="center_vertical"
        android:orientation="horizontal">

        <TextView
            android:layout_width="50dp"
            android:layout_height="50dp"
            android:background="@drawable/bg_wp_pill_lime"
            android:gravity="center"
            android:text="♫"
            android:textColor="#111111"
            android:textSize="22sp"
            android:textStyle="bold" />

        <LinearLayout
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_marginHorizontal="10dp"
            android:layout_weight="1"
            android:orientation="vertical">

            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:ellipsize="end"
                android:maxLines="1"
                android:text="Midnight Velvet"
                android:textColor="#FFFFFF"
                android:textSize="15sp"
                android:textStyle="bold" />

            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:ellipsize="end"
                android:maxLines="1"
                android:text="BOUNZE Studio"
                android:textColor="#B4B8C8"
                android:textSize="11sp" />

            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:fontFamily="monospace"
                android:maxLines="1"
                android:text="FLAC · 24-bit · 48 kHz"
                android:textColor="#CCFF00"
                android:textSize="9sp"
                android:textStyle="bold" />
        </LinearLayout>

        <TextView
            android:layout_width="40dp"
            android:layout_height="40dp"
            android:background="@drawable/bg_wp_pill_lime"
            android:gravity="center"
            android:text="▶"
            android:textColor="#111111"
            android:textSize="16sp"
            android:textStyle="bold" />
    </LinearLayout>

    <TextView
        android:layout_width="match_parent"
        android:layout_height="6dp"
        android:layout_marginTop="10dp"
        android:background="@drawable/bg_wp_pill_lime"
        android:text="" />
</LinearLayout>
EOF

cat > "$LAY_DIR/widget_preview_spectrum_bars.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_card_obsidian_cyan"
    android:orientation="vertical"
    android:padding="13dp">

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:ellipsize="end"
        android:maxLines="1"
        android:text="Midnight Velvet"
        android:textColor="#FFFFFF"
        android:textSize="14sp"
        android:textStyle="bold" />

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_marginTop="10dp"
        android:layout_weight="1"
        android:gravity="bottom"
        android:orientation="horizontal">

        <TextView android:layout_width="0dp" android:layout_height="28dp" android:layout_marginEnd="4dp" android:layout_weight="1" android:background="#CCFF00" android:text="" />
        <TextView android:layout_width="0dp" android:layout_height="48dp" android:layout_marginEnd="4dp" android:layout_weight="1" android:background="#FF9DE2" android:text="" />
        <TextView android:layout_width="0dp" android:layout_height="56dp" android:layout_marginEnd="4dp" android:layout_weight="1" android:background="#CCFF00" android:text="" />
        <TextView android:layout_width="0dp" android:layout_height="38dp" android:layout_marginEnd="4dp" android:layout_weight="1" android:background="#FF9DE2" android:text="" />
        <TextView android:layout_width="0dp" android:layout_height="50dp" android:layout_marginEnd="4dp" android:layout_weight="1" android:background="#CCFF00" android:text="" />
        <TextView android:layout_width="0dp" android:layout_height="32dp" android:layout_weight="1" android:background="#FF9DE2" android:text="" />
    </LinearLayout>
</LinearLayout>
EOF

cat > "$LAY_DIR/widget_preview_y2k_window.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_card_y2k"
    android:orientation="vertical"
    android:padding="12dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:background="@drawable/bg_wp_card_lilac"
        android:orientation="horizontal"
        android:paddingHorizontal="10dp"
        android:paddingVertical="5dp">

        <TextView
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:fontFamily="monospace"
            android:text="||| PLAYER.EXE"
            android:textColor="#422258"
            android:textSize="10sp"
            android:textStyle="bold" />

        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:fontFamily="monospace"
            android:text="_ [] X"
            android:textColor="#422258"
            android:textSize="10sp"
            android:textStyle="bold" />
    </LinearLayout>

    <TextView
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:ellipsize="end"
        android:gravity="center_vertical"
        android:maxLines="1"
        android:text="Midnight Velvet — BOUNZE Studio"
        android:textColor="#422258"
        android:textSize="13sp"
        android:textStyle="bold" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="10dp"
        android:background="@drawable/bg_wp_card_pink"
        android:text="" />
</LinearLayout>
EOF

echo "3. Updating OrngPlaybackService.kt custom notification icons..."
python3 - <<'PYEOF'
path = "app/src/main/java/com/example/orng/audio/OrngPlaybackService.kt"
with open(path, "r", encoding="utf-8") as f:
    src = f.read()

old_block = '''        val karaokeBtn = CommandButton.Builder(CommandButton.ICON_UNDEFINED)
            .setDisplayName(if (karaokeOn) "Karaoke On" else "Karaoke Off")
            .setIconResId(R.drawable.ic_notif_brutal_play)
            .setSessionCommand(SessionCommand(CMD_TOGGLE_KARAOKE, Bundle.EMPTY))
            .build()

        val speedBtn = CommandButton.Builder(CommandButton.ICON_UNDEFINED)
            .setDisplayName("Speed $speedLabel")
            .setIconResId(R.drawable.ic_notif_brutal_play)
            .setSessionCommand(SessionCommand(CMD_CYCLE_SPEED, Bundle.EMPTY))
            .build()'''

new_block = '''        val karaokeBtn = CommandButton.Builder(CommandButton.ICON_UNDEFINED)
            .setDisplayName(if (karaokeOn) "Karaoke On" else "Karaoke Off")
            .setIconResId(if (karaokeOn) R.drawable.ic_notif_karaoke_on else R.drawable.ic_notif_karaoke_off)
            .setSessionCommand(SessionCommand(CMD_TOGGLE_KARAOKE, Bundle.EMPTY))
            .build()

        val speedBtn = CommandButton.Builder(CommandButton.ICON_UNDEFINED)
            .setDisplayName("Speed $speedLabel")
            .setIconResId(R.drawable.ic_notif_speed)
            .setSessionCommand(SessionCommand(CMD_CYCLE_SPEED, Bundle.EMPTY))
            .build()'''

if old_block in src:
    src = src.replace(old_block, new_block, 1)
    with open(path, "w", encoding="utf-8") as f:
        f.write(src)
    print("Updated OrngPlaybackService.kt successfully.")
else:
    print("Note: Could not auto-match old_block in OrngPlaybackService.kt; check iconResId lines manually.")
PYEOF

echo "4. Committing and pushing..."
git add "$DRAW_DIR" "$LAY_DIR" "$SVC_FILE"
git commit -m "fix(notif,widgets): real karaoke/speed notification icons & RemoteViews-safe widget previews"
git push origin main

echo "Done! Rebuild the APK."
