package com.example.orng.visualizer

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.orng.audio.AudioTelemetry
import com.example.orng.ui.bouncyClick
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import java.util.Locale

private fun Color.toHexCss(): String = String.format(Locale.US, "#%06X", 0xFFFFFF and this.toArgb())

/**
 * Retro D3.js Visualizer Module reacting in real-time to playback telemetry
 * with bold Neo-Brutalist borders, hard shadows, and automatic offline SVG fallback.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RetroD3VisualizerStage(
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    trackTitle: String,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    var visMode by remember { mutableStateOf("BARS") } // BARS, WAVE, RADIAL
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val bgHex = tokens.palette.surface.toHexCss()
    val inkHex = tokens.palette.ink.toHexCss()
    val accentHex = tokens.palette.accent.toHexCss()
    val accent2Hex = tokens.palette.accent2.toHexCss()
    val highlightHex = tokens.palette.cardHighlight.toHexCss()
    val isDark = tokens.palette.isDark

    val html = remember(bgHex, inkHex, accentHex, accent2Hex, highlightHex, isDark) {
        """
        <!doctype html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width,initial-scale=1.0,user-scalable=no"/>
          <script src="https://cdn.jsdelivr.net/npm/d3@7/dist/d3.min.js"></script>
          <style>
            * { box-sizing: border-box; margin: 0; padding: 0; }
            html, body {
              width: 100%; height: 100%; overflow: hidden;
              background: $bgHex;
              background-image:
                linear-gradient(to right, ${if (isDark) "rgba(255,255,255,0.09)" else "rgba(17,17,17,0.08)"} 1px, transparent 1px),
                linear-gradient(to bottom, ${if (isDark) "rgba(255,255,255,0.09)" else "rgba(17,17,17,0.08)"} 1px, transparent 1px);
              background-size: 22px 22px;
            }
            svg { width: 100%; height: 100%; display: block; }
          </style>
        </head>
        <body>
          <svg id="viz"></svg>
          <script>
            const ink = "$inkHex";
            const palette = ["$accentHex", "$highlightHex", "#FF9DE2", "$accent2Hex", "#FFD84D", "#7CD4FF"];
            let mode = "BARS";
            let state = { bass: 0.25, mid: 0.22, treble: 0.2, energy: 0.24, beat: 0.1, playing: false };
            let tick = 0;

            window.setVisMode = function(m) { mode = m; };
            window.pushTelemetry = function(b, m, t, e, p, playing) {
              state.bass = b; state.mid = m; state.treble = t;
              state.energy = e; state.beat = p; state.playing = !!playing;
            };

            function computeBins(count) {
              const out = [];
              for (let i = 0; i < count; i++) {
                const norm = i / (count - 1);
                const band = norm < 0.33 ? state.bass : (norm < 0.66 ? state.mid : state.treble);
                const wave = Math.abs(Math.sin(tick * 0.11 + i * 0.55));
                const base = state.playing ? (0.14 + band * 0.72 + wave * (0.16 + state.energy * 0.34)) : (0.10 + 0.08 * wave);
                out.push(Math.max(0.08, Math.min(1.0, base + state.beat * 0.14 * (1 - Math.abs(norm - 0.5)))));
              }
              return out;
            }

            function drawFrame() {
              tick++;
              const svgEl = document.getElementById('viz');
              const W = svgEl.clientWidth || 320;
              const H = svgEl.clientHeight || 320;
              const bins = computeBins(16);

              if (typeof d3 !== 'undefined') {
                const svg = d3.select('#viz').attr('viewBox', [0, 0, W, H]);
                svg.selectAll('*').remove();
                if (mode === "BARS") {
                  const pad = 18;
                  const x = d3.scaleBand().domain(d3.range(bins.length)).range([pad, W - pad]).padding(0.24);
                  const maxH = H - pad * 2 - 14;
                  const baseY = H - pad - 4;
                  svg.append('line').attr('x1', pad).attr('x2', W - pad).attr('y1', baseY + 2).attr('y2', baseY + 2)
                    .attr('stroke', ink).attr('stroke-width', 3);
                  svg.selectAll('.sh').data(bins).join('rect')
                    .attr('x', (_, i) => x(i) + 3.5)
                    .attr('y', d => baseY - d * maxH + 3.5)
                    .attr('width', x.bandwidth()).attr('height', d => d * maxH)
                    .attr('rx', 4).attr('fill', ink);
                  svg.selectAll('.bar').data(bins).join('rect')
                    .attr('x', (_, i) => x(i))
                    .attr('y', d => baseY - d * maxH)
                    .attr('width', x.bandwidth()).attr('height', d => d * maxH)
                    .attr('rx', 4)
                    .attr('fill', (_, i) => palette[i % palette.length])
                    .attr('stroke', ink).attr('stroke-width', 2.2);
                } else if (mode === "WAVE") {
                  const pad = 22;
                  const pts = bins.map((d, i) => [
                    pad + (i / (bins.length - 1)) * (W - pad * 2),
                    H * 0.5 + Math.sin(tick * 0.14 + i * 0.65) * (H * 0.34 * d)
                  ]);
                  const line = d3.line().curve(d3.curveCatmullRom);
                  svg.append('path').attr('d', line(pts.map(p => [p[0] + 4, p[1] + 4])))
                    .attr('fill', 'none').attr('stroke', ink).attr('stroke-width', 5);
                  svg.append('path').attr('d', line(pts))
                    .attr('fill', 'none').attr('stroke', palette[0]).attr('stroke-width', 4.5);
                  svg.selectAll('.pt').data(pts).join('rect')
                    .attr('x', p => p[0] - 5).attr('y', p => p[1] - 5)
                    .attr('width', 10).attr('height', 10).attr('rx', 2)
                    .attr('fill', palette[1]).attr('stroke', ink).attr('stroke-width', 2);
                } else {
                  const cx = W / 2, cy = H / 2;
                  const baseR = Math.min(W, H) * 0.20;
                  const maxExt = Math.min(W, H) * 0.24;
                  const g = svg.append('g').attr('transform', 'translate('+cx+','+cy+')');
                  bins.forEach((d, i) => {
                    const ang = (i / bins.length) * Math.PI * 2 + tick * 0.015;
                    const r2 = baseR + d * maxExt;
                    g.append('line')
                      .attr('x1', Math.cos(ang) * baseR).attr('y1', Math.sin(ang) * baseR)
                      .attr('x2', Math.cos(ang) * r2).attr('y2', Math.sin(ang) * r2)
                      .attr('stroke', ink).attr('stroke-width', 10).attr('stroke-linecap', 'round');
                    g.append('line')
                      .attr('x1', Math.cos(ang) * baseR).attr('y1', Math.sin(ang) * baseR)
                      .attr('x2', Math.cos(ang) * r2).attr('y2', Math.sin(ang) * r2)
                      .attr('stroke', palette[i % palette.length]).attr('stroke-width', 6).attr('stroke-linecap', 'round');
                  });
                  g.append('circle').attr('cx', 4).attr('cy', 4).attr('r', baseR * (0.92 + state.beat * 0.14)).attr('fill', ink);
                  g.append('circle').attr('r', baseR * (0.92 + state.beat * 0.14))
                    .attr('fill', palette[1]).attr('stroke', ink).attr('stroke-width', 3);
                }
              } else {
                // Zero-dependency offline SVG fallback
                const pad = 18;
                const step = (W - pad * 2) / bins.length;
                const bw = step * 0.72;
                const maxH = H - pad * 2 - 12;
                const baseY = H - pad - 4;
                let out = '<line x1="'+pad+'" y1="'+(baseY+2)+'" x2="'+(W-pad)+'" y2="'+(baseY+2)+'" stroke="'+ink+'" stroke-width="3" />';
                bins.forEach((d, i) => {
                  const x = pad + i * step;
                  const h = d * maxH;
                  const y = baseY - h;
                  const c = palette[i % palette.length];
                  out += '<rect x="'+(x+3)+'" y="'+(y+3)+'" width="'+bw+'" height="'+h+'" rx="4" fill="'+ink+'" />';
                  out += '<rect x="'+x+'" y="'+y+'" width="'+bw+'" height="'+h+'" rx="4" fill="'+c+'" stroke="'+ink+'" stroke-width="2.2" />';
                });
                svgEl.innerHTML = out;
              }
              requestAnimationFrame(drawFrame);
            }
            requestAnimationFrame(drawFrame);
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    LaunchedEffect(visMode, webViewRef) {
        webViewRef?.evaluateJavascript("window.setVisMode && window.setVisMode('$visMode');", null)
    }

    LaunchedEffect(telemetry, isPlaying, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        val js = String.format(
            Locale.US,
            "window.pushTelemetry && window.pushTelemetry(%.3f,%.3f,%.3f,%.3f,%.3f,%s);",
            telemetry.bassEnergy,
            telemetry.midEnergy,
            telemetry.trebleEnergy,
            telemetry.overallEnergy,
            telemetry.beatPulse,
            if (isPlaying) "true" else "false"
        )
        wv.evaluateJavascript(js, null)
        delay(50L)
    }

    val shape = RoundedCornerShape(tokens.cardRadius)
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(end = 5.dp, bottom = 5.dp)
            .testTag("retro_d3_visualizer_stage")
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(shape)
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(tokens.palette.surface)
                .border(tokens.borderWidth, tokens.palette.borderColor, shape)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.palette.cardHighlight)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RETRO D3 VISUALIZER · $bpm BPM",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.7.sp
                    ),
                    color = Color(0xFF111111)
                )
                Text(
                    text = if (isPlaying) "LIVE FFT" else "STANDBY",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp
                    ),
                    color = Color(0xFF111111)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient = WebViewClient()
                            setBackgroundColor(android.graphics.Color.TRANSPARENT)
                            webViewRef = this
                        }
                    },
                    update = { wv ->
                        webViewRef = wv
                        if (wv.tag != html) {
                            wv.tag = html
                            wv.loadDataWithBaseURL("https://cdn.jsdelivr.net/", html, "text/html", "utf-8", null)
                        }
                    }
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.palette.surface)
                    .border(1.5.dp, tokens.palette.borderColor)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("BARS" to "SPECTRUM", "WAVE" to "CRT WAVE", "RADIAL" to "SUNBURST").forEach { (id, lbl) ->
                    val sel = visMode == id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(if (sel) tokens.palette.accent else tokens.palette.surface2)
                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(50))
                            .bouncyClick { visMode = id }
                            .padding(vertical = 7.dp)
                            .testTag("retro_d3_mode_${id.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lbl,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = if (sel) tokens.palette.onAccent else tokens.palette.ink
                        )
                    }
                }
            }
        }
    }
}
