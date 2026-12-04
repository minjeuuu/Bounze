#!/data/data/com.termux/files/usr/bin/bash
set -e

if [ ! -d ".git" ]; then
  echo "Error: Run this script inside your ~/Bounze repository folder."
  exit 1
fi

DRAW_DIR="app/src/main/res/drawable"
LAY_DIR="app/src/main/res/layout"
XML_DIR="app/src/main/res/xml"
WIDGET_KT="app/src/main/java/com/example/orng/widgets/OrngGlanceWidgets.kt"
MANIFEST="app/src/main/AndroidManifest.xml"

mkdir -p "$DRAW_DIR" "$LAY_DIR" "$XML_DIR"

echo "1. Pulling latest main..."
git pull --rebase origin main || true

echo "2. Creating new drawables for the 4 new widgets + realistic iPod..."

cat > "$DRAW_DIR/bg_wp_ipod_silver.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <gradient
        android:angle="135"
        android:startColor="#F2F4F8"
        android:centerColor="#D9DDE5"
        android:endColor="#B8C0CC" />
    <stroke android:width="2dp" android:color="#6E7685" />
    <corners android:radius="22dp" />
</shape>
EOF

cat > "$DRAW_DIR/bg_wp_cd_case.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <gradient
        android:angle="135"
        android:startColor="#1E2436"
        android:endColor="#0F121D" />
    <stroke android:width="2.2dp" android:color="#7CD4FF" />
    <corners android:radius="18dp" />
</shape>
EOF

cat > "$DRAW_DIR/bg_wp_cd_disc.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="oval">
    <gradient
        android:angle="45"
        android:startColor="#E0F7FF"
        android:centerColor="#FFB3E6"
        android:endColor="#CCFF00" />
    <stroke android:width="2dp" android:color="#FFFFFF" />
</shape>
EOF

cat > "$DRAW_DIR/bg_wp_walkman_blue.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <gradient
        android:angle="90"
        android:startColor="#1E3A8A"
        android:endColor="#0F172A" />
    <stroke android:width="2.4dp" android:color="#94A3B8" />
    <corners android:radius="18dp" />
</shape>
EOF

cat > "$DRAW_DIR/bg_wp_frosted_glass.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#E6161822" />
    <stroke android:width="1.8dp" android:color="#4DFFFFFF" />
    <corners android:radius="24dp" />
</shape>
EOF

cat > "$DRAW_DIR/bg_wp_karaoke_stage.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <gradient
        android:angle="135"
        android:startColor="#241438"
        android:endColor="#0E0F18" />
    <stroke android:width="2.4dp" android:color="#FF9DE2" />
    <corners android:radius="20dp" />
</shape>
EOF

echo "3. Creating RemoteViews-safe preview layouts (zero <View> tags)..."

cat > "$LAY_DIR/widget_preview_ipod_classic.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_ipod_silver"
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

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="horizontal">
            <TextView
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:fontFamily="monospace"
                android:text="▶ Now Playing"
                android:textColor="#1E3A8A"
                android:textSize="8sp"
                android:textStyle="bold" />
            <TextView
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:fontFamily="monospace"
                android:text="100%"
                android:textColor="#15803D"
                android:textSize="8sp"
                android:textStyle="bold" />
        </LinearLayout>

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="8dp"
            android:ellipsize="end"
            android:maxLines="1"
            android:text="Midnight Velvet"
            android:textColor="#0F172A"
            android:textSize="13sp"
            android:textStyle="bold" />

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:ellipsize="end"
            android:maxLines="1"
            android:text="BOUNZE Studio"
            android:textColor="#475569"
            android:textSize="10sp" />

        <TextView
            android:layout_width="match_parent"
            android:layout_height="5dp"
            android:layout_marginTop="10dp"
            android:background="#2563EB"
            android:text="" />
    </LinearLayout>

    <LinearLayout
        android:layout_width="114dp"
        android:layout_height="114dp"
        android:layout_marginTop="12dp"
        android:background="@drawable/bg_wp_circle_wheel"
        android:gravity="center"
        android:orientation="vertical">

        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:fontFamily="monospace"
            android:text="MENU"
            android:textColor="#64748B"
            android:textSize="8sp"
            android:textStyle="bold" />

        <TextView
            android:layout_width="40dp"
            android:layout_height="40dp"
            android:layout_marginVertical="8dp"
            android:background="@drawable/bg_wp_ipod_silver"
            android:gravity="center"
            android:text="" />

        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="▶❚❚"
            android:textColor="#64748B"
            android:textSize="9sp" />
    </LinearLayout>
