#!/data/data/com.termux/files/usr/bin/bash
set -e

RES_DIR="app/src/main/res"
DRAW_DIR="$RES_DIR/drawable"
LAY_DIR="$RES_DIR/layout"
XML_DIR="$RES_DIR/xml"

if [ ! -d ".git" ]; then
  echo "Error: Run this script inside the root of your Bounze git repository."
  exit 1
fi

mkdir -p "$DRAW_DIR" "$LAY_DIR" "$XML_DIR"

echo "Pulling latest main..."
git pull --rebase origin main || true

echo "Writing drawables..."

cat > "$DRAW_DIR/bg_widget_preview_lyrics_outer.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="rectangle">
    <solid android:color="#14151C" />
    <stroke
        android:width="2.4dp"
        android:color="#111111" />
    <corners android:radius="20dp" />
</shape>
EOF

cat > "$DRAW_DIR/bg_widget_preview_lyrics_card.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="rectangle">
    <solid android:color="#FFFBF0" />
    <stroke
        android:width="2dp"
        android:color="#141218" />
    <corners android:radius="11dp" />
</shape>
EOF

cat > "$DRAW_DIR/bg_wp_card_lilac.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#CBB6FF" />
    <stroke android:width="2.4dp" android:color="#141218" />
    <corners android:radius="20dp" />
</shape>
EOF

cat > "$DRAW_DIR/bg_wp_card_cream.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#F8F4E3" />
    <stroke android:width="2.4dp" android:color="#141218" />
    <corners android:radius="16dp" />
</shape>
EOF

cat > "$DRAW_DIR/bg_wp_card_obsidian_lime.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#14151C" />
    <stroke android:width="2.4dp" android:color="#CCFF00" />
    <corners android:radius="20dp" />
</shape>
EOF

cat > "$DRAW_DIR/bg_wp_card_obsidian_cyan.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#11131A" />
    <stroke android:width="2.4dp" android:color="#7CD4FF" />
    <corners android:radius="20dp" />
</shape>
EOF

cat > "$DRAW_DIR/bg_wp_card_shell.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#F3F4F8" />
    <stroke android:width="2.4dp" android:color="#181A24" />
    <corners android:radius="20dp" />
</shape>
EOF

cat > "$DRAW_DIR/bg_wp_lcd_blue.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#DCEBF7" />
    <stroke android:width="2dp" android:color="#181A24" />
    <corners android:radius="10dp" />
</shape>
EOF

cat > "$DRAW_DIR/bg_wp_card_pink.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#FF9DE2" />
    <stroke android:width="2.4dp" android:color="#141218" />
    <corners android:radius="20dp" />
</shape>
EOF

cat > "$DRAW_DIR/bg_wp_card_peach.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#FFB58A" />
    <stroke android:width="2.4dp" android:color="#141218" />
    <corners android:radius="20dp" />
</shape>
EOF

cat > "$DRAW_DIR/bg_wp_card_y2k.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#FAF9EC" />
    <stroke android:width="2.4dp" android:color="#422258" />
    <corners android:radius="20dp" />
</shape>
EOF

cat > "$DRAW_DIR/bg_wp_pill_lime.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#CCFF00" />
    <stroke android:width="1.8dp" android:color="#141218" />
    <corners android:radius="99dp" />
</shape>
EOF

cat > "$DRAW_DIR/bg_wp_pill_dark.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#141218" />
    <corners android:radius="99dp" />
</shape>
EOF

cat > "$DRAW_DIR/bg_wp_circle_vinyl.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="oval">
    <solid android:color="#19181C" />
    <stroke android:width="2dp" android:color="#FF6B57" />
</shape>
EOF

cat > "$DRAW_DIR/bg_wp_circle_wheel.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="oval">
    <solid android:color="#FFFFFF" />
    <stroke android:width="2.2dp" android:color="#181A24" />
</shape>
EOF

echo "Writing preview layouts..."

