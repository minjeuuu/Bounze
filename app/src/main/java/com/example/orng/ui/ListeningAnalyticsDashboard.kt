package com.example.orng.ui

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.orng.data.ListeningEventEntity
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun Color.toCssHex(): String {
    val argb = this.toArgb()
    return String.format("#%06X", 0xFFFFFF and argb)
}

/**
 * Interactive D3.js-powered Listening Analytics Dashboard visualizing yearly (12-month)
 * and monthly (30-day) listening trends with bold Neo-Brutalist borders, hard shadows,
 * square-grid patterns, sharp typography, and full offline fallback SVG rendering.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ListeningAnalyticsDashboard(
    tracks: List<TrackEntity>,
    listeningEvents: List<ListeningEventEntity>,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    var rangeMode by remember { mutableStateOf("YEARLY") } // YEARLY, MONTHLY

    val totalMinutes = remember(listeningEvents, tracks) {
        val fromEvents = listeningEvents.sumOf { it.durationMs } / 60_000L
        val fromPlays = tracks.sumOf { it.playCount.toLong() * it.durationMs.coerceAtLeast(180_000L) } / 60_000L
        maxOf(fromEvents, fromPlays)
    }
    val totalPlays = remember(listeningEvents, tracks) {
        maxOf(listeningEvents.size, tracks.sumOf { it.playCount })
    }
    val uniqueDays = remember(listeningEvents) {
        listeningEvents.map { it.dayKey }.distinct().size
    }
    val hiResPercent = remember(tracks) {
        if (tracks.isEmpty()) 0 else (tracks.count { it.isHiRes } * 100) / tracks.size
    }

    // Build 12-month Yearly dataset from real listeningEvents (and play timestamps)
    val yearlySeries = remember(listeningEvents, tracks) {
        val monthNames = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
        val cal = Calendar.getInstance()
        val currentYear = cal.get(Calendar.YEAR)
        val buckets = IntArray(12)
        listeningEvents.forEach { ev ->
            cal.timeInMillis = ev.timestamp
            if (cal.get(Calendar.YEAR) == currentYear) {
                val m = cal.get(Calendar.MONTH).coerceIn(0, 11)
                buckets[m] += (ev.durationMs / 60_000L).toInt().coerceAtLeast(1)
            }
        }
        tracks.filter { it.lastPlayedAt > 0L && it.playCount > 0 }.forEach { tr ->
            cal.timeInMillis = tr.lastPlayedAt
            if (cal.get(Calendar.YEAR) == currentYear) {
                val m = cal.get(Calendar.MONTH).coerceIn(0, 11)
                if (buckets[m] == 0) {
                    buckets[m] += ((tr.playCount * tr.durationMs.coerceAtLeast(180_000L)) / 60_000L).toInt().coerceAtLeast(1)
                }
            }
        }
        monthNames.mapIndexed { idx, label -> label to buckets[idx] }
    }

    // Build 30-day Monthly dataset from real listeningEvents
    val monthlySeries = remember(listeningEvents) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFmt = SimpleDateFormat("dd", Locale.US)
        val byDay = listeningEvents.groupBy { it.dayKey }
            .mapValues { (_, list) -> (list.sumOf { it.durationMs } / 60_000L).toInt().coerceAtLeast(if (list.isNotEmpty()) 1 else 0) }
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -29)
        List(30) {
            val d = cal.time
            val key = sdf.format(d)
            val label = dayFmt.format(d)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            label to (byDay[key] ?: 0)
        }
    }

    val topTracks = remember(tracks) {
        tracks.sortedByDescending { it.playCount }.take(5)
    }
    val topGenres = remember(tracks) {
        tracks.groupBy { it.genre.ifBlank { "Music" } }
            .mapValues { (_, list) -> list.sumOf { it.playCount.coerceAtLeast(1) } }
            .entries.sortedByDescending { it.value }
            .take(5)
    }

    val bgHex = tokens.palette.surface.toCssHex()
    val gridHex = tokens.palette.ink.toCssHex()
    val inkHex = tokens.palette.ink.toCssHex()
    val accentHex = tokens.palette.accent.toCssHex()
    val accent2Hex = tokens.palette.accent2.toCssHex()
    val highlightHex = tokens.palette.cardHighlight.toCssHex()
    val isDark = tokens.palette.isDark

    val d3Html = remember(rangeMode, yearlySeries, monthlySeries, bgHex, inkHex, accentHex, accent2Hex, highlightHex, isDark) {
        val activeData = if (rangeMode == "YEARLY") yearlySeries else monthlySeries
        val jsonPoints = activeData.joinToString(",") { (lbl, mins) -> """{"label":"$lbl","value":$mins}""" }
        val chartTitle = if (rangeMode == "YEARLY") "YEARLY MINUTES · 12 MONTHS" else "MONTHLY PULSE · LAST 30 DAYS"
        val paletteArr = """["$accentHex","#FFD84D","#6EF2A3","$accent2Hex","#7CD4FF","#FF785A"]"""

        """
        <!doctype html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width,initial-scale=1.0,user-scalable=no"/>
          <script src="https://cdn.jsdelivr.net/npm/d3@7/dist/d3.min.js"></script>
          <style>
            * { box-sizing: border-box; margin: 0; padding: 0; font-family: 'Space Grotesk', system-ui, -apple-system, sans-serif; }
            body {
              background: $bgHex;
              color: $inkHex;
              overflow: hidden;
              background-image:
                linear-gradient(to right, ${if (isDark) "rgba(255,255,255,0.07)" else "rgba(17,17,17,0.07)"} 1px, transparent 1px),
                linear-gradient(to bottom, ${if (isDark) "rgba(255,255,255,0.07)" else "rgba(17,17,17,0.07)"} 1px, transparent 1px);
              background-size: 20px 20px;
              padding: 12px;
            }
            .hdr {
              display: flex;
              justify-content: space-between;
              align-items: center;
              margin-bottom: 10px;
            }
            .title {
              font-weight: 900;
              font-size: 12px;
              letter-spacing: 0.9px;
              background: $highlightHex;
              color: #111111;
              border: 2.5px solid #111111;
              box-shadow: 3px 3px 0 #111111;
              padding: 4px 9px;
              border-radius: 6px;
            }
            .tip {
              font-weight: 900;
              font-size: 11px;
              font-family: monospace;
              background: $inkHex;
              color: $bgHex;
              padding: 4px 8px;
              border-radius: 6px;
            }
            #chart-wrap {
              width: 100%;
              height: 224px;
              border: 2.5px solid $inkHex;
              border-radius: 10px;
              background: ${if (isDark) "rgba(17,17,22,0.72)" else "rgba(255,255,255,0.72)"};
              box-shadow: 4px 4px 0 $inkHex;
              overflow: hidden;
            }
            svg { width: 100%; height: 100%; display: block; }
          </style>
        </head>
        <body>
          <div class="hdr">
            <div class="title">$chartTitle</div>
            <div class="tip" id="tooltip">TAP BAR TO INSPECT</div>
          </div>
          <div id="chart-wrap"><svg id="d3svg"></svg></div>
          <script>
            const data = [$jsonPoints];
            const colors = $paletteArr;
            const ink = "$inkHex";
            const accent = "$accentHex";
            const tip = document.getElementById('tooltip');

            function renderFallbackSvg() {
              const svg = document.getElementById('d3svg');
              const W = svg.clientWidth || 340;
              const H = svg.clientHeight || 224;
              const pad = { top: 20, right: 14, bottom: 28, left: 32 };
              const iw = W - pad.left - pad.right;
              const ih = H - pad.top - pad.bottom;
              const maxVal = Math.max(10, ...data.map(d => d.value));
              const step = iw / data.length;
              const bw = Math.max(5, step * 0.68);
              let out = '';
              // Horizontal brutal grid lines
              for (let i = 0; i <= 4; i++) {
                const y = pad.top + ih - (ih * i / 4);
                const v = Math.round(maxVal * i / 4);
                out += '<line x1="'+pad.left+'" y1="'+y+'" x2="'+(W-pad.right)+'" y2="'+y+'" stroke="'+ink+'" stroke-opacity="0.18" stroke-dasharray="4 3" />';
                out += '<text x="'+(pad.left-6)+'" y="'+(y+4)+'" text-anchor="end" font-size="9" font-weight="800" fill="'+ink+'">'+v+'m</text>';
              }
              let linePts = [];
              data.forEach((d, idx) => {
                const x = pad.left + idx * step + (step - bw) / 2;
                const h = Math.max(4, (d.value / maxVal) * ih);
                const y = pad.top + ih - h;
                const c = colors[idx % colors.length];
                // Hard offset shadow
                out += '<rect x="'+(x+3)+'" y="'+(y+3)+'" width="'+bw+'" height="'+h+'" rx="3" fill="'+ink+'" />';
                out += '<rect data-idx="'+idx+'" x="'+x+'" y="'+y+'" width="'+bw+'" height="'+h+'" rx="3" fill="'+c+'" stroke="'+ink+'" stroke-width="2" />';
                linePts.push((x + bw/2) + ',' + y);
                if (data.length <= 12 || idx % 5 === 0) {
                  out += '<text x="'+(x+bw/2)+'" y="'+(H-9)+'" text-anchor="middle" font-size="9" font-weight="900" fill="'+ink+'">'+d.label+'</text>';
                }
              });
              out += '<polyline fill="none" stroke="'+ink+'" stroke-width="2.5" points="'+linePts.join(' ')+'" />';
              svg.innerHTML = out;
              svg.querySelectorAll('rect[data-idx]').forEach(el => {
                el.addEventListener('click', () => {
                  const d = data[+el.getAttribute('data-idx')];
                  tip.textContent = d.label + ' : ' + d.value + ' MIN';
                });
              });
            }

            function renderWithD3() {
              const svgEl = document.getElementById('d3svg');
              const W = svgEl.clientWidth || 340;
              const H = svgEl.clientHeight || 224;
              const margin = { top: 20, right: 14, bottom: 28, left: 34 };
              const iw = W - margin.left - margin.right;
              const ih = H - margin.top - margin.bottom;

              const svg = d3.select('#d3svg').attr('viewBox', [0, 0, W, H]);
              svg.selectAll('*').remove();
              const g = svg.append('g').attr('transform', 'translate('+margin.left+','+margin.top+')');

              const x = d3.scaleBand().domain(data.map(d => d.label)).range([0, iw]).padding(data.length > 14 ? 0.24 : 0.30);
              const maxV = Math.max(10, d3.max(data, d => d.value) || 10);
              const y = d3.scaleLinear().domain([0, maxV]).nice().range([ih, 0]);

              // Brutal horizontal dashed rules
              g.selectAll('.grid-line')
                .data(y.ticks(4))
                .join('line')
                .attr('x1', 0).attr('x2', iw)
                .attr('y1', d => y(d)).attr('y2', d => y(d))
                .attr('stroke', ink).attr('stroke-opacity', 0.18).attr('stroke-dasharray', '4 3');

              // Offset black shadow bars
              g.selectAll('.shadow-bar')
                .data(data)
                .join('rect')
                .attr('x', d => x(d.label) + 3)
                .attr('y', d => Math.min(ih - 4, y(d.value)) + 3)
                .attr('width', x.bandwidth())
                .attr('height', d => Math.max(4, ih - y(d.value)))
                .attr('rx', 3)
                .attr('fill', ink);

              // Neo-brutalist color bars
              g.selectAll('.main-bar')
                .data(data)
                .join('rect')
                .attr('x', d => x(d.label))
                .attr('y', d => Math.min(ih - 4, y(d.value)))
                .attr('width', x.bandwidth())
                .attr('height', d => Math.max(4, ih - y(d.value)))
                .attr('rx', 3)
                .attr('fill', (d, i) => colors[i % colors.length])
                .attr('stroke', ink)
                .attr('stroke-width', 2)
                .on('click', (e, d) => {
                  tip.textContent = d.label + ' : ' + d.value + ' MIN';
                });

              // Bold trend line overlay
              const line = d3.line()
                .x(d => x(d.label) + x.bandwidth() / 2)
                .y(d => Math.min(ih - 4, y(d.value)))
                .curve(d3.curveMonotoneX);

              g.append('path')
                .datum(data)
                .attr('fill', 'none')
                .attr('stroke', ink)
                .attr('stroke-width', 2.4)
                .attr('d', line);

              // Square trend nodes
              g.selectAll('.node')
                .data(data.filter((d, i) => data.length <= 12 || i % 3 === 0))
                .join('rect')
                .attr('x', d => x(d.label) + x.bandwidth() / 2 - 3.5)
                .attr('y', d => Math.min(ih - 4, y(d.value)) - 3.5)
                .attr('width', 7).attr('height', 7)
                .attr('fill', '#FFD84D').attr('stroke', ink).attr('stroke-width', 1.8);

              // X axis labels
              const xAxis = d3.axisBottom(x).tickSize(0).tickValues(
                data.length <= 12 ? x.domain() : x.domain().filter((d, i) => i % 5 === 0)
              );
              g.append('g')
                .attr('transform', 'translate(0,'+(ih+4)+')')
                .call(xAxis)
                .call(a => a.select('.domain').attr('stroke', ink).attr('stroke-width', 2))
                .selectAll('text')
                .attr('fill', ink).attr('font-size', '9px').attr('font-weight', '900');

              // Y axis labels
              g.append('g')
                .call(d3.axisLeft(y).ticks(4).tickFormat(d => d + 'm').tickSize(0))
                .call(a => a.select('.domain').remove())
                .selectAll('text')
                .attr('fill', ink).attr('font-size', '9px').attr('font-weight', '800');
            }

            if (typeof d3 !== 'undefined') {
              renderWithD3();
            } else {
              renderFallbackSvg();
            }
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("listening_analytics_dashboard"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 156.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sharp Neo-Brutalist Header with Checkerboard Strip
        item {
            OrngCard(containerColor = tokens.palette.cardHighlight) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LISTENING ANALYTICS",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp
                                ),
                                color = Color(0xFF111111)
                            )
                            Text(
                                text = "D3.JS TELEMETRY · REAL PLAYBACK HISTORY",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold),
                                color = Color(0xFF111111).copy(alpha = 0.78f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF111111))
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(22.dp))
                        }
                    }

                    // Yearly / Monthly Switcher (Bold Squares)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("YEARLY" to "12-MONTH TREND", "MONTHLY" to "30-DAY PULSE").forEach { (key, title) ->
                            val selected = rangeMode == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) Color(0xFF111111) else Color.White)
                                    .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                    .clickable { rangeMode = key }
                                    .padding(vertical = 10.dp, horizontal = 8.dp)
                                    .testTag("analytics_range_${key.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = if (selected) Color(0xFFCCFF00) else Color(0xFF111111),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // D3.js Interactive Neo-Brutalist Chart Box
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(294.dp)
                    .padding(end = 4.dp, bottom = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 4.dp, y = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.palette.ink)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.palette.surface)
                        .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                webViewClient = WebViewClient()
                                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                            }
                        },
                        update = { wv ->
                            if (wv.tag != d3Html) {
                                wv.tag = d3Html
                                wv.loadDataWithBaseURL("https://cdn.jsdelivr.net/", d3Html, "text/html", "utf-8", null)
                            }
                        }
                    )
                }
            }
        }

        // 2x2 Neo-Brutalist Square KPI Tiles
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AnalyticsSquareTile(
                    label = "MINUTES",
                    value = "$totalMinutes",
                    bg = Color(0xFFCCFF00),
                    icon = Icons.Rounded.Headphones,
                    modifier = Modifier.weight(1f)
                )
                AnalyticsSquareTile(
                    label = "PLAYS",
                    value = "$totalPlays",
                    bg = Color(0xFFFF9DE2),
                    icon = Icons.Rounded.MusicNote,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AnalyticsSquareTile(
                    label = "ACTIVE DAYS",
                    value = "$uniqueDays",
                    bg = Color(0xFF7CD4FF),
                    icon = Icons.Rounded.CalendarMonth,
                    modifier = Modifier.weight(1f)
                )
                AnalyticsSquareTile(
                    label = "HI-RES %",
                    value = "$hiResPercent%",
                    bg = Color(0xFFFFD84D),
                    icon = Icons.Rounded.GraphicEq,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Square Activity Matrix Heatmap (Last 28 Days)
        item {
            OrngCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "28-DAY SQUARE MATRIX",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = tokens.palette.accent, modifier = Modifier.size(18.dp))
                    }
                    val last28 = monthlySeries.takeLast(28)
                    val maxMin = last28.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                    ) {
                        val cols = 7
                        val rows = 4
                        val gap = 6.dp.toPx()
                        val shadowInset = 3.dp.toPx()
                        val usableW = (size.width - shadowInset).coerceAtLeast(1f)
                        val usableH = (size.height - shadowInset).coerceAtLeast(1f)
                        val cellW = (usableW - gap * (cols - 1)) / cols
                        val cellH = (usableH - gap * (rows - 1)) / rows
                        last28.forEachIndexed { idx, (_, mins) ->
                            val r = idx / cols
                            val c = idx % cols
                            val x = c * (cellW + gap)
                            val y = r * (cellH + gap)
                            val ratio = (mins.toFloat() / maxMin).coerceIn(0f, 1f)
                            val fill = when {
                                mins <= 0 -> tokens.palette.surface2
                                ratio > 0.72f -> Color(0xFFCCFF00)
                                ratio > 0.40f -> Color(0xFFFFD84D)
                                else -> Color(0xFF99B8FF)
                            }
                            drawRect(tokens.palette.ink, Offset(x + 2.dp.toPx(), y + 2.dp.toPx()), Size(cellW, cellH))
                            drawRect(fill, Offset(x, y), Size(cellW, cellH))
                            drawRect(
                                color = tokens.palette.ink,
                                topLeft = Offset(x, y),
                                size = Size(cellW, cellH),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx())
                            )
                        }
                    }
                }
            }
        }

        // Top Played Tracks & Genre Share
        item {
            OrngCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "TOP ROTATION",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.ink
                    )
                    if (topTracks.isEmpty()) {
                        Text(
                            text = "Play songs from your Library or YouTube Music to populate live rotation stats.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.palette.inkMuted
                        )
                    } else {
                        topTracks.forEachIndexed { idx, tr ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tokens.palette.surface2)
                                    .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (idx == 0) Color(0xFFCCFF00) else Color(0xFFFFD84D))
                                        .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "#${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = Color(0xFF111111)
                                    )
                                }
                                GenerativeAlbumCover(track = tr, size = 36.dp, cornerRadius = 8.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        tr.title,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = tokens.palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        tr.artist,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.palette.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OrngPillBadge(text = "${tr.playCount}x", useMono = true, bgColor = tokens.palette.cardHighlight)
                            }
                        }
                    }
                }
            }
        }

        if (topGenres.isNotEmpty()) {
            item {
                OrngCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "GENRE BREAKDOWN",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                        val maxGenre = topGenres.maxOf { it.value }.coerceAtLeast(1)
                        val barColors = listOf(Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFFD84D), Color(0xFFFF785A))
                        topGenres.forEachIndexed { idx, (genre, score) ->
                            val frac = (score.toFloat() / maxGenre).coerceIn(0.12f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(genre.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                    Text("$score", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = tokens.palette.inkMuted)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(tokens.palette.surface2)
                                        .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(4.dp))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac)
                                            .height(14.dp)
                                            .background(barColors[idx % barColors.size])
                                    )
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
private fun AnalyticsSquareTile(
    label: String,
    value: String,
    bg: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Box(modifier = modifier.padding(end = 4.dp, bottom = 4.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF111111))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(bg)
                .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111)
                )
                Icon(icon, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
            }
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                color = Color(0xFF111111)
            )
        }
    }
}