</LinearLayout>
EOF

cat > "$LAY_DIR/widget_preview_cd_jewel.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_cd_case"
    android:gravity="center_vertical"
    android:orientation="horizontal"
    android:padding="13dp">

    <TextView
        android:layout_width="74dp"
        android:layout_height="74dp"
        android:background="@drawable/bg_wp_cd_disc"
        android:gravity="center"
        android:text="◎"
        android:textColor="#111111"
        android:textSize="26sp"
        android:textStyle="bold" />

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
            android:text="COMPACT DISC · 24-BIT"
            android:textColor="#7CD4FF"
            android:textSize="9sp"
            android:textStyle="bold" />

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
            android:textColor="#CBD5E1"
            android:textSize="11sp" />
    </LinearLayout>

    <TextView
        android:layout_width="38dp"
        android:layout_height="38dp"
        android:background="@drawable/bg_wp_pill_lime"
        android:gravity="center"
        android:text="▶"
        android:textColor="#111111"
        android:textSize="15sp"
        android:textStyle="bold" />
</LinearLayout>
EOF

cat > "$LAY_DIR/widget_preview_walkman.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_walkman_blue"
    android:orientation="vertical"
    android:padding="13dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:gravity="center_vertical"
        android:orientation="horizontal">

        <TextView
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:fontFamily="monospace"
            android:text="STEREO WALKMAN · TPS"
            android:textColor="#CBD5E1"
            android:textSize="9sp"
            android:textStyle="bold" />

        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:fontFamily="monospace"
            android:text="● BATT"
            android:textColor="#EF4444"
            android:textSize="9sp"
            android:textStyle="bold" />
    </LinearLayout>

    <TextView
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:ellipsize="end"
        android:gravity="center_vertical"
        android:maxLines="1"
        android:text="Midnight Velvet — BOUNZE"
        android:textColor="#FFFFFF"
        android:textSize="14sp"
        android:textStyle="bold" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:background="@drawable/bg_wp_pill_dark"
        android:fontFamily="monospace"
        android:gravity="center"
        android:paddingVertical="5dp"
        android:text="⏮   ◎ TAPE PLAYING ◎   ⏭"
        android:textColor="#38BDF8"
        android:textSize="10sp"
        android:textStyle="bold" />
</LinearLayout>
EOF

cat > "$LAY_DIR/widget_preview_frosted_pill.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_frosted_glass"
    android:orientation="vertical"
    android:padding="13dp">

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
            android:textColor="#111111"
            android:textSize="20sp"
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
                android:textSize="14sp"
                android:textStyle="bold" />

            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:ellipsize="end"
                android:maxLines="1"
                android:text="BOUNZE Studio"
                android:textColor="#94A3B8"
                android:textSize="11sp" />
        </LinearLayout>

        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="⏮  ▶  ⏭"
            android:textColor="#FFFFFF"
            android:textSize="14sp"
            android:textStyle="bold" />
    </LinearLayout>

    <TextView
        android:layout_width="match_parent"
        android:layout_height="5dp"
        android:layout_marginTop="8dp"
        android:background="@drawable/bg_wp_pill_lime"
        android:text="" />
</LinearLayout>
EOF

cat > "$LAY_DIR/widget_preview_karaoke_stage.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_wp_karaoke_stage"
    android:orientation="vertical"
    android:padding="13dp">

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:fontFamily="monospace"
        android:text="KARAOKE STAGE · LIVE SYNC"
        android:textColor="#FF9DE2"
        android:textSize="9sp"
        android:textStyle="bold" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_marginTop="6dp"
        android:layout_weight="1"
        android:ellipsize="end"
        android:gravity="center_vertical"
        android:maxLines="2"
        android:text="Synced lyric lines highlight live right on your home screen."
        android:textColor="#FFFFFF"
        android:textSize="14sp"
        android:textStyle="bold" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:ellipsize="end"
        android:maxLines="1"
        android:text="Next line queues up automatically…"
        android:textColor="#80FFFFFF"
        android:textSize="10sp" />
</LinearLayout>
EOF

echo "4. Creating XML appwidget-provider configs for the 4 new widgets..."