cat > "$LAY_DIR/widget_preview_lyrics.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_widget_preview_lyrics_outer"
    android:orientation="vertical"
    android:padding="13dp">

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:ellipsize="end"
        android:fontFamily="monospace"
        android:maxLines="1"
        android:text="LYRICS · MIDNIGHT VELVET"
        android:textColor="#CCFF00"
        android:textSize="10sp"
        android:textStyle="bold" />

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_marginTop="8dp"
        android:layout_weight="1"
        android:background="@drawable/bg_widget_preview_lyrics_card"
        android:gravity="center_vertical"
        android:orientation="vertical"
        android:padding="10dp">

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:ellipsize="end"
            android:maxLines="2"
            android:text="Synced lyric lines highlight live right on your home screen."
            android:textColor="#141218"
            android:textSize="13sp"
            android:textStyle="bold" />

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="4dp"
            android:ellipsize="end"
            android:maxLines="1"
            android:text="Next lyric line queues up in real time…"
            android:textColor="#A6141218"
            android:textSize="10sp" />
    </LinearLayout>
</LinearLayout>
EOF

cat > "$LAY_DIR/widget_preview_now_playing.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_card_lilac"
    android:orientation="vertical"
    android:padding="9dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:background="@drawable/bg_wp_card_cream"
        android:orientation="vertical"
        android:padding="12dp">

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="0dp"
            android:layout_weight="1"
            android:gravity="center_vertical"
            android:orientation="horizontal">

            <TextView
                android:layout_width="46dp"
                android:layout_height="46dp"
                android:background="@drawable/bg_wp_pill_lime"
                android:gravity="center"
                android:text="♪"
                android:textColor="#141218"
                android:textSize="20sp"
                android:textStyle="bold" />

            <LinearLayout
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_marginStart="10dp"
                android:layout_weight="1"
                android:orientation="vertical">

                <TextView
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:ellipsize="end"
                    android:maxLines="1"
                    android:text="Midnight Velvet"
                    android:textColor="#141218"
                    android:textSize="14sp"
                    android:textStyle="bold" />

                <TextView
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:ellipsize="end"
                    android:maxLines="1"
                    android:text="BOUNZE Studio"
                    android:textColor="#423D4E"
                    android:textSize="11sp" />

                <TextView
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:fontFamily="monospace"
                    android:maxLines="1"
                    android:text="FLAC · 24-bit · 48 kHz"
                    android:textColor="#6B4FE0"
                    android:textSize="9sp"
                    android:textStyle="bold" />
            </LinearLayout>
        </LinearLayout>

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:gravity="center"
            android:orientation="horizontal">

            <TextView
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:paddingHorizontal="16dp"
                android:text="⏮"
                android:textColor="#141218"
                android:textSize="15sp" />

            <TextView
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:background="@drawable/bg_wp_pill_lime"
                android:fontFamily="monospace"
                android:paddingHorizontal="18dp"
                android:paddingVertical="5dp"
                android:text="PLAY"
                android:textColor="#141218"
                android:textSize="10sp"
                android:textStyle="bold" />

            <TextView
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:paddingHorizontal="16dp"
                android:text="⏭"
                android:textColor="#141218"
                android:textSize="15sp" />
        </LinearLayout>
    </LinearLayout>
</LinearLayout>
EOF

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

    <View
        android:layout_width="match_parent"
        android:layout_height="6dp"
        android:layout_marginTop="10dp"
        android:background="@drawable/bg_wp_pill_lime" />
</LinearLayout>
EOF