write_info() {
  cat > "$XML_DIR/$1" <<EOF
<?xml version="1.0" encoding="utf-8"?>
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools"
    android:initialLayout="@layout/$2"
    android:previewLayout="@layout/$2"
    android:minWidth="250dp"
    android:minHeight="110dp"
    android:targetCellWidth="4"
    android:targetCellHeight="2"
    android:resizeMode="horizontal|vertical"
    android:updatePeriodMillis="1800000"
    android:widgetCategory="home_screen"
    tools:targetApi="s" />
EOF
}

write_info "widget_cd_jewel_info.xml"      "widget_preview_cd_jewel"
write_info "widget_walkman_info.xml"       "widget_preview_walkman"
write_info "widget_frosted_pill_info.xml"  "widget_preview_frosted_pill"
write_info "widget_karaoke_stage_info.xml" "widget_preview_karaoke_stage"

echo "5. Upgrading OrngGlanceWidgets.kt with photorealistic iPod + 4 new synced widgets..."

python3 - <<'PYEOF'
path = "app/src/main/java/com/example/orng/widgets/OrngGlanceWidgets.kt"
with open(path, "r", encoding="utf-8") as f:
    src = f.read()

# A. Add the 4 new widgets to WidgetPickerPreviewPublisher & WidgetSyncManager.allWidgets
if "CdJewelCaseWidgetReceiver" not in src:
    src = src.replace(
        'MiniBookshelfWidgetReceiver::class.java to "MINI_BOOKSHELF"',
        'MiniBookshelfWidgetReceiver::class.java to "MINI_BOOKSHELF",\n'
        '        CdJewelCaseWidgetReceiver::class.java to "CD_JEWEL_CASE",\n'
        '        WalkmanDeckWidgetReceiver::class.java to "WALKMAN_DECK",\n'
        '        FrostedPillWidgetReceiver::class.java to "FROSTED_PILL",\n'
        '        KaraokeStageWidgetReceiver::class.java to "KARAOKE_STAGE"',
        1
    )
    src = src.replace(
        'MiniBookshelfGlanceWidget::class.java to MiniBookshelfGlanceWidget()',
        'MiniBookshelfGlanceWidget::class.java to MiniBookshelfGlanceWidget(),\n'
        '            CdJewelCaseGlanceWidget::class.java to CdJewelCaseGlanceWidget(),\n'
        '            WalkmanDeckGlanceWidget::class.java to WalkmanDeckGlanceWidget(),\n'
        '            FrostedPillGlanceWidget::class.java to FrostedPillGlanceWidget(),\n'
        '            KaraokeStageGlanceWidget::class.java to KaraokeStageGlanceWidget()',
        1
    )
    src = src.replace(
        'LyricPosterGlanceWidget()',
        'LyricPosterGlanceWidget(),\n'
        '            CdJewelCaseGlanceWidget(),\n'
        '            WalkmanDeckGlanceWidget(),\n'
        '            FrostedPillGlanceWidget(),\n'
        '            KaraokeStageGlanceWidget()',
        1
    )

# B. Route the 4 new widget IDs inside renderWidgetBitmap
if '"CD_JEWEL_CASE"' not in src:
    src = src.replace(
        '"MINI_BOOKSHELF" -> drawMiniBookshelf(context, c, m, state)',
        '"MINI_BOOKSHELF" -> drawMiniBookshelf(context, c, m, state)\n'
        '            "CD_JEWEL_CASE" -> drawCdJewelCase(context, c, m, state)\n'
        '            "WALKMAN_DECK" -> drawWalkmanDeck(context, c, m, state)\n'
        '            "FROSTED_PILL" -> drawFrostedPill(context, c, m, state)\n'
        '            "KARAOKE_STAGE" -> drawKaraokeStage(context, c, m, state)',
        1
    )

# C. Upgrade drawIpodClassic to photorealistic brushed-aluminum iPod Classic (5th/6th Gen)
import re
ipod_pattern = re.compile(
    r"    // 3\. Click-Wheel Tall \(IPOD_CLASSIC\).*?    // 4\. Click-Wheel Wide \(IPOD_MEDIUM\)",
    re.DOTALL
)

realistic_ipod = '''    // 3. Photorealistic Anodized Aluminum iPod Classic (IPOD_CLASSIC)
    private fun drawIpodClassic(
        context: Context, c: AndroidCanvas, m: WidgetCanvasMetrics, st: BounzeWidgetRenderState
    ) {
        val ink = 0xFF141821.toInt()
        val bezelDark = 0xFF0E1117.toInt()
        val stroke = m.dp(2.0f)

        val outer = safeOuterRect(m, stroke)
        // Brushed Anodized Aluminum metallic gradient body
        val aluGrad = LinearGradient(
            outer.left, outer.top, outer.right, outer.bottom,
            intArrayOf(0xFFF6F7FA.toInt(), 0xFFE2E6EE.toInt(), 0xFFCDD4DF.toInt(), 0xFFB8C0CE.toInt()),
            floatArrayOf(0f, 0.35f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRoundRect(outer, m.cornerPx, m.cornerPx, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = aluGrad })
        // Specular metallic top highlight + chamfered border
        val rimRect = RectF(outer.left + m.dp(1.5f), outer.top + m.dp(1.5f), outer.right - m.dp(1.5f), outer.bottom - m.dp(1.5f))
        c.drawRoundRect(rimRect, m.cornerPx, m.cornerPx, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x88FFFFFF.toInt(); style = Paint.Style.STROKE; strokeWidth = m.dp(1.2f)
        })
        c.drawRoundRect(outer, m.cornerPx, m.cornerPx, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF6B7280.toInt(); style = Paint.Style.STROKE; strokeWidth = stroke
        })

        // Recessed Glossy Black Bezel + Classic iPod LCD Screen
        val pad = m.dp(11f)
        val lcdH = (outer.height() * 0.40f).coerceAtLeast(m.dp(78f))
        val bezelRect = RectF(outer.left + pad, outer.top + pad, outer.right - pad, outer.top + pad + lcdH)
        c.drawRoundRect(bezelRect, m.dp(9f), m.dp(9f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bezelDark })

        val inset = m.dp(3.2f)
        val lcdRect = RectF(bezelRect.left + inset, bezelRect.top + inset, bezelRect.right - inset, bezelRect.bottom - inset)
        val lcdGrad = LinearGradient(
            lcdRect.left, lcdRect.top, lcdRect.left, lcdRect.bottom,
            0xFFF8FBFF.toInt(), 0xFFE2ECF8.toInt(), Shader.TileMode.CLAMP
        )
        c.drawRoundRect(lcdRect, m.dp(6.5f), m.dp(6.5f), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = lcdGrad })

        // Classic iPod Status Bar (top gloss blue/silver strip + battery)
        val statusH = m.dp(16f)
        val statusRect = RectF(lcdRect.left, lcdRect.top, lcdRect.right, lcdRect.top + statusH)
        val statusGrad = LinearGradient(
            statusRect.left, statusRect.top, statusRect.left, statusRect.bottom,
            0xFFD8E6F7.toInt(), 0xFFB3CAE6.toInt(), Shader.TileMode.CLAMP
        )
        c.save()
        val lcdClip = Path().apply { addRoundRect(lcdRect, m.dp(6.5f), m.dp(6.5f), Path.Direction.CW) }
        c.clipPath(lcdClip)
        c.drawRect(statusRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = statusGrad })
        c.drawLine(statusRect.left, statusRect.bottom, statusRect.right, statusRect.bottom, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF8FA8C8.toInt(); strokeWidth = m.dp(0.9f)
        })
        c.restore()

        val statusTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = m.sp(7.8f); color = 0xFF0F172A.toInt() }
        c.drawText(if (st.isPlaying) "▶ Now Playing" else "❚❚ Paused", lcdRect.left + m.dp(6f), statusRect.centerY() + m.dp(2.8f), statusTp)

        // Realistic green battery glyph on top-right of LCD
        val battW = m.dp(15f); val battH = m.dp(7.5f)
        val battR = RectF(lcdRect.right - m.dp(7f) - battW, statusRect.centerY() - battH / 2f, lcdRect.right - m.dp(7f), statusRect.centerY() + battH / 2f)
        c.drawRoundRect(battR, m.dp(1.5f), m.dp(1.5f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF16A34A.toInt() })
        c.drawRoundRect(battR, m.dp(1.5f), m.dp(1.5f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1E293B.toInt(); style = Paint.Style.STROKE; strokeWidth = m.dp(0.9f) })

        // Album Art + Track Metadata inside LCD
        val lcdPad = m.dp(6.5f)
        val pBarH = m.dp(5.5f)
        val pRect = RectF(lcdRect.left + lcdPad, lcdRect.bottom - lcdPad - pBarH, lcdRect.right - lcdPad, lcdRect.bottom - lcdPad)
        val midTop = statusRect.bottom + m.dp(5f)
        val midBot = pRect.top - m.dp(6f)
        val midH = (midBot - midTop).coerceAtLeast(m.dp(28f))

        val miniArt = min(m.dp(42f), midH)
        val artRect = RectF(lcdRect.left + lcdPad, midTop + (midH - miniArt) * 0.5f, lcdRect.left + lcdPad + miniArt, midTop + (midH + miniArt) * 0.5f)
        drawRoundedArtwork(context, c, artRect, m.dp(4f), st, 0xFF334155.toInt(), m.dp(1f))

        val tx = artRect.right + m.dp(7f)
        val tw = (lcdRect.right - lcdPad - tx).coerceAtLeast(m.dp(24f))
        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = m.sp(11.5f); color = 0xFF0F172A.toInt() }
        val artistTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = bodyTf(context); textSize = m.sp(9.2f); color = 0xFF475569.toInt() }
        drawEllipsizedText(c, st.title, tx, artRect.centerY() - m.dp(3f), tw, titleTp)
        drawEllipsizedText(c, st.artist, tx, artRect.centerY() + m.dp(10f), tw, artistTp)

        // Classic glossy blue iPod scrubber bar
        c.drawRoundRect(pRect, pBarH / 2f, pBarH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFCBD5E1.toInt() })
        val fillW = (pRect.width() * st.progressFrac.coerceIn(0.08f, 1f)).coerceAtLeast(pBarH)
        val blueGrad = LinearGradient(pRect.left, pRect.top, pRect.left, pRect.bottom, 0xFF60A5FA.toInt(), 0xFF2563EB.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(pRect.left, pRect.top, pRect.left + fillW, pRect.bottom), pBarH / 2f, pBarH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = blueGrad })

        // Tactile Recessed Click Wheel
        val wheelTop = bezelRect.bottom + m.dp(10f)
        val wheelBot = outer.bottom - pad
        val wheelR = min((outer.width() - pad * 2f) * 0.44f, (wheelBot - wheelTop) * 0.47f)
        val cx = outer.centerX()
        val cy = (wheelTop + wheelBot) * 0.5f

        // Subtle recessed ring shadow
        c.drawCircle(cx, cy + m.dp(1.2f), wheelR + m.dp(1.2f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x26000000 })
        val wheelGrad = LinearGradient(cx - wheelR, cy - wheelR, cx + wheelR, cy + wheelR, 0xFFFFFFFF.toInt(), 0xFFEFF2F7.toInt(), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, wheelR, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = wheelGrad })
        c.drawCircle(cx, cy, wheelR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFCBD5E1.toInt(); style = Paint.Style.STROKE; strokeWidth = m.dp(1.4f) })

        // Metallic Center Select Button
        val centerR = wheelR * 0.35f
        val centerGrad = LinearGradient(cx - centerR, cy - centerR, cx + centerR, cy + centerR, 0xFFD2D8E2.toInt(), 0xFFF1F5F9.toInt(), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, centerR, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = centerGrad })
        c.drawCircle(cx, cy, centerR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF94A3B8.toInt(); style = Paint.Style.STROKE; strokeWidth = m.dp(1.2f) })

        val wheelIconColor = 0xFF64748B.toInt()
        val wheelTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = m.sp(8.2f); color = wheelIconColor }
        drawEllipsizedText(c, "MENU", cx, cy - wheelR * 0.64f, wheelR, wheelTp, centered = true)
        drawTransportIcon(c, "PREV", cx - wheelR * 0.68f, cy, wheelR * 0.12f, wheelIconColor)
        drawTransportIcon(c, "NEXT", cx + wheelR * 0.68f, cy, wheelR * 0.12f, wheelIconColor)
        drawTransportIcon(c, if (st.isPlaying) "PAUSE" else "PLAY", cx, cy + wheelR * 0.68f, wheelR * 0.12f, wheelIconColor)
    }

    // 4. Click-Wheel Wide (IPOD_MEDIUM)'''