cat > "$LAY_DIR/widget_preview_ipod_classic.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_card_shell"
    android:gravity="center_horizontal"
    android:orientation="vertical"
    android:padding="12dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:background="@drawable/bg_wp_lcd_blue"
        android:orientation="vertical"
        android:padding="8dp">

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:fontFamily="monospace"
            android:text="▶ NOW PLAYING"
            android:textColor="#3300FF"
            android:textSize="9sp"
            android:textStyle="bold" />

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="6dp"
            android:ellipsize="end"
            android:maxLines="1"
            android:text="Midnight Velvet"
            android:textColor="#181A24"
            android:textSize="13sp"
            android:textStyle="bold" />

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:ellipsize="end"
            android:maxLines="1"
            android:text="BOUNZE Studio"
            android:textColor="#475166"
            android:textSize="10sp" />
    </LinearLayout>

    <LinearLayout
        android:layout_width="116dp"
        android:layout_height="116dp"
        android:layout_marginTop="14dp"
        android:background="@drawable/bg_wp_circle_wheel"
        android:gravity="center"
        android:orientation="vertical">

        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:fontFamily="monospace"
            android:text="MENU"
            android:textColor="#181A24"
            android:textSize="8sp"
            android:textStyle="bold" />

        <TextView
            android:layout_width="38dp"
            android:layout_height="38dp"
            android:layout_marginVertical="10dp"
            android:background="@drawable/bg_wp_lcd_blue"
            android:fontFamily="monospace"
            android:gravity="center"
            android:text="OK"
            android:textColor="#181A24"
            android:textSize="10sp"
            android:textStyle="bold" />

        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="▶❚❚"
            android:textColor="#181A24"
            android:textSize="9sp" />
    </LinearLayout>
</LinearLayout>
EOF

cat > "$LAY_DIR/widget_preview_ipod_medium.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_card_lilac"
    android:gravity="center_vertical"
    android:orientation="horizontal"
    android:padding="12dp">

    <LinearLayout
        android:layout_width="0dp"
        android:layout_height="match_parent"
        android:layout_weight="1"
        android:background="@drawable/bg_wp_card_cream"
        android:gravity="center_vertical"
        android:orientation="vertical"
        android:padding="10dp">

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:fontFamily="monospace"
            android:text="CLICK DECK"
            android:textColor="#6B4FE0"
            android:textSize="9sp"
            android:textStyle="bold" />

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="3dp"
            android:ellipsize="end"
            android:maxLines="1"
            android:text="Midnight Velvet"
            android:textColor="#181526"
            android:textSize="14sp"
            android:textStyle="bold" />

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:ellipsize="end"
            android:maxLines="1"
            android:text="BOUNZE Studio"
            android:textColor="#474259"
            android:textSize="10sp" />
    </LinearLayout>

    <TextView
        android:layout_width="68dp"
        android:layout_height="68dp"
        android:layout_marginStart="10dp"
        android:background="@drawable/bg_wp_circle_wheel"
        android:gravity="center"
        android:text="▶"
        android:textColor="#181526"
        android:textSize="18sp"
        android:textStyle="bold" />
</LinearLayout>
EOF

cat > "$LAY_DIR/widget_preview_vinyl_record.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_card_cream"
    android:gravity="center_vertical"
    android:orientation="horizontal"
    android:padding="14dp">

    <TextView
        android:layout_width="76dp"
        android:layout_height="76dp"
        android:background="@drawable/bg_wp_circle_vinyl"
        android:gravity="center"
        android:text="●"
        android:textColor="#FF6B57"
        android:textSize="22sp" />

    <LinearLayout
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:layout_marginHorizontal="12dp"
        android:layout_weight="1"
        android:orientation="vertical">

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:fontFamily="monospace"
            android:text="33 RPM · VINYL DECK"
            android:textColor="#FF6B57"
            android:textSize="9sp"
            android:textStyle="bold" />

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:ellipsize="end"
            android:maxLines="1"
            android:text="Midnight Velvet"
            android:textColor="#1A1614"
            android:textSize="15sp"
            android:textStyle="bold" />

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:ellipsize="end"
            android:maxLines="1"
            android:text="BOUNZE Studio"
            android:textColor="#5A524C"
            android:textSize="11sp" />
    </LinearLayout>

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:background="@drawable/bg_wp_pill_dark"
        android:fontFamily="monospace"
        android:paddingHorizontal="12dp"
        android:paddingVertical="6dp"
        android:text="SPIN"
        android:textColor="#FFFFFF"
        android:textSize="10sp"
        android:textStyle="bold" />