assert ipod_pattern.search(src), "Could not find drawIpodClassic block"
src = ipod_pattern.sub(realistic_ipod, src, count=1)

# D. Append the 4 new custom renderers inside BounzeWidgetArtRenderer + their Glance classes & receivers
new_renderers = '''
    // 16. CD Jewel Case / Discman (CD_JEWEL_CASE)
    private fun drawCdJewelCase(
        context: Context, c: AndroidCanvas, m: WidgetCanvasMetrics, st: BounzeWidgetRenderState
    ) {
        val cyan = 0xFF7CD4FF.toInt()
        val lime = 0xFFCCFF00.toInt()
        val stroke = m.dp(2.2f)
        val outer = safeOuterRect(m, stroke)
        val bgGrad = LinearGradient(outer.left, outer.top, outer.right, outer.bottom, 0xFF1E2436.toInt(), 0xFF0E111B.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(outer, m.cornerPx, m.cornerPx, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = bgGrad })
        c.drawRoundRect(outer, m.cornerPx, m.cornerPx, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cyan; style = Paint.Style.STROKE; strokeWidth = stroke })

        val pad = m.dp(13f)
        val discR = min(m.dp(42f), (outer.height() - pad * 2f) * 0.48f)
        val cx = outer.left + pad + discR
        val cy = outer.centerY()
        val rot = if (st.isPlaying) (((st.revision * 32f) + (st.progressFrac * 900f)) % 360f) else 0f

        c.save()
        c.rotate(rot, cx, cy)
        val holo = SweepGradient(
            cx, cy,
            intArrayOf(0xFFE0F7FF.toInt(), 0xFFFFB3E6.toInt(), 0xFFCCFF00.toInt(), 0xFF7CD4FF.toInt(), 0xFFE0F7FF.toInt()),
            null
        )
        c.drawCircle(cx, cy, discR, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = holo })
        c.drawCircle(cx, cy, discR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xAAFFFFFF.toInt(); style = Paint.Style.STROKE; strokeWidth = m.dp(1.5f) })
        c.drawCircle(cx, cy, discR * 0.34f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FFFFFF })
        c.drawCircle(cx, cy, discR * 0.16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0E111B.toInt() })
        c.restore()

        val btnR = min(m.dp(20f), (outer.height() - pad * 2f) * 0.38f)
        val btnCx = outer.right - pad - btnR
        c.drawCircle(btnCx, cy, btnR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lime })
        drawTransportIcon(c, if (st.isPlaying) "PAUSE" else "PLAY", btnCx, cy, btnR * 0.45f, 0xFF111111.toInt())

        val tx = cx + discR + m.dp(12f)
        val tw = (btnCx - btnR - m.dp(10f) - tx).coerceAtLeast(m.dp(36f))
        val tagTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = m.sp(8.2f); color = cyan }
        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = m.sp(14.5f); color = android.graphics.Color.WHITE }
        val artistTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = bodyTf(context); textSize = m.sp(10.5f); color = 0xFFCBD5E1.toInt() }
        drawEllipsizedText(c, "COMPACT DISC · 24-BIT", tx, cy - m.dp(14f), tw, tagTp)
        drawEllipsizedText(c, st.title, tx, cy + m.dp(5f), tw, titleTp)
        drawEllipsizedText(c, st.artist, tx, cy + m.dp(20f), tw, artistTp)
    }

    // 17. Retro Walkman TPS Deck (WALKMAN_DECK)
    private fun drawWalkmanDeck(
        context: Context, c: AndroidCanvas, m: WidgetCanvasMetrics, st: BounzeWidgetRenderState
    ) {
        val silver = 0xFFCBD5E1.toInt()
        val cyan = 0xFF38BDF8.toInt()
        val stroke = m.dp(2.4f)
        val outer = safeOuterRect(m, stroke)
        val blueGrad = LinearGradient(outer.left, outer.top, outer.left, outer.bottom, 0xFF1E3A8A.toInt(), 0xFF0F172A.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(outer, m.cornerPx, m.cornerPx, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = blueGrad })
        c.drawRoundRect(outer, m.cornerPx, m.cornerPx, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = silver; style = Paint.Style.STROKE; strokeWidth = stroke })

        val pad = m.dp(13f)
        val tagTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = m.sp(8.5f); color = silver }
        c.drawText("STEREO WALKMAN · TPS", outer.left + pad, outer.top + pad + m.dp(9f), tagTp)
        // Red BATT LED
        c.drawCircle(outer.right - pad - m.dp(4f), outer.top + pad + m.dp(6f), m.dp(3.5f), Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (st.isPlaying) 0xFF22C55E.toInt() else 0xFFEF4444.toInt()
        })

        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = m.sp(14.5f); color = android.graphics.Color.WHITE }
        drawEllipsizedText(c, "${st.title} — ${st.artist}", outer.left + pad, outer.centerY() + m.dp(4f), outer.width() - pad * 2f, titleTp)

        val deckH = m.dp(26f)
        val deckRect = RectF(outer.left + pad, outer.bottom - pad - deckH, outer.right - pad, outer.bottom - pad)
        drawBrutalCard(c, deckRect, m.dp(7f), 0xFF090D16.toInt(), silver, m.dp(1.4f))
        val stTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = m.sp(9.5f); color = cyan }
        drawEllipsizedText(c, if (st.isPlaying) "◎  TAPE PLAYING ▸  ◎" else "◎  TAPE PAUSED ❚❚  ◎", deckRect.centerX(), deckRect.centerY() + m.dp(3.5f), deckRect.width() - m.dp(10f), stTp, centered = true)
    }

    // 18. Frosted Glass Studio Pill (FROSTED_PILL)
    private fun drawFrostedPill(
        context: Context, c: AndroidCanvas, m: WidgetCanvasMetrics, st: BounzeWidgetRenderState
    ) {
        val lime = st.themeAccent.toArgb()
        val stroke = m.dp(1.8f)
        val outer = safeOuterRect(m, stroke)
        drawBrutalCard(c, outer, m.cornerPx, 0xE6141622.toInt(), 0x55FFFFFF, stroke)

        val pad = m.dp(13f)
        val railH = m.dp(5f)
        val railRect = RectF(outer.left + pad, outer.bottom - pad - railH, outer.right - pad, outer.bottom - pad)
        val topH = (railRect.top - outer.top - pad - m.dp(8f)).coerceAtLeast(m.dp(34f))
        val artSize = min(m.dp(50f), topH)
        val artRect = RectF(outer.left + pad, outer.top + pad + (topH - artSize) * 0.5f, outer.left + pad + artSize, outer.top + pad + (topH + artSize) * 0.5f)
        drawRoundedArtwork(context, c, artRect, m.dp(12f), st, 0x66FFFFFF, m.dp(1.2f))

        val cy = artRect.centerY()
        val playX = outer.right - pad - m.dp(34f)
        drawTransportIcon(c, "PREV", playX - m.dp(26f), cy, m.dp(8.5f), 0xCCFFFFFF.toInt())
        c.drawCircle(playX, cy, m.dp(15f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lime })
        drawTransportIcon(c, if (st.isPlaying) "PAUSE" else "PLAY", playX, cy, m.dp(7.5f), 0xFF111111.toInt())
        drawTransportIcon(c, "NEXT", playX + m.dp(26f), cy, m.dp(8.5f), 0xCCFFFFFF.toInt())

        val tx = artRect.right + m.dp(10f)
        val tw = (playX - m.dp(38f) - tx).coerceAtLeast(m.dp(36f))
        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = m.sp(14f); color = android.graphics.Color.WHITE }
        val artistTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = bodyTf(context); textSize = m.sp(10.5f); color = 0xFF94A3B8.toInt() }
        drawEllipsizedText(c, st.title, tx, cy - m.dp(3f), tw, titleTp)
        drawEllipsizedText(c, st.artist, tx, cy + m.dp(12f), tw, artistTp)

        c.drawRoundRect(railRect, railH / 2f, railH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33FFFFFF })
        c.drawRoundRect(RectF(railRect.left, railRect.top, railRect.left + railRect.width() * st.progressFrac.coerceIn(0.08f, 1f), railRect.bottom), railH / 2f, railH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lime })
    }

    // 19. Karaoke Lyric Stage (KARAOKE_STAGE)
    private fun drawKaraokeStage(
        context: Context, c: AndroidCanvas, m: WidgetCanvasMetrics, st: BounzeWidgetRenderState
    ) {
        val pink = 0xFFFF9DE2.toInt()
        val stroke = m.dp(2.4f)
        val outer = safeOuterRect(m, stroke)
        val grad = LinearGradient(outer.left, outer.top, outer.right, outer.bottom, 0xFF241438.toInt(), 0xFF0E0F18.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(outer, m.cornerPx, m.cornerPx, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = grad })
        c.drawRoundRect(outer, m.cornerPx, m.cornerPx, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pink; style = Paint.Style.STROKE; strokeWidth = stroke })

        val pad = m.dp(13f)
        val hdrTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = m.sp(8.8f); color = pink }
        val hdrY = outer.top + pad + m.dp(9f)
        drawEllipsizedText(c, "KARAOKE STAGE · ${st.title.uppercase(Locale.US)}", outer.left + pad, hdrY, outer.width() - pad * 2f, hdrTp)

        val lrcTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = m.sp(14.5f); color = android.graphics.Color.WHITE }
        drawWrappedLines(c, st.lyricCurrent, outer.left + pad, hdrY + m.dp(10f), outer.width() - pad * 2f, if (m.isCompactHeight) 1 else 2, lrcTp, m.dp(4f))

        if (st.lyricNext.isNotBlank() && !m.isCompactHeight) {
            val nextTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = bodyTf(context); textSize = m.sp(10f); color = 0x99FFFFFF.toInt() }
            drawEllipsizedText(c, st.lyricNext, outer.left + pad, outer.bottom - pad - m.dp(2f), outer.width() - pad * 2f, nextTp)
        }
    }
'''

if "drawCdJewelCase" not in src:
    anchor = "            drawEllipsizedText(c, label, rect.centerX(), rect.centerY() + m.dp(7f), rect.width() - m.dp(8f), spineTp, centered = true)\n        }\n    }\n}"
    assert anchor in src, "Could not find end of BounzeWidgetArtRenderer"
    src = src.replace(anchor, anchor[:-1] + new_renderers + "\n}", 1)

new_classes = '''

class CdJewelCaseGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("CD_JEWEL_CASE", WidgetHitLayout.RIGHT_PLAY_BUTTON)
    }
}

class WalkmanDeckGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("WALKMAN_DECK", WidgetHitLayout.FULL_TOGGLE_PLAY)
    }
}

class FrostedPillGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("FROSTED_PILL", WidgetHitLayout.BOTTOM_THREE_TRANSPORT)
    }
}

class KaraokeStageGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("KARAOKE_STAGE", WidgetHitLayout.OPEN_APP_ONLY)
    }
}

class CdJewelCaseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CdJewelCaseGlanceWidget()
}

class WalkmanDeckWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WalkmanDeckGlanceWidget()
}

class FrostedPillWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FrostedPillGlanceWidget()
}

class KaraokeStageWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = KaraokeStageGlanceWidget()
}
'''

if "class CdJewelCaseGlanceWidget" not in src:
    src = src + new_classes