</LinearLayout>
EOF

cat > "$LAY_DIR/widget_preview_compact_vinyl.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_card_pink"
    android:gravity="center"
    android:orientation="vertical"
    android:padding="12dp">

    <TextView
        android:layout_width="76dp"
        android:layout_height="76dp"
        android:background="@drawable/bg_wp_circle_vinyl"
        android:gravity="center"
        android:text="●"
        android:textColor="#C9B5FF"
        android:textSize="22sp" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="8dp"
        android:ellipsize="end"
        android:gravity="center"
        android:maxLines="1"
        android:text="Midnight Velvet"
        android:textColor="#1A1424"
        android:textSize="12sp"
        android:textStyle="bold" />
</LinearLayout>
EOF

cat > "$LAY_DIR/widget_preview_cassette_tape.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_card_peach"
    android:orientation="vertical"
    android:padding="12dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:background="@drawable/bg_wp_card_cream"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:paddingHorizontal="10dp">

        <TextView
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:ellipsize="end"
            android:maxLines="1"
            android:text="Midnight Velvet"
            android:textColor="#141218"
            android:textSize="14sp"
            android:textStyle="bold" />

        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:background="@drawable/bg_wp_pill_lime"
            android:fontFamily="monospace"
            android:paddingHorizontal="8dp"
            android:paddingVertical="3dp"
            android:text="SIDE A"
            android:textColor="#141218"
            android:textSize="9sp"
            android:textStyle="bold" />
    </LinearLayout>

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="10dp"
        android:background="@drawable/bg_wp_pill_dark"
        android:fontFamily="monospace"
        android:gravity="center"
        android:paddingVertical="6dp"
        android:text="◉   PLAYING ▸   ◉"
        android:textColor="#CCFF00"
        android:textSize="10sp"
        android:textStyle="bold" />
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

        <View android:layout_width="0dp" android:layout_height="28dp" android:layout_marginEnd="4dp" android:layout_weight="1" android:background="#CCFF00" />
        <View android:layout_width="0dp" android:layout_height="48dp" android:layout_marginEnd="4dp" android:layout_weight="1" android:background="#FF9DE2" />
        <View android:layout_width="0dp" android:layout_height="56dp" android:layout_marginEnd="4dp" android:layout_weight="1" android:background="#CCFF00" />
        <View android:layout_width="0dp" android:layout_height="38dp" android:layout_marginEnd="4dp" android:layout_weight="1" android:background="#FF9DE2" />
        <View android:layout_width="0dp" android:layout_height="50dp" android:layout_marginEnd="4dp" android:layout_weight="1" android:background="#CCFF00" />
        <View android:layout_width="0dp" android:layout_height="32dp" android:layout_weight="1" android:background="#FF9DE2" />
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

    <View
        android:layout_width="match_parent"
        android:layout_height="10dp"
        android:background="@drawable/bg_wp_card_pink" />
</LinearLayout>
EOF

cat > "$LAY_DIR/widget_preview_tech_telemetry.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_card_obsidian_lime"
    android:orientation="vertical"
    android:padding="13dp">

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:background="@drawable/bg_wp_pill_lime"
        android:fontFamily="monospace"
        android:paddingHorizontal="8dp"
        android:paddingVertical="3dp"
        android:text="SECTOR // 01"
        android:textColor="#0E0F12"
        android:textSize="9sp"
        android:textStyle="bold" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:ellipsize="end"
        android:gravity="center_vertical"
        android:maxLines="1"
        android:text="MIDNIGHT VELVET"
        android:textColor="#F3F4F6"
        android:textSize="15sp"
        android:textStyle="bold" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:background="@drawable/bg_wp_pill_lime"
        android:fontFamily="monospace"
        android:gravity="center"
        android:paddingVertical="5dp"
        android:text="ENGAGE // PLAY"
        android:textColor="#0E0F12"
        android:textSize="10sp"
        android:textStyle="bold" />
</LinearLayout>
EOF

cat > "$LAY_DIR/widget_preview_candy_bento.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_card_cream"
    android:orientation="horizontal"
    android:padding="10dp">

    <LinearLayout
        android:layout_width="0dp"
        android:layout_height="match_parent"
        android:layout_weight="2.5"
        android:background="@drawable/bg_wp_card_lilac"
        android:gravity="center_vertical"
        android:orientation="vertical"
        android:padding="10dp">

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:fontFamily="monospace"
            android:text="BENTO AUDIO"
            android:textColor="#141218"
            android:textSize="9sp"
            android:textStyle="bold" />

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:ellipsize="end"
            android:maxLines="1"
            android:text="Midnight Velvet"
            android:textColor="#141218"
            android:textSize="15sp"
            android:textStyle="bold" />

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:ellipsize="end"
            android:maxLines="1"
            android:text="BOUNZE Studio"
            android:textColor="#342E42"
            android:textSize="10sp" />
    </LinearLayout>

    <TextView
        android:layout_width="0dp"
        android:layout_height="match_parent"
        android:layout_marginStart="8dp"
        android:layout_weight="1"
        android:background="@drawable/bg_wp_pill_lime"
        android:fontFamily="monospace"
        android:gravity="center"
        android:text="PLAY"
        android:textColor="#141218"
        android:textSize="11sp"
        android:textStyle="bold" />
</LinearLayout>
EOF

cat > "$LAY_DIR/widget_preview_lyric_poster.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_card_pink"
    android:orientation="vertical"
    android:padding="13dp">

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:background="@drawable/bg_wp_pill_lime"
        android:fontFamily="monospace"
        android:paddingHorizontal="8dp"
        android:paddingVertical="3dp"
        android:text="LYRIC ZINE"
        android:textColor="#141218"
        android:textSize="9sp"
        android:textStyle="bold" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_marginTop="8dp"
        android:layout_weight="1"
        android:ellipsize="end"
        android:maxLines="2"
        android:text="“Synced lyric lines highlight live right on your home screen.”"
        android:textColor="#141218"
        android:textSize="14sp"
        android:textStyle="bold" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:fontFamily="monospace"
        android:maxLines="1"
        android:text="— BOUNZE Studio · Midnight Velvet"
        android:textColor="#282433"
        android:textSize="9sp"
        android:textStyle="bold" />
</LinearLayout>
EOF

cat > "$LAY_DIR/widget_preview_companion_timer.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_card_cream"
    android:gravity="center_vertical"
    android:orientation="horizontal"
    android:padding="14dp">

    <LinearLayout
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:layout_weight="1"
        android:orientation="vertical">

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:fontFamily="monospace"
            android:text="STUDY FOCUS TIMER"
            android:textColor="#555162"
            android:textSize="9sp"
            android:textStyle="bold" />

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="25:00"
            android:textColor="#141218"
            android:textSize="30sp"
            android:textStyle="bold" />
    </LinearLayout>

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:background="@drawable/bg_wp_pill_lime"
        android:fontFamily="monospace"
        android:paddingHorizontal="14dp"
        android:paddingVertical="8dp"
        android:text="FOCUS"
        android:textColor="#141218"
        android:textSize="11sp"
        android:textStyle="bold" />
</LinearLayout>
EOF