with open(path, "w", encoding="utf-8") as f:
    f.write(src)
print("Upgraded OrngGlanceWidgets.kt successfully.")
PYEOF

echo "6. Registering the 4 new widget receivers in AndroidManifest.xml..."

python3 - <<'PYEOF'
path = "app/src/main/AndroidManifest.xml"
with open(path, "r", encoding="utf-8") as f:
    manifest = f.read()

receivers = [
    ("CdJewelCaseWidgetReceiver", "BOUNZE! CD Jewel Discman", "widget_cd_jewel_info"),
    ("WalkmanDeckWidgetReceiver", "BOUNZE! Retro Walkman TPS", "widget_walkman_info"),
    ("FrostedPillWidgetReceiver", "BOUNZE! Frosted Glass Pill", "widget_frosted_pill_info"),
    ("KaraokeStageWidgetReceiver", "BOUNZE! Karaoke Lyric Stage", "widget_karaoke_stage_info"),
]

insert_xml = ""
for cls, label, xml_res in receivers:
    if cls not in manifest:
        insert_xml += f'''
        <receiver
            android:name="com.example.orng.widgets.{cls}"
            android:exported="true"
            android:label="{label}">
            <intent-filter>
                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
            </intent-filter>
            <meta-data
                android:name="android.appwidget.provider"
                android:resource="@xml/{xml_res}" />
        </receiver>
'''

if insert_xml:
    assert "</application>" in manifest, "Could not find </application> in AndroidManifest.xml"
    manifest = manifest.replace("</application>", insert_xml + "\n    </application>", 1)
    with open(path, "w", encoding="utf-8") as f:
        f.write(manifest)
    print("Registered 4 new widget receivers in AndroidManifest.xml.")
else:
    print("All 4 widget receivers already registered.")
PYEOF

echo "7. Committing and pushing to main..."
git add "$DRAW_DIR" "$LAY_DIR" "$XML_DIR" "$WIDGET_KT" "$MANIFEST"
git commit -m "feat(widgets): photorealistic aluminum iPod Classic + 4 new synced widgets (CD, Walkman, Frosted Pill, Karaoke Stage)"
git push origin main

echo "Done! Rebuild the APK to see all 19 widgets with full Samsung/Pixel previews."