cat > "$LAY_DIR/widget_preview_bookshelf.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_card_cream"
    android:orientation="vertical"
    android:padding="12dp">

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:fontFamily="monospace"
        android:text="ALBUM SHELF · QUICK PLAY"
        android:textColor="#555162"
        android:textSize="9sp"
        android:textStyle="bold" />

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_marginTop="8dp"
        android:layout_weight="1"
        android:orientation="horizontal">

        <TextView android:layout_width="0dp" android:layout_height="match_parent" android:layout_marginEnd="6dp" android:layout_weight="1" android:background="@drawable/bg_wp_card_lilac" android:gravity="center" android:text="Vinyl" android:textColor="#141218" android:textSize="11sp" android:textStyle="bold" />
        <TextView android:layout_width="0dp" android:layout_height="match_parent" android:layout_marginEnd="6dp" android:layout_weight="1" android:background="@drawable/bg_wp_pill_lime" android:gravity="center" android:text="Lo-Fi" android:textColor="#141218" android:textSize="11sp" android:textStyle="bold" />
        <TextView android:layout_width="0dp" android:layout_height="match_parent" android:layout_marginEnd="6dp" android:layout_weight="1" android:background="@drawable/bg_wp_card_pink" android:gravity="center" android:text="Synth" android:textColor="#141218" android:textSize="11sp" android:textStyle="bold" />
        <TextView android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:background="@drawable/bg_wp_card_peach" android:gravity="center" android:text="Tape" android:textColor="#141218" android:textSize="11sp" android:textStyle="bold" />
    </LinearLayout>
</LinearLayout>
EOF

echo "Updating all 15 widget_*_info.xml files..."

write_widget_info() {
  local filename="$1"
  local layout="$2"
  local minW="$3"
  local minH="$4"
  local cellW="$5"
  local cellH="$6"
  cat > "$XML_DIR/$filename" <<EOF
<?xml version="1.0" encoding="utf-8"?>
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools"
    android:initialLayout="@layout/$layout"
    android:previewLayout="@layout/$layout"
    android:minWidth="$minW"
    android:minHeight="$minH"
    android:targetCellWidth="$cellW"
    android:targetCellHeight="$cellH"
    android:resizeMode="horizontal|vertical"
    android:updatePeriodMillis="1800000"
    android:widgetCategory="home_screen"
    tools:targetApi="s" />
EOF
}

write_widget_info "widget_lyrics_info.xml"           "widget_preview_lyrics"          "250dp" "110dp" "4" "2"
write_widget_info "widget_now_playing_info.xml"      "widget_preview_now_playing"     "250dp" "110dp" "4" "2"
write_widget_info "widget_studio_deck_pro_info.xml"  "widget_preview_studio_deck_pro" "250dp" "110dp" "4" "2"
write_widget_info "widget_ipod_classic_info.xml"     "widget_preview_ipod_classic"    "140dp" "250dp" "2" "4"
write_widget_info "widget_ipod_medium_info.xml"      "widget_preview_ipod_medium"     "250dp" "110dp" "4" "2"
write_widget_info "widget_vinyl_record_info.xml"     "widget_preview_vinyl_record"    "250dp" "110dp" "4" "2"
write_widget_info "widget_compact_vinyl_info.xml"    "widget_preview_compact_vinyl"   "110dp" "110dp" "2" "2"
write_widget_info "widget_cassette_tape_info.xml"    "widget_preview_cassette_tape"   "250dp" "110dp" "4" "2"
write_widget_info "widget_spectrum_bars_info.xml"    "widget_preview_spectrum_bars"   "250dp" "110dp" "4" "2"
write_widget_info "widget_y2k_window_info.xml"       "widget_preview_y2k_window"      "250dp" "110dp" "4" "2"
write_widget_info "widget_tech_telemetry_info.xml"   "widget_preview_tech_telemetry"  "250dp" "110dp" "4" "2"
write_widget_info "widget_candy_bento_info.xml"      "widget_preview_candy_bento"     "250dp" "110dp" "4" "2"
write_widget_info "widget_lyric_poster_info.xml"     "widget_preview_lyric_poster"    "250dp" "110dp" "4" "2"
write_widget_info "widget_companion_timer_info.xml"  "widget_preview_companion_timer" "250dp" "110dp" "4" "2"
write_widget_info "widget_bookshelf_info.xml"        "widget_preview_bookshelf"       "250dp" "110dp" "4" "2"

echo "Staging, committing, and pushing..."
git add "$DRAW_DIR" "$LAY_DIR" "$XML_DIR"
git commit -m "feat(widgets): add Neo-Brutalist preview layouts & drawables for all 15 widgets"
git push origin main

echo "Done! All 45 files committed and pushed to main."
