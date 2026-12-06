/* ==========================================================================
   BOUNZE! STUDIO-GRADE INTERACTIVE SHOWCASE ENGINE
   - Zero emojis, zero em dashes, zero en dashes
   - Live Galaxy S24 FE right in the Hero + Full S24 FE / Redmi Pad Pro / Dual Lab
   - All 16 real XML icons, all 30 bespoke Stage renders, all 36 visual Widget cards
   - Interactive BOUNZE! It swipe/click throw, BOUNZE! Party, Vocal Sync, Detect Song, Replay Pack
   ========================================================================== */

(() => {
  const REPO = 'minjeuuu/Bounze';
  const FALLBACK_RELEASES = `https://github.com/${REPO}/releases/latest`;

  const APP_ICONS = [
    { id: 'acid_wink', name: 'Acid Wink' },
    { id: 'pink_pop', name: 'Pink Pop' },
    { id: 'cyan_wave', name: 'Cyan Wave' },
    { id: 'obsidian', name: 'Obsidian' },
    { id: 'poster_gold', name: 'Poster Gold' },
    { id: 'matcha', name: 'Matcha' },
    { id: 'lavender', name: 'Lavender' },
    { id: 'coral', name: 'Coral' },
    { id: 'vinyl', name: 'Vinyl' },
    { id: 'cyber', name: 'Cyber' },
    { id: 'chrome', name: 'Chrome' },
    { id: 'cherry', name: 'Cherry' },
    { id: 'studio', name: 'Studio' },
    { id: 'radio', name: 'Radio' },
    { id: 'volt', name: 'Volt' },
    { id: 'note', name: 'Note' }
  ];

  const STAGE_STYLES = [
    { id: 'vinyl', name: 'Vinyl Turntable', sub: 'BORDERLESS BLACK / COLOR', cat: 'HARDWARE', accent: '#FF9DE2' },
    { id: 'cover', name: 'Brutal Cover', sub: 'SQUARE ART', cat: 'CORE', accent: '#CCFF00' },
    { id: 'ipod', name: 'iPod Classic', sub: 'CLICK WHEEL LCD', cat: 'HARDWARE', accent: '#B6F5DC' },
    { id: 'cassette', name: 'Cassette Deck', sub: 'J-CARD + DUAL REEL', cat: 'HARDWARE', accent: '#FFB58A' },
    { id: 'cd', name: 'CD Discman', sub: 'ART PRINT CD', cat: 'HARDWARE', accent: '#C7B2FF' },
    { id: 'minidisc', name: 'Hi-Res MiniDisc', sub: 'OPTICAL MD', cat: 'HARDWARE', accent: '#7BFFAE' },
    { id: 'coverflow', name: 'Vinyl Coverflow', sub: '3D SLEEVE STACK', cat: 'CORE', accent: '#93C5FD' },
    { id: 'clear_walkman', name: 'Clear Walkman', sub: 'MEGA BASS TAPE', cat: 'HARDWARE', accent: '#67DBFF' },
    { id: 'handheld_dmg', name: 'Handheld LCD', sub: '8-BIT OLIVE LCD', cat: 'HARDWARE', accent: '#9BBC0F' },
    { id: 'reel', name: 'Reel-to-Reel', sub: 'DUAL STUDIO TAPE', cat: 'HARDWARE', accent: '#67DBFF' },
    { id: 'boombox', name: '80s Boombox', sub: 'TWIN WOOFERS', cat: 'HARDWARE', accent: '#FF85C8' },
    { id: 'retro_radio', name: 'Retro FM Radio', sub: 'ANALOG DIAL', cat: 'HARDWARE', accent: '#FF9F68' },
    { id: 'vu_console', name: 'VU Console', sub: 'DUAL NEEDLES', cat: 'HARDWARE', accent: '#FFD84D' },
    { id: 'drum', name: 'MPC Drum Pad', sub: '16 LIVE PADS', cat: 'HARDWARE', accent: '#C7B2FF' },
    { id: 'dual_dj', name: 'Dual DJ Deck', sub: 'SYNC + CROSSFADER', cat: 'HARDWARE', accent: '#67DBFF' },
    { id: 'crt', name: 'CRT Monitor', sub: 'PHOSPHOR WAVE', cat: 'HARDWARE', accent: '#4BE3B0' },
    { id: 'neon_jukebox', name: 'Neon Jukebox', sub: '45 RPM ARCH', cat: 'HARDWARE', accent: '#FF4D9E' },
    { id: 'y2k', name: 'Y2K Desktop', sub: 'RETRO POPUP', cat: 'HARDWARE', accent: '#D8B4FE' },
    { id: 'swiss_poster', name: 'Swiss Poster', sub: 'TYPE + DISC', cat: 'CORE', accent: '#CCFF00' },
    { id: 'bauhaus_grid', name: 'Bauhaus Grid', sub: 'CONSTRUCTIVIST', cat: 'CORE', accent: '#67DBFF' },
    { id: 'riso_print', name: 'Riso Halftone', sub: '2-INK ZINE', cat: 'CORE', accent: '#FF9DE2' },
    { id: 'zine_poster', name: 'Zine Poster', sub: 'RISOGRAPH PRINT', cat: 'CORE', accent: '#FFD84D' },
    { id: 'poster', name: 'Editorial Poster', sub: 'ZINE PRINT', cat: 'CORE', accent: '#FDA4AF' },
    { id: 'book', name: 'Photobook', sub: 'SPREAD VIEW', cat: 'CORE', accent: '#FDE68A' },
    { id: 'vis', name: 'Canvas Visualizer', sub: '24 AUDIO FX', cat: 'VIS', accent: '#CCFF00' },
    { id: 'retro_d3', name: 'Retro D3', sub: 'LIVE SPECTRUM', cat: 'VIS', accent: '#FFD84D' },
    { id: 'dot_scope', name: 'Dot-Matrix Scope', sub: 'LED RACK', cat: 'VIS', accent: '#67DBFF' },
    { id: 'holo_card', name: 'Holo Photocard', sub: '3D FLIPPABLE', cat: 'ART', accent: '#FF9DE2' },
    { id: 'polaroid', name: 'Polaroid', sub: '3D SNAPSHOT', cat: 'ART', accent: '#FFD84D' },
    { id: 'cartoon', name: 'Neo-Brutal Art', sub: '30 BOARDS', cat: 'ART', accent: '#CCFF00' }
  ];

  const HOME_WIDGETS = [
    { id: 'NOW_PLAYING', title: 'Cream Pill Deck', sub: 'Lilac neo-brutal card', size: '4x2', cat: 'PLAYERS', bg: '#CBB6FF', kind: 'pill' },
    { id: 'STUDIO_DECK_PRO', title: 'Studio Deck Pro', sub: 'Cover + progress + transport', size: '4x2', cat: 'PLAYERS', bg: '#CCFF00', kind: 'deck' },
    { id: 'IPOD_CLASSIC', title: 'iPod Classic', sub: 'Aluminum LCD + click wheel', size: '3x4', cat: 'RETRO', bg: '#DCEBF7', kind: 'ipod' },
    { id: 'IPOD_MEDIUM', title: 'iPod Classic Wide', sub: 'Wide LCD + wheel', size: '4x2', cat: 'RETRO', bg: '#E7E2F7', kind: 'ipod' },
    { id: 'VINYL_RECORD', title: 'Turntable Vinyl', sub: 'Borderless 33 RPM disc', size: '4x2', cat: 'RETRO', bg: '#FFB5A7', kind: 'vinyl' },
    { id: 'COMPACT_VINYL', title: 'Square Vinyl Mini', sub: 'Pocket vinyl sleeve', size: '2x2', cat: 'RETRO', bg: '#FFD6EC', kind: 'vinyl' },
    { id: 'CASSETTE_TAPE', title: 'Cassette J-Card', sub: 'Dual spool tape shell', size: '4x2', cat: 'RETRO', bg: '#FFB58A', kind: 'cassette' },
    { id: 'CD_JEWEL_CASE', title: 'CD Jewel Discman', sub: 'Jewel case + spinning CD', size: '4x2', cat: 'RETRO', bg: '#C7B2FF', kind: 'cd' },
    { id: 'WALKMAN_DECK', title: 'Retro Walkman TPS', sub: 'Cobalt tape window', size: '4x2', cat: 'RETRO', bg: '#67DBFF', kind: 'cassette' },
    { id: 'MINIDISC_DECK', title: 'Hi-Res MiniDisc', sub: 'Optical MD shutter', size: '4x2', cat: 'RETRO', bg: '#5EEAD4', kind: 'cd' },
    { id: 'HANDHELD_DMG', title: 'Handheld 8-Bit LCD', sub: 'Olive dot-matrix LCD', size: '4x2', cat: 'RETRO', bg: '#9BBC0F', kind: 'dmg' },
    { id: 'REEL_TO_REEL', title: 'Reel-to-Reel Tape', sub: 'Twin aluminum reels', size: '4x2', cat: 'RETRO', bg: '#67DBFF', kind: 'cassette' },
    { id: 'BOOMBOX_80S', title: '80s Stereo Boombox', sub: 'Twin bass woofers', size: '4x2', cat: 'RETRO', bg: '#FF85C8', kind: 'boombox' },
    { id: 'RETRO_FM_RADIO', title: 'Retro FM Radio', sub: 'Glowing tuning dial', size: '4x2', cat: 'RETRO', bg: '#FF9F68', kind: 'radio' },
    { id: 'VU_CONSOLE', title: 'Analog VU Console', sub: 'Twin studio VU needles', size: '4x2', cat: 'RETRO', bg: '#FFD84D', kind: 'vu' },
    { id: 'MPC_DRUM_PAD', title: 'MPC Drum Pad', sub: '8 lit rubber pads', size: '4x2', cat: 'RETRO', bg: '#C7B2FF', kind: 'mpc' },
    { id: 'DUAL_DJ_DECK', title: 'Dual DJ Deck', sub: 'Twin platters + fader', size: '4x2', cat: 'RETRO', bg: '#67DBFF', kind: 'dj' },
    { id: 'CRT_MONITOR', title: 'CRT Phosphor Scope', sub: 'Glowing green wave', size: '4x2', cat: 'RETRO', bg: '#131623', kind: 'scope', dark: true },
    { id: 'NEON_JUKEBOX', title: 'Neon Jukebox', sub: '45 RPM neon arch', size: '4x2', cat: 'RETRO', bg: '#131623', kind: 'jukebox', dark: true },
    { id: 'SWISS_POSTER', title: 'Swiss Poster Deck', sub: 'Editorial grid card', size: '4x2', cat: 'PLAYERS', bg: '#CCFF00', kind: 'poster' },
    { id: 'BAUHAUS_GRID', title: 'Bauhaus Kinetic Grid', sub: 'Constructivist blocks', size: '4x2', cat: 'PLAYERS', bg: '#67DBFF', kind: 'bauhaus' },
    { id: 'RISO_PRINT', title: 'Riso Halftone Zine', sub: '2-ink screenprint', size: '4x2', cat: 'PLAYERS', bg: '#FF9DE2', kind: 'poster' },
    { id: 'COVERFLOW_3D', title: 'Vinyl Coverflow 3D', sub: 'Layered sleeves stack', size: '4x2', cat: 'PLAYERS', bg: '#93C5FD', kind: 'coverflow' },
    { id: 'POLAROID_CARD', title: 'Polaroid Snapshot', sub: 'Instant print frame', size: '2x2', cat: 'PLAYERS', bg: '#FFFDF8', kind: 'polaroid' },
    { id: 'PHOTOCARD_HOLO', title: 'Holo Photocard', sub: 'Iridescent foil card', size: '2x2', cat: 'PLAYERS', bg: '#FF9DE2', kind: 'polaroid' },
    { id: 'BOUNZY_MASCOT', title: 'Bounzy Mascot Deck', sub: 'Live animated Bounzy', size: '4x2', cat: 'PLAYERS', bg: '#CCFF00', kind: 'bounzy' },
    { id: 'FROSTED_PILL', title: 'Frosted Glass Pill', sub: 'Dark studio pill', size: '4x2', cat: 'PLAYERS', bg: '#161A28', kind: 'pill', dark: true },
    { id: 'SPECTRUM_BARS', title: 'Live Spectrum Dock', sub: '12-bar EQ + codec', size: '4x2', cat: 'PLAYERS', bg: '#67DBFF', kind: 'scope' },
    { id: 'Y2K_WINDOW', title: 'Y2K Pop-Up Window', sub: 'Retro chrome titlebar', size: '4x2', cat: 'PLAYERS', bg: '#CBAEE9', kind: 'y2k' },
    { id: 'TECH_TELEMETRY', title: 'Sector Tech HUD', sub: 'Obsidian telemetry', size: '4x2', cat: 'PLAYERS', bg: '#111420', kind: 'scope', dark: true },
    { id: 'CANDY_BENTO', title: 'Acid Lime Bento', sub: 'Split lavender + lime', size: '4x2', cat: 'PLAYERS', bg: '#CCFF00', kind: 'deck' },
    { id: 'LIVE_LYRICS', title: 'Live Synced Lyrics', sub: 'Real-time karaoke line', size: '4x2', cat: 'LYRICS', bg: '#FFE14D', kind: 'lyrics' },
    { id: 'KARAOKE_STAGE', title: 'Karaoke Lyric Stage', sub: 'Dual spotlight stage', size: '4x2', cat: 'LYRICS', bg: '#FF9DE2', kind: 'lyrics' },
    { id: 'LYRIC_POSTER', title: 'Zine Lyric Poster', sub: 'Bold lyric quote stamp', size: '4x2', cat: 'LYRICS', bg: '#FF9DE2', kind: 'lyrics' },
    { id: 'COMPANION_TIMER', title: 'Study Focus Timer', sub: 'Pomodoro ring + Bounzy', size: '4x2', cat: 'UTILITY', bg: '#8BE28B', kind: 'timer' },
    { id: 'MINI_BOOKSHELF', title: 'Album Bookshelf', sub: '4 numbered spines', size: '4x2', cat: 'UTILITY', bg: '#FFB86C', kind: 'shelf' }
  ];

  const TRACKS = [
    { title: 'Midnight Echoes (Master)', artist: 'Solaris', album: 'Velvet Horizon', spec: 'FLAC 24-BIT / 96KHZ' },
    { title: 'Paper Stars (Live)', artist: 'Solaris', album: 'Velvet Horizon', spec: 'WAV 24-BIT / 48KHZ' },
    { title: 'Neon Boulevard', artist: 'Kairo', album: 'Yerevan Nights', spec: 'FLAC 24-BIT / 192KHZ' },
    { title: 'Afterglow Finale', artist: 'Solaris', album: 'Velvet Horizon', spec: 'ALAC LOSSLESS' }
  ];

  const LYRIC_LINES = [
    { orig: 'Երբ գիշերը գալիս է մեղմ ու լուռ', pron: 'Yerb gishery galis e meghm u lur', tr: 'When the night arrives soft and quiet' },
    { orig: 'Լսում եմ քո ձայնը երազներիս մեջ', pron: 'Lsum em ko dzayny yerazneris mej', tr: 'I hear your voice inside my dreams' },
    { orig: 'Ամեն նոտա փայլում է աստղի պես', pron: 'Amen nota paylum e astghi pes', tr: 'Every single note shines just like a star' },
    { orig: 'Ու սիրտս պարում է ռիթմի տակ', pron: 'U sirts parum e ritmi tak', tr: 'And my heart moves softly to the rhythm' }
  ];

  const CAPTIONS = {
    splash: '01 // KINETIC SPLASH / 5-ACT BOUNZY SHOW + 16-LED VU METER',
    nowplaying: '02 // NOW PLAYING / BORDERLESS VINYL + 30 STAGES + REDMI PAD PRO 2-PANE',
    bounzedrop: '03 // BOUNZE! IT / INSTANT WI-FI THROW WITH COMPLETE TAGS + ART + LRC',
    party: '04 // BOUNZE! PARTY / COLLABORATIVE WIFI JAM, QR INVITE & REACTIONS',
    lyrics: '05 // VOCAL SYNC / PRE-DSP CENTER-VOCAL LOCK + 3-LINE TRANSLATION',
    detect: '06 // DETECT SONG / LIVE ACOUSTIC SONAR RADAR + DETECTIVE BOUNZY',
    dsp: '07 // 10-BAND STUDIO DSP / ZERO-ARTIFACT KARAOKE VOCAL REMOVER',
    widgets: '08 // ANDROID HOME / 36 LIVE GLANCE WIDGETS + 16 REAL XML ICONS',
    library: '09 // SOUND VAULT + YOUTUBE HUB / ICON-ONLY PAD RAIL + 3-ZONE MINIPLAYER',
    search: '10 // SMART SEARCH / DETECTIVE BOUNZY + VERSION GUARD'
  };

  const state = {
    hw: 'redmipad', // 'redmipad' | 's24fe' | 'dual'
    screen: 'nowplaying',
    activeIconId: 'acid_wink',
    activeStageId: 'vinyl',
    activeWidgetId: 'VINYL_RECORD',
    stageFilter: 'ALL',
    widgetFilter: 'ALL',
    isPlaying: true,
    vinylColor: false,
    trackIdx: 0,
    lyricLine: 1,
    karaokePct: 85,
    detectState: 'IDLE',
    partyReaction: 'BASS DROP!',
    bouncedCount: 0,
    eqBands: [76, 84, 62, 54, 48, 58, 72, 80, 68, 74]
  };

  function curTrack() { return TRACKS[state.trackIdx % TRACKS.length]; }

  function burstConfetti(x, y, count = 18) {
    const colors = ['#CCFF00', '#FF4D9E', '#67DBFF', '#FFD84D', '#C7B2FF', '#FFFDF8'];
    for (let i = 0; i < count; i++) {
      const el = document.createElement('div');
      el.className = 'confetti-bit';
      const a = (Math.PI * 2 * i) / count + (Math.random() - 0.5) * 0.45;
      const d = 55 + Math.random() * 125;
      el.style.left = `${x}px`;
      el.style.top = `${y}px`;
      el.style.background = colors[i % colors.length];
      el.style.borderRadius = i % 2 === 0 ? '2px' : '50%';
      el.style.setProperty('--tx', `${Math.cos(a) * d}px`);
      el.style.setProperty('--ty', `${Math.sin(a) * d - 34}px`);
      el.style.setProperty('--rot', `${(Math.random() - 0.5) * 520}deg`);
      document.body.appendChild(el);
      setTimeout(() => el.remove(), 920);
    }
  }

  async function loadLatestApk() {
    const vEl = document.getElementById('releaseVersionText');
    const sEl = document.getElementById('releaseSizeText');
    const badge = document.getElementById('dlBadgeTag');
    const btns = ['navDownloadBtn', 'heroDownloadBtn', 'mainApkDownloadBtn']
      .map(id => document.getElementById(id)).filter(Boolean);
    try {
      const res = await fetch(`https://api.github.com/repos/${REPO}/releases/latest`, {
        headers: { Accept: 'application/vnd.github+json' }
      });
      if (!res.ok) throw new Error('none');
      const rel = await res.json();
      const assets = Array.isArray(rel.assets) ? rel.assets : [];
      const apk = assets.find(a => /\.apk$/i.test(a.name) && /release/i.test(a.name))
        || assets.find(a => /\.apk$/i.test(a.name));
      const tag = (rel.tag_name || rel.name || 'LATEST').toUpperCase();
      const url = apk ? apk.browser_download_url : (rel.html_url || FALLBACK_RELEASES);
      const mb = apk && apk.size ? `${(apk.size / (1024 * 1024)).toFixed(1)} MB` : 'SIGNED APK';
      btns.forEach(b => { b.href = url; if (apk) b.setAttribute('download', apk.name); });
      if (vEl) vEl.textContent = `LATEST RELEASE: ${tag}`;
      if (sEl) sEl.textContent = `${mb} / DIRECT 1-CLICK APK`;
      if (badge) badge.textContent = `RELEASE ${tag} / ${mb}`;
    } catch {
      btns.forEach(b => { b.href = FALLBACK_RELEASES; });
      if (vEl) vEl.textContent = 'ANDROID HI-RES BUILD READY';
      if (sEl) sEl.textContent = 'GITHUB RELEASES / DIRECT APK';
    }
  }

  // ==================== BESPOKE STAGE VISUAL RENDERER (ALL 30 STAGES) ====================
  function renderStageVisual(stageId, compact = false) {
    const h = compact ? '84px' : '174px';
    const tr = curTrack();
    switch (stageId) {
      case 'vinyl':
        if (compact) {
          return `<div style="height:${h};background:#EFEAE0;border:2px solid #111;border-radius:10px;display:flex;align-items:center;justify-content:center;">
            <div style="width:48px;height:48px;border-radius:8px;border:2px solid #111;background:linear-gradient(135deg,#FF4D9E,#FFD84D);z-index:2;"></div>
            <div style="width:52px;height:52px;border-radius:50%;background:repeating-radial-gradient(circle,#06070A 0 2px,#181A22 3px,#06070A 4px);margin-left:-20px;display:flex;align-items:center;justify-content:center;box-shadow:0 4px 10px rgba(0,0,0,0.3);"><div style="width:17px;height:17px;border-radius:50%;background:#FF4D9E;border:1.5px solid #fff;"></div></div>
          </div>`;
        }
        return `<div class="vinyl-stage">
          <div class="vinyl-rig">
            <div class="vinyl-sleeve">
              <span class="chip chip-dark" style="font-size:0.52rem;padding:2px 6px;">24-BIT FLAC</span>
              <div>
                <div style="font-family:var(--font-display);font-size:0.8rem;line-height:1.05;">${tr.title.split(' ')[0].toUpperCase()}</div>
                <div style="font-family:var(--font-mono);font-size:0.55rem;font-weight:800;">${tr.artist.toUpperCase()}</div>
              </div>
            </div>
            <div class="vinyl-platter ${state.vinylColor ? 'colored' : 'black'} ${state.isPlaying ? 'spin' : ''}">
              <div class="vinyl-sheen"></div>
              <div class="vinyl-label"><div class="vinyl-hole"></div></div>
            </div>
          </div>
        </div>`;
      case 'ipod':
        return `<div style="height:${h};background:#E2E8F0;border:2px solid #111;border-radius:12px;padding:7px;display:flex;flex-direction:column;align-items:center;justify-content:space-between;">
          <div style="width:88%;height:44%;background:#C7D9BE;border:1.8px solid #111;border-radius:6px;padding:3px 6px;font-family:var(--font-mono);font-size:${compact ? '0.48rem' : '0.64rem'};font-weight:800;display:flex;flex-direction:column;justify-content:space-between;">
            <span>NOW PLAYING</span><span>${tr.title.slice(0, 16)}</span>
          </div>
          <div style="width:${compact ? '34px' : '72px'};height:${compact ? '34px' : '72px'};border-radius:50%;background:#FFFDF8;border:2px solid #111;display:flex;align-items:center;justify-content:center;">
            <div style="width:${compact ? '12px' : '24px'};height:${compact ? '12px' : '24px'};border-radius:50%;background:#CBD5E1;border:1.6px solid #111;"></div>
          </div>
        </div>`;
      case 'cassette':
      case 'clear_walkman':
      case 'reel':
        return `<div style="height:${h};background:${stageId === 'cassette' ? '#FF9F68' : '#67DBFF'};border:2px solid #111;border-radius:12px;padding:8px;display:flex;flex-direction:column;justify-content:space-between;">
          <div style="background:#FFFDF8;border:1.8px solid #111;border-radius:5px;padding:2px 6px;font-family:var(--font-mono);font-size:${compact ? '0.48rem' : '0.62rem'};font-weight:800;">SIDE A / CHROME 90</div>
          <div style="display:flex;justify-content:space-around;align-items:center;background:#111;border-radius:8px;padding:${compact ? '5px' : '14px'};">
            <span style="width:${compact ? '20px' : '44px'};height:${compact ? '20px' : '44px'};border-radius:50%;border:2.5px dashed #CCFF00;animation:spinSlow 3s linear infinite;"></span>
            <span style="width:${compact ? '20px' : '44px'};height:${compact ? '20px' : '44px'};border-radius:50%;border:2.5px dashed #FF9DE2;animation:spinSlow 3s linear infinite;"></span>
          </div>
        </div>`;
      case 'cd':
      case 'minidisc':
        return `<div style="height:${h};background:${stageId === 'cd' ? '#C7B2FF' : '#7BFFAE'};border:2px solid #111;border-radius:12px;display:flex;align-items:center;justify-content:center;">
          <div style="width:${compact ? '56px' : '124px'};height:${compact ? '56px' : '124px'};border-radius:50%;border:2px solid #111;background:conic-gradient(#FFFDF8,#67DBFF,#FF9DE2,#CCFF00,#FFFDF8);display:flex;align-items:center;justify-content:center;animation:spinSlow 6s linear infinite;">
            <div style="width:${compact ? '18px' : '38px'};height:${compact ? '18px' : '38px'};border-radius:50%;background:#FFFDF8;border:2px solid #111;"></div>
          </div>
        </div>`;
      case 'boombox':
        return `<div style="height:${h};background:#FF85C8;border:2px solid #111;border-radius:12px;padding:8px;display:flex;align-items:center;justify-content:space-between;gap:7px;">
          <div style="width:${compact ? '36px' : '68px'};height:${compact ? '36px' : '68px'};border-radius:50%;background:#111;display:flex;align-items:center;justify-content:center;"><span style="width:52%;height:52%;border-radius:50%;background:#CCFF00;"></span></div>
          <div style="flex:1;height:56%;background:#111;border-radius:6px;display:flex;align-items:center;justify-content:center;color:#CCFF00;font-family:var(--font-mono);font-size:0.55rem;font-weight:800;">STEREO</div>
          <div style="width:${compact ? '36px' : '68px'};height:${compact ? '36px' : '68px'};border-radius:50%;background:#111;display:flex;align-items:center;justify-content:center;"><span style="width:52%;height:52%;border-radius:50%;background:#67DBFF;"></span></div>
        </div>`;
      case 'drum':
        return `<div style="height:${h};background:#151824;border:2px solid #111;border-radius:12px;padding:7px;display:grid;grid-template-columns:repeat(4,1fr);gap:4px;">
          ${Array.from({ length: 8 }, (_, i) => `<span style="border-radius:5px;border:1.5px solid #111;background:${[0, 2, 5, 7].includes(i) ? ['#CCFF00', '#FF4D9E', '#67DBFF', '#FFD84D'][i % 4] : '#2A3042'};"></span>`).join('')}
        </div>`;
      case 'vu_console':
      case 'retro_radio':
        return `<div style="height:${h};background:#FFD84D;border:2px solid #111;border-radius:12px;padding:8px;display:flex;gap:6px;align-items:center;">
          ${['L', 'R'].map(ch => `<div style="flex:1;height:82%;background:#FFFDF5;border:1.8px solid #111;border-radius:8px;position:relative;overflow:hidden;display:flex;align-items:flex-end;justify-content:center;">
            <span style="width:2.5px;height:75%;background:#FF3B5C;transform:rotate(${ch === 'L' ? '-18deg' : '22deg'});transform-origin:bottom center;"></span>
          </div>`).join('')}
        </div>`;
      case 'dual_dj':
        return `<div style="height:${h};background:#161A28;border:2px solid #111;border-radius:12px;padding:8px;display:flex;align-items:center;justify-content:space-around;">
          <span style="width:${compact ? '40px' : '78px'};height:${compact ? '40px' : '78px'};border-radius:50%;background:#06070A;border:2.5px solid #CCFF00;display:flex;align-items:center;justify-content:center;"><span style="width:32%;height:32%;border-radius:50%;background:#CCFF00;"></span></span>
          <span style="width:14px;height:66%;background:#2E3548;border-radius:4px;"></span>
          <span style="width:${compact ? '40px' : '78px'};height:${compact ? '40px' : '78px'};border-radius:50%;background:#06070A;border:2.5px solid #FF4D9E;display:flex;align-items:center;justify-content:center;"><span style="width:32%;height:32%;border-radius:50%;background:#FF4D9E;"></span></span>
        </div>`;
      case 'crt':
      case 'vis':
      case 'retro_d3':
      case 'dot_scope':
        return `<div style="height:${h};background:#0D1318;border:2px solid #111;border-radius:12px;padding:8px;display:flex;flex-direction:column;justify-content:space-between;">
          <span style="font-family:var(--font-mono);font-size:0.5rem;color:#4BE3B0;font-weight:800;">60FPS SPECTRUM</span>
          <div style="display:flex;gap:3px;align-items:flex-end;height:${compact ? '42px' : '106px'};">
            ${[36, 74, 96, 54, 88, 42, 92, 66, 84, 52, 76, 44].map((v, i) => `<span style="flex:1;height:${v}%;background:${i % 3 === 0 ? '#CCFF00' : i % 3 === 1 ? '#4BE3B0' : '#67DBFF'};border-radius:2px;"></span>`).join('')}
          </div>
        </div>`;
      case 'handheld_dmg':
        return `<div style="height:${h};background:#E5E2D7;border:2px solid #111;border-radius:12px;padding:7px;display:flex;flex-direction:column;">
          <div style="flex:1;background:#9BBC0F;border:1.8px solid #111;border-radius:6px;padding:5px;font-family:var(--font-mono);font-size:${compact ? '0.5rem' : '0.7rem'};font-weight:800;color:#0F380F;">8-BIT DMG LCD<br/>HI-RES PLAY</div>
        </div>`;
      case 'neon_jukebox':
        return `<div style="height:${h};background:#12131F;border:2px solid #FF4D9E;border-radius:12px;display:flex;align-items:center;justify-content:center;">
          <div style="width:${compact ? '56px' : '118px'};height:${compact ? '64px' : '132px'};border-radius:99px 99px 10px 10px;border:3px solid #FF4D9E;background:linear-gradient(180deg,#FF4D9E,#FFD84D 50%,#67DBFF);display:flex;align-items:center;justify-content:center;font-family:var(--font-display);font-size:0.64rem;color:#111;">45 RPM</div>
        </div>`;
      case 'y2k':
        return `<div style="height:${h};background:#D8B4FE;border:2px solid #111;border-radius:12px;overflow:hidden;display:flex;flex-direction:column;">
          <div style="background:#FF4D9E;border-bottom:2px solid #111;padding:3px 7px;font-family:var(--font-mono);font-size:0.5rem;font-weight:800;color:#fff;">BOUNZE.EXE</div>
          <div style="flex:1;display:flex;align-items:center;justify-content:center;font-family:var(--font-display);font-size:${compact ? '0.68rem' : '1.05rem'};">Y2K DECK</div>
        </div>`;
      case 'coverflow':
        return `<div style="height:${h};background:#93C5FD;border:2px solid #111;border-radius:12px;display:flex;align-items:center;justify-content:center;gap:4px;">
          <span style="width:24%;height:62%;background:#FFD84D;border:1.8px solid #111;border-radius:6px;transform:rotate(-8deg);"></span>
          <span style="width:36%;height:78%;background:#FF4D9E;border:2px solid #111;border-radius:8px;z-index:2;"></span>
          <span style="width:24%;height:62%;background:#CCFF00;border:1.8px solid #111;border-radius:6px;transform:rotate(8deg);"></span>
        </div>`;
      default: {
        const st = STAGE_STYLES.find(s => s.id === stageId) || STAGE_STYLES[1];
        return `<div style="height:${h};background:${st.accent};border:2px solid #111;border-radius:12px;padding:9px;display:flex;flex-direction:column;justify-content:space-between;">
          <span class="chip chip-dark" style="font-size:0.48rem;padding:2px 6px;width:fit-content;">${st.sub}</span>
          <div style="font-family:var(--font-display);font-size:${compact ? '0.74rem' : '1.18rem'};line-height:1.05;">${st.name.toUpperCase()}</div>
          <div style="font-family:var(--font-mono);font-size:0.52rem;font-weight:800;">${tr.artist.toUpperCase()} / ${tr.title.split(' ')[0].toUpperCase()}</div>
        </div>`;
      }
    }
  }

  // ==================== REAL VISUAL MINI-WIDGET ART FOR ALL 36 WIDGETS ====================
  function renderWidgetVisualArt(w) {
    const ic = `assets/icons/${state.activeIconId}.svg`;
    switch (w.kind) {
      case 'vinyl':
        return `<div class="wid-visual" style="background:#EFEAE0;">
          <img src="${ic}" alt="" style="width:46px;height:46px;border-radius:9px;border:2px solid #111;z-index:2;" />
          <div style="width:52px;height:52px;border-radius:50%;background:repeating-radial-gradient(circle,#06070A 0 2px,#191B24 3px,#06070A 4px);margin-left:-24px;display:flex;align-items:center;justify-content:center;"><span style="width:16px;height:16px;border-radius:50%;background:#FF4D9E;border:1.5px solid #fff;"></span></div>
          <div style="margin-left:auto;display:flex;gap:4px;"><span class="chip chip-dark" style="font-size:0.5rem;padding:3px 6px;">PLAY</span></div>
        </div>`;
      case 'ipod':
        return `<div class="wid-visual" style="background:#E2E8F0;">
          <div style="flex:1;height:52px;background:#C7D9BE;border:1.8px solid #111;border-radius:6px;padding:4px 6px;font-family:var(--font-mono);font-size:0.5rem;font-weight:800;">MIDNIGHT<br/>1:42 / 3:48</div>
          <div style="width:46px;height:46px;border-radius:50%;background:#FFFDF8;border:2px solid #111;display:flex;align-items:center;justify-content:center;flex-shrink:0;"><span style="width:16px;height:16px;border-radius:50%;background:#CBD5E1;border:1.5px solid #111;"></span></div>
        </div>`;
      case 'cassette':
        return `<div class="wid-visual" style="background:#141724;">
          <span style="width:32px;height:32px;border-radius:50%;border:2.4px dashed #CCFF00;animation:spinSlow 3s linear infinite;"></span>
          <div style="flex:1;height:12px;background:#2A3042;border-radius:6px;"></div>
          <span style="width:32px;height:32px;border-radius:50%;border:2.4px dashed #FF9DE2;animation:spinSlow 3s linear infinite;"></span>
        </div>`;
      case 'boombox':
        return `<div class="wid-visual" style="background:#141724;">
          <span style="width:38px;height:38px;border-radius:50%;background:#CCFF00;border:4px solid #2A3042;"></span>
          <div style="flex:1;height:34px;border:1.5px solid #67DBFF;border-radius:6px;display:flex;align-items:center;justify-content:center;font-family:var(--font-mono);font-size:0.5rem;color:#67DBFF;font-weight:800;">BASS</div>
          <span style="width:38px;height:38px;border-radius:50%;background:#FF4D9E;border:4px solid #2A3042;"></span>
        </div>`;
      case 'mpc':
        return `<div class="wid-visual" style="background:#141724;display:grid;grid-template-columns:repeat(4,1fr);gap:4px;">
          ${['#CCFF00','#2B3144','#FF4D9E','#2B3144','#2B3144','#67DBFF','#2B3144','#FFD84D'].map(c => `<span style="height:24px;border-radius:4px;background:${c};border:1.4px solid #111;"></span>`).join('')}
        </div>`;
      case 'vu':
      case 'radio':
        return `<div class="wid-visual" style="background:#FFFDF5;">
          <div style="flex:1;height:52px;background:#FEF3C7;border:1.8px solid #111;border-radius:7px;display:flex;align-items:flex-end;justify-content:center;"><span style="width:2.5px;height:36px;background:#FF3B5C;transform:rotate(-20deg);transform-origin:bottom;"></span></div>
          <div style="flex:1;height:52px;background:#FEF3C7;border:1.8px solid #111;border-radius:7px;display:flex;align-items:flex-end;justify-content:center;"><span style="width:2.5px;height:36px;background:#FF3B5C;transform:rotate(24deg);transform-origin:bottom;"></span></div>
        </div>`;
      case 'scope':
        return `<div class="wid-visual" style="background:#0B0E17;align-items:flex-end;gap:3px;">
          ${[34,68,94,52,86,44,98,64,78,48,82,58].map((v, i) => `<span style="flex:1;height:${v}%;background:${i % 2 === 0 ? '#CCFF00' : '#67DBFF'};border-radius:2px;"></span>`).join('')}
        </div>`;
      case 'lyrics':
        return `<div class="wid-visual" style="background:#11131D;flex-direction:column;align-items:flex-start;justify-content:center;gap:3px;">
          <span style="font-family:var(--font-display);font-size:0.66rem;color:#CCFF00;">I HEAR YOUR VOICE</span>
          <span style="font-family:var(--font-mono);font-size:0.52rem;color:#67DBFF;font-weight:800;">INSIDE MY DREAMS</span>
        </div>`;
      case 'bounzy':
        return `<div class="wid-visual" style="background:#FFFDF8;">
          <canvas data-bounzy="DANCING_GROOVE" data-stable="1" width="54" height="54" style="width:54px;height:54px;flex-shrink:0;"></canvas>
          <div style="flex:1;min-width:0;">
            <div style="font-family:var(--font-display);font-size:0.66rem;">BOUNZY LIVE</div>
            <div style="font-family:var(--font-mono);font-size:0.5rem;font-weight:800;">SINGING ALONG!</div>
          </div>
        </div>`;
      case 'shelf':
        return `<div class="wid-visual" style="background:#1A1512;gap:5px;">
          ${['#CCFF00','#FF4D9E','#67DBFF','#FFD84D','#C7B2FF'].map((c, i) => `<span style="flex:1;height:100%;background:${c};border:1.6px solid #111;border-radius:4px;display:flex;align-items:center;justify-content:center;font-family:var(--font-mono);font-size:0.52rem;font-weight:800;">0${i + 1}</span>`).join('')}
        </div>`;
      case 'timer':
        return `<div class="wid-visual" style="background:#11141E;color:#CCFF00;justify-content:center;gap:12px;">
          <span style="width:42px;height:42px;border-radius:50%;border:4px solid #CCFF00;display:flex;align-items:center;justify-content:center;font-family:var(--font-mono);font-size:0.58rem;font-weight:800;">25m</span>
          <div style="font-family:var(--font-display);font-size:0.9rem;">24:18</div>
        </div>`;
      case 'dmg':
        return `<div class="wid-visual" style="background:#9BBC0F;color:#0F380F;font-family:var(--font-mono);font-size:0.58rem;font-weight:800;">
          <span>8-BIT AUDIO<br/>24-BIT FLAC</span>
          <span style="padding:3px 6px;border:1.5px solid #0F380F;border-radius:4px;">PLAY</span>
        </div>`;
      case 'y2k':
        return `<div class="wid-visual" style="background:#FFFDF8;padding:0;flex-direction:column;align-items:stretch;">
          <div style="background:#FF4D9E;border-bottom:1.8px solid #111;padding:2px 7px;font-family:var(--font-mono);font-size:0.48rem;font-weight:800;color:#fff;">BOUNZE_WIN98.EXE</div>
          <div style="flex:1;display:flex;align-items:center;justify-content:space-between;padding:0 8px;font-family:var(--font-display);font-size:0.64rem;"><span>SOLARIS</span><span class="chip chip-lime" style="font-size:0.48rem;padding:1px 6px;">PLAY</span></div>
        </div>`;
      default:
        return `<div class="wid-visual" style="background:${w.dark ? '#1C2133' : '#FFFDF8'};color:${w.dark ? '#FFFDF8' : '#111'};">
          <img src="${ic}" alt="" style="width:44px;height:44px;border-radius:10px;border:2px solid #111;flex-shrink:0;" />
          <div style="flex:1;min-width:0;">
            <div style="font-family:var(--font-display);font-size:0.68rem;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">Midnight Echoes</div>
            <div style="height:6px;background:rgba(128,128,128,0.28);border-radius:99px;margin-top:5px;overflow:hidden;"><div style="width:64%;height:100%;background:${w.dark ? '#CCFF00' : '#111'};"></div></div>
          </div>
          <span class="chip chip-lime" style="font-size:0.48rem;padding:2px 6px;">PLAY</span>
        </div>`;
    }
  }

  // ==================== ICON-ONLY TABLET RAIL + 3-ZONE MINIPLAYER ====================
  function railSvg(k) {
    const map = {
      library: '<rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/>',
      dsp: '<path d="M5 19V10M10 19V5M15 19V13M20 19V8"/>',
      search: '<circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/>',
      party: '<circle cx="9" cy="9" r="3.4"/><circle cx="16.5" cy="10" r="2.6"/><path d="M3 19c0-3 2.8-5 6-5s6 2 6 5"/>',
      bounzedrop: '<path d="M13 2L4 14h7l-1 8 9-12h-7l1-8z"/>'
    };
    return `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">${map[k] || map.library}</svg>`;
  }

  function wrapTabletShell(activeKey, bodyHtml, isPad) {
    if (!isPad) return `<div class="inapp">${bodyHtml}</div>`;
    const tr = curTrack();
    const tabs = [
      ['library', '#CCFF00', 'Library'],
      ['dsp', '#67DBFF', 'Equalizer'],
      ['search', '#FF9DE2', 'Search'],
      ['party', '#FFD84D', 'BOUNZE! Party'],
      ['bounzedrop', '#7BFFAE', 'BOUNZE! It']
    ];
    return `
      <div class="pad-shell">
        <aside class="pad-rail" aria-label="Icon Only Tablet Rail">
          <button data-jump="nowplaying" title="Now Playing" style="width:44px;height:44px;border-radius:13px;border:2px solid #111;background:var(--lime);padding:3px;box-shadow:2px 2px 0 #111;">
            <img src="assets/icons/${state.activeIconId}.svg" alt="B" style="width:34px;height:34px;border-radius:8px;border:1.5px solid #111;" />
          </button>
          <div style="width:28px;height:2px;background:rgba(17,17,17,0.18);"></div>
          ${tabs.map(([k, col, title]) => `
            <button class="pad-rail-btn ${activeKey === k ? 'active' : ''}" style="${activeKey === k ? `background:${col};` : ''}" title="${title}" data-jump="${k}">${railSvg(k)}</button>
          `).join('')}
        </aside>
        <div class="pad-content">
          <div style="flex:1;display:flex;flex-direction:column;gap:10px;">${bodyHtml}</div>
          <div class="pad-bottom-bar">
            <div style="display:flex;align-items:center;gap:8px;min-width:0;cursor:pointer;" data-jump="nowplaying">
              <img src="assets/icons/${state.activeIconId}.svg" alt="" style="width:34px;height:34px;border-radius:8px;border:1.8px solid #111;flex-shrink:0;" />
              <div style="min-width:0;">
                <div style="font-family:var(--font-display);font-size:0.72rem;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${tr.title}</div>
                <div style="font-family:var(--font-mono);font-size:0.55rem;font-weight:800;color:var(--ink-muted);">${tr.artist} / ${tr.album}</div>
              </div>
            </div>
            <div style="display:flex;align-items:center;gap:5px;">
              <button data-prev="1" class="btn btn-cream" style="padding:4px 8px;font-size:0.56rem;box-shadow:none;">PREV</button>
              <button data-play="1" class="btn btn-lime" style="padding:5px 11px;font-size:0.58rem;box-shadow:none;">${state.isPlaying ? 'PAUSE' : 'PLAY'}</button>
              <button data-next="1" class="btn btn-cream" style="padding:4px 8px;font-size:0.56rem;box-shadow:none;">NEXT</button>
            </div>
            <div style="display:flex;justify-content:flex-end;gap:5px;">
              <button data-jump="bounzedrop" class="chip chip-lime" style="font-size:0.52rem;cursor:pointer;">BOUNZE! IT</button>
              <button data-jump="lyrics" class="chip chip-dark" style="font-size:0.52rem;cursor:pointer;">LYRICS</button>
            </div>
          </div>
        </div>
      </div>`;
  }

  // ==================== BUILD SCREEN HTML FOR PHONE OR TABLET ====================
  function buildScreenHtml(screenId, isPad) {
    const tr = curTrack();
    switch (screenId) {
      case 'splash':
        return `<div class="inapp" style="background:var(--lime);justify-content:space-between;align-items:center;text-align:center;">
          <div style="display:flex;width:100%;justify-content:space-between;">
            <span class="chip chip-dark" style="font-size:0.56rem;">BOUNZE!</span>
            <span class="chip chip-cream" style="font-size:0.56rem;">24-BIT HI-RES DSP</span>
          </div>
          <div style="display:flex;flex-direction:column;align-items:center;gap:12px;">
            <canvas data-bounzy="UPBEAT_PARTY_JUMP" data-poke="1" width="144" height="144" style="width:144px;height:144px;cursor:pointer;"></canvas>
            <div style="display:flex;gap:4px;">
              ${['B','O','U','N','Z','E','!'].map((ch, i) => `
                <span style="width:30px;height:36px;display:inline-flex;align-items:center;justify-content:center;font-family:var(--font-display);font-size:1rem;border:2px solid #111;border-radius:8px;box-shadow:2.5px 2.5px 0 #111;background:${i % 2 === 0 ? '#111' : ['#FF4D9E','#67DBFF','#FFD84D','#FFFDF8'][i % 4]};color:${i % 2 === 0 ? '#CCFF00' : '#111'};">${ch}</span>
              `).join('')}
            </div>
            <span class="chip chip-dark" style="font-size:0.56rem;">5-ACT BOUNZY SHOW / TAP TO FLIP</span>
          </div>
          <div style="width:100%;">
            <div style="display:flex;gap:3px;background:#111;padding:4px;border-radius:9px;">
              ${Array.from({ length: 16 }, (_, i) => `<span style="flex:1;height:12px;border-radius:3px;background:${i > 12 ? '#FF4D9E' : i > 8 ? '#FFD84D' : i > 4 ? '#67DBFF' : '#CCFF00'};"></span>`).join('')}
            </div>
          </div>
        </div>`;

      case 'nowplaying': {
        const st = STAGE_STYLES.find(x => x.id === state.activeStageId) || STAGE_STYLES[0];
        const quick = ['vinyl', 'ipod', 'cassette', 'boombox', 'drum', 'crt'];
        const deckCol = `
          <div style="display:flex;flex-direction:column;gap:8px;">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;flex-wrap:wrap;">
              <span class="chip chip-dark" style="font-size:0.54rem;">STAGE: ${st.name.toUpperCase()}</span>
              ${state.activeStageId === 'vinyl'
                ? `<button data-vinyl-color="1" class="chip ${state.vinylColor ? 'chip-gold' : 'chip-lime'}" style="font-size:0.54rem;cursor:pointer;">${state.vinylColor ? 'COLOR LP' : 'BLACK LP'}</button>`
                : `<button data-jump="bounzedrop" class="chip chip-pink" style="font-size:0.54rem;cursor:pointer;">BOUNZE! IT</button>`}
            </div>
            <div style="display:flex;gap:4px;overflow-x:auto;padding-bottom:2px;">
              ${quick.map(sid => {
                const so = STAGE_STYLES.find(x => x.id === sid);
                return `<button data-stage="${sid}" class="chip ${state.activeStageId === sid ? 'chip-lime' : 'chip-cream'}" style="font-size:0.52rem;padding:2px 7px;cursor:pointer;">${so.name.split(' ')[0]}</button>`;
              }).join('')}
            </div>
            ${renderStageVisual(state.activeStageId, false)}
            <div style="display:flex;align-items:center;gap:8px;">
              <canvas data-bounzy="${state.isPlaying ? 'DANCING_GROOVE' : 'SLEEPY_ZZZ'}" data-stable="1" width="44" height="44" style="width:44px;height:44px;flex-shrink:0;"></canvas>
              <div style="flex:1;min-width:0;">
                <div style="font-family:var(--font-display);font-size:0.9rem;line-height:1.1;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${tr.title}</div>
                <div style="font-family:var(--font-mono);font-size:0.6rem;font-weight:800;color:var(--ink-muted);">${tr.artist} / ${tr.spec}</div>
              </div>
              <button data-jump="bounzedrop" class="chip chip-lime" style="font-size:0.52rem;cursor:pointer;">BOUNZE</button>
            </div>
            <div style="display:flex;gap:2.5px;align-items:flex-end;height:22px;">
              ${Array.from({ length: 22 }, (_, i) => `<span style="flex:1;height:${26 + ((i * 37) % 72)}%;background:${i < 10 ? '#CCFF00' : '#D4CFC1'};border:1.2px solid #111;border-radius:2px;"></span>`).join('')}
            </div>
            <div style="display:flex;justify-content:center;gap:8px;">
              <button data-prev="1" class="btn btn-cream btn-sm" style="padding:6px 11px;font-size:0.64rem;">PREV</button>
              <button data-play="1" class="btn btn-lime btn-sm" style="padding:7px 18px;font-size:0.7rem;">${state.isPlaying ? 'PAUSE' : 'PLAY'}</button>
              <button data-next="1" class="btn btn-cream btn-sm" style="padding:6px 11px;font-size:0.64rem;">NEXT</button>
            </div>
          </div>`;

        if (isPad) {
          const lyricsCol = `
            <div class="card-ui" style="display:flex;flex-direction:column;gap:8px;">
              <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;">
                <span class="chip chip-lime" style="font-size:0.54rem;">3-LINE VOCAL SYNC</span>
                <span class="chip chip-dark" style="font-size:0.54rem;">PRE-DSP 0MS LOCK</span>
              </div>
              <div style="display:flex;flex-direction:column;gap:7px;flex:1;justify-content:center;">
                ${LYRIC_LINES.map((l, idx) => `
                  <div class="lyric-row ${idx === state.lyricLine ? 'active' : ''}" data-lyric="${idx}">
                    <div style="font-weight:800;font-size:0.84rem;">${l.orig}</div>
                    <div style="font-family:var(--font-mono);font-size:0.62rem;color:${idx === state.lyricLine ? '#67DBFF' : '#555'};">${l.pron}</div>
                    <div style="font-size:0.74rem;font-weight:700;color:${idx === state.lyricLine ? '#FFFDF8' : '#333'};">${l.tr}</div>
                  </div>
                `).join('')}
              </div>
            </div>`;
          return `<div class="inapp"><div class="split-2">${deckCol}${lyricsCol}</div></div>`;
        }
        return `<div class="inapp">${deckCol}</div>`;
      }

      case 'bounzedrop': {
        const dropLeft = `
          <div class="card-ui dark" style="border-color:var(--lime);display:flex;flex-direction:column;gap:8px;">
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <span class="chip chip-lime" style="font-size:0.54rem;">WI-FI RADAR READY</span>
              <span class="chip chip-cyan" style="font-size:0.54rem;">2 FRIENDS CATCHING</span>
            </div>
            <div style="display:flex;gap:8px;flex-wrap:wrap;">
              <div style="display:flex;align-items:center;gap:6px;background:#CCFF00;color:#111;border-radius:11px;padding:5px 9px;border:1.8px solid #fff;">
                <canvas data-bounzy="UPBEAT_PARTY_JUMP" data-stable="1" width="28" height="28" style="width:28px;height:28px;"></canvas>
                <span style="font-family:var(--font-mono);font-size:0.6rem;font-weight:800;">ALEX (S24 FE)</span>
              </div>
              <div style="display:flex;align-items:center;gap:6px;background:#23283B;color:#fff;border-radius:11px;padding:5px 9px;border:1.8px solid #67DBFF;">
                <canvas data-bounzy="DJ_SCRATCH" data-stable="1" width="28" height="28" style="width:28px;height:28px;"></canvas>
                <span style="font-family:var(--font-mono);font-size:0.6rem;font-weight:800;">MINA (PAD PRO)</span>
              </div>
            </div>
          </div>
          <div class="bounce-launcher" data-bounce-card="1">
            <div style="display:flex;align-items:center;gap:10px;">
              <img src="assets/icons/${state.activeIconId}.svg" alt="" style="width:52px;height:52px;border-radius:12px;border:2px solid #111;" />
              <div style="min-width:0;flex:1;">
                <div style="font-family:var(--font-display);font-size:0.88rem;">${tr.title}</div>
                <div style="font-family:var(--font-mono);font-size:0.58rem;font-weight:800;color:var(--ink-muted);">${tr.artist} / ${tr.spec}</div>
              </div>
            </div>
            <div style="display:flex;flex-wrap:wrap;gap:5px;">
              <span class="chip chip-lime" style="font-size:0.52rem;">ID3 / FLAC FULL TAGS</span>
              <span class="chip chip-gold" style="font-size:0.52rem;">COVER ART EMBEDDED</span>
              <span class="chip chip-pink" style="font-size:0.52rem;">SYNCED .LRC INCLUDED</span>
            </div>
            <button data-trigger-bounce="1" class="btn btn-lime btn-sm" style="width:100%;justify-content:center;">
              ${state.bouncedCount > 0 ? `BOUNCED IN 0.24S (x${state.bouncedCount})! TAP AGAIN` : 'TAP TO BOUNZE NOW (< 0.3s)'}
            </button>
          </div>`;

        const dropRight = `
          <div class="card-ui" style="background:var(--cyan);display:flex;flex-direction:column;gap:8px;">
            <span class="chip chip-dark" style="font-size:0.54rem;width:fit-content;">COMPLETE METADATA PACKAGE</span>
            <div style="font-family:var(--font-display);font-size:0.96rem;line-height:1.1;">ZERO MISSING TAGS. ZERO UNSYNCED LYRICS.</div>
            <p style="margin:0;font-size:0.74rem;font-weight:700;">BOUNZE! writes Title, Artist, Album, Year, Composer, BPM, ISRC, JPEG Cover Art, and USLT/Vorbis synced LRC straight into the MP3/FLAC in 20ms, then blasts it over local Wi-Fi or Android Share Sheet!</p>
            <div style="display:flex;gap:6px;">
              <span class="chip chip-cream" style="font-size:0.54rem;">AUDIO + .LRC</span>
              <span class="chip chip-pink" style="font-size:0.54rem;">1-FILE .BOUNZEPACK</span>
            </div>
          </div>`;

        return wrapTabletShell('bounzedrop', isPad ? `<div class="split-2">${dropLeft}${dropRight}</div>` : `${dropLeft}${dropRight}`, isPad);
      }

      case 'party': {
        const pLeft = `
          <div class="card-ui dark" style="border-color:var(--lime);display:flex;flex-direction:column;gap:9px;">
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <span class="chip chip-lime" style="font-size:0.56rem;">LIVE ROOM: BNZ-492</span>
              <span class="chip chip-pink" style="font-size:0.56rem;">3 FRIENDS SYNCED</span>
            </div>
            <div style="display:flex;align-items:center;gap:10px;">
              <canvas data-bounzy="DJ_SCRATCH" data-poke="1" width="64" height="64" style="width:64px;height:64px;cursor:pointer;"></canvas>
              <div>
                <div style="font-family:var(--font-display);font-size:0.94rem;">BOUNZE! PARTY JAM</div>
                <div style="font-family:var(--font-mono);font-size:0.58rem;color:#67DBFF;font-weight:800;">192.168.1.24:49182 / QR INVITE</div>
                <div style="font-family:var(--font-mono);font-size:0.58rem;color:#CCFF00;margin-top:3px;">REACTION: ${state.partyReaction}</div>
              </div>
            </div>
            <div style="display:flex;gap:5px;flex-wrap:wrap;">
              ${['FIRE!', 'BASS DROP!', 'SING IT!', 'BOUNZE!'].map(rx => `<button data-rx="${rx}" class="chip ${state.partyReaction === rx ? 'chip-gold' : 'chip-cream'}" style="font-size:0.54rem;cursor:pointer;">${rx}</button>`).join('')}
            </div>
          </div>`;
        const pRight = `
          <div class="card-ui" style="background:var(--gold);display:flex;flex-direction:column;gap:7px;">
            <span class="chip chip-dark" style="font-size:0.54rem;width:fit-content;">SHARED LIVE QUEUE</span>
            ${TRACKS.slice(0, 3).map((t, i) => `
              <div style="background:#FFFDF8;border:1.8px solid #111;border-radius:9px;padding:6px 9px;display:flex;justify-content:space-between;align-items:center;">
                <span style="font-weight:800;font-size:0.74rem;">0${i + 1} ${t.title}</span>
                <span style="font-family:var(--font-mono);font-size:0.54rem;font-weight:800;">SYNCED</span>
              </div>
            `).join('')}
          </div>`;
        return wrapTabletShell('party', isPad ? `<div class="split-2">${pLeft}${pRight}</div>` : `${pLeft}${pRight}`, isPad);
      }

      case 'lyrics':
        return `<div class="inapp">
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:6px;">
            <span class="chip chip-dark" style="font-size:0.56rem;">PRE-DSP CENTER-VOCAL SYNC</span>
            <button data-next-lyric="1" class="chip chip-lime" style="font-size:0.56rem;cursor:pointer;">NEXT PHRASE &rarr;</button>
          </div>
          ${LYRIC_LINES.map((l, idx) => `
            <div class="lyric-row ${idx === state.lyricLine ? 'active' : ''}" data-lyric="${idx}">
              <div style="font-weight:800;font-size:0.86rem;">${l.orig}</div>
              <div style="font-family:var(--font-mono);font-size:0.64rem;color:${idx === state.lyricLine ? '#67DBFF' : '#555'};">${l.pron}</div>
              <div style="font-size:0.76rem;font-weight:700;color:${idx === state.lyricLine ? '#FFFDF8' : '#333'};">${l.tr}</div>
            </div>
          `).join('')}
        </div>`;

      case 'detect': {
        const matched = state.detectState === 'MATCHED';
        const listening = state.detectState === 'LISTENING';
        return `<div class="inapp" style="background:#10131E;color:#FFFDF8;align-items:center;justify-content:space-between;text-align:center;">
          <span class="chip chip-lime" style="font-size:0.56rem;">LIVE ACOUSTIC SONG DETECTOR</span>
          <div data-detect-go="1" style="width:148px;height:148px;border-radius:50%;border:3px solid #CCFF00;background:radial-gradient(circle,rgba(204,255,0,0.22),transparent 70%);display:flex;align-items:center;justify-content:center;cursor:pointer;">
            <canvas data-bounzy="${matched ? 'CROWN_CHAMPION' : 'SEARCH_DETECTIVE'}" width="96" height="96" style="width:96px;height:96px;"></canvas>
          </div>
          <div>
            <div style="font-family:var(--font-display);font-size:1rem;">${matched ? 'MATCHED: MIDNIGHT ECHOES!' : listening ? 'LISTENING TO VOCALS...' : 'TAP BOUNZY TO IDENTIFY'}</div>
            <div style="font-family:var(--font-mono);font-size:0.62rem;color:#67DBFF;margin-top:4px;">${matched ? 'SOLARIS / VELVET HORIZON (99%)' : 'ACOUSTIC FINGERPRINT ENGINE'}</div>
          </div>
          <button data-detect-go="1" class="btn btn-lime btn-sm">${matched ? 'DETECT ANOTHER SONG' : listening ? 'ANALYZING...' : 'START DETECTION'}</button>
        </div>`;
      }

      case 'dsp':
        return wrapTabletShell('dsp', `
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <span class="chip chip-dark" style="font-size:0.56rem;">10-BAND PARAMETRIC EQ</span>
            <span class="chip chip-lime" style="font-size:0.56rem;">32-BIT FLOAT DSP</span>
          </div>
          <div class="card-ui dark">
            <div style="display:grid;grid-template-columns:repeat(10,1fr);gap:6px;align-items:flex-end;height:110px;">
              ${state.eqBands.map((v, i) => `
                <div style="display:flex;flex-direction:column;align-items:center;height:100%;justify-content:flex-end;gap:4px;">
                  <span style="width:min(22px,100%);height:${v}%;background:${i < 3 ? '#FF4D9E' : i < 7 ? '#CCFF00' : '#67DBFF'};border-radius:99px;border:1.5px solid #111;"></span>
                  <span style="font-family:var(--font-mono);font-size:0.5rem;color:#CBD5E1;">${['31','62','125','250','500','1K','2K','4K','8K','16K'][i]}</span>
                </div>
              `).join('')}
            </div>
          </div>
          <div class="card-ui" style="background:var(--soft-pink);display:flex;flex-direction:column;gap:6px;">
            <div style="display:flex;justify-content:space-between;font-family:var(--font-mono);font-size:0.64rem;font-weight:800;">
              <span>STUDIO KARAOKE VOCAL REMOVER</span>
              <span data-k-label="1">${state.karaokePct}%</span>
            </div>
            <input data-k-slider="1" type="range" min="0" max="100" value="${state.karaokePct}" style="width:100%;accent-color:#111;" />
          </div>
        `, isPad);

      case 'widgets': {
        const w = HOME_WIDGETS.find(x => x.id === state.activeWidgetId) || HOME_WIDGETS[4];
        return `<div class="inapp" style="background:linear-gradient(155deg,#1A1F35,#2B1A40);color:#FFFDF8;justify-content:space-between;">
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <span class="chip chip-lime" style="font-size:0.54rem;">${isPad ? 'REDMI PAD PRO LAUNCHER' : 'GALAXY S24 FE LAUNCHER'}</span>
            <span class="chip chip-cream" style="font-size:0.54rem;">${w.title.toUpperCase()}</span>
          </div>
          <div style="background:${w.bg};color:${w.dark ? '#FFFDF8' : '#111'};border:2.4px solid #111;border-radius:16px;padding:11px;display:flex;flex-direction:column;gap:8px;box-shadow:4px 4px 0 #111;">
            ${renderWidgetVisualArt(w)}
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <span style="font-family:var(--font-display);font-size:0.78rem;">${tr.title}</span>
              <div style="display:flex;gap:5px;">
                <button data-prev="1" class="btn btn-cream" style="padding:3px 7px;font-size:0.56rem;box-shadow:none;">PREV</button>
                <button data-play="1" class="btn btn-lime" style="padding:3px 9px;font-size:0.56rem;box-shadow:none;">${state.isPlaying ? 'PAUSE' : 'PLAY'}</button>
                <button data-next="1" class="btn btn-cream" style="padding:3px 7px;font-size:0.56rem;box-shadow:none;">NEXT</button>
              </div>
            </div>
          </div>
          <div style="display:grid;grid-template-columns:repeat(4,1fr);gap:8px;background:rgba(255,255,255,0.12);border-radius:14px;padding:8px;">
            ${[state.activeIconId, 'pink_pop', 'obsidian', 'poster_gold'].map((icId, idx) => `
              <button data-pick-icon="${icId}" style="background:none;border:none;color:#fff;display:flex;flex-direction:column;align-items:center;gap:4px;">
                <img src="assets/icons/${icId}.svg" alt="" style="width:42px;height:42px;border-radius:11px;border:2px solid #111;" />
                <span style="font-family:var(--font-mono);font-size:0.5rem;font-weight:800;">${idx === 0 ? 'BOUNZE!' : icId.toUpperCase()}</span>
              </button>
            `).join('')}
          </div>
        </div>`;
      }

      case 'search':
        return wrapTabletShell('search', `
          <div class="card-ui" style="background:var(--lime);display:flex;align-items:center;gap:10px;">
            <canvas data-bounzy="SEARCH_DETECTIVE" data-stable="1" width="46" height="46" style="width:46px;height:46px;flex-shrink:0;"></canvas>
            <div style="flex:1;min-width:0;">
              <div style="font-family:var(--font-display);font-size:0.86rem;">SEARCH LOCAL + YOUTUBE</div>
              <div style="font-family:var(--font-mono);font-size:0.6rem;font-weight:800;">"Midnight Echoes Live Version"</div>
            </div>
            <span class="chip chip-dark" style="font-size:0.52rem;">VERSION GUARD</span>
          </div>
          <div class="card-ui" style="background:var(--cyan);display:flex;justify-content:space-between;align-items:center;">
            <div>
              <div style="font-family:var(--font-display);font-size:0.88rem;">Midnight Echoes (Live)</div>
              <div style="font-family:var(--font-mono);font-size:0.58rem;font-weight:800;">EXACT LIVE VERSION MATCH / 256K OPUS</div>
            </div>
            <button data-jump="nowplaying" class="btn btn-lime btn-sm" style="padding:6px 11px;font-size:0.62rem;">PLAY</button>
          </div>
        `, isPad);

      default:
        return wrapTabletShell('library', `
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <div>
              <div style="font-family:var(--font-display);font-size:1.02rem;">MY SOUND VAULT</div>
              <div style="font-family:var(--font-mono);font-size:0.6rem;font-weight:800;color:var(--ink-muted);">482 LOCAL TRACKS / 68% HI-RES FLAC</div>
            </div>
            <button data-jump="bounzedrop" class="chip chip-lime" style="font-size:0.56rem;cursor:pointer;">BOUNZE! IT</button>
          </div>
          <div style="display:grid;grid-template-columns:repeat(${isPad ? 4 : 2},1fr);gap:8px;">
            ${[
              ['Velvet Horizon', 'FLAC 24-bit', '#CCFF00'],
              ['Neon Ballads', 'ALAC Lossless', '#FF9DE2'],
              ['Yerevan Nights', 'WAV 96kHz', '#67DBFF'],
              ['Midnight Vinyl', 'FLAC Studio', '#FFD84D']
            ].map(([t, s, c]) => `
              <div class="card-ui" style="background:${c};padding:8px;cursor:pointer;" data-jump="nowplaying">
                <div style="aspect-ratio:1;border-radius:8px;border:1.8px solid #111;background:#111;color:${c};display:flex;align-items:center;justify-content:center;font-family:var(--font-display);font-size:0.84rem;margin-bottom:6px;">HI-RES</div>
                <div style="font-weight:800;font-size:0.74rem;">${t}</div>
                <div style="font-family:var(--font-mono);font-size:0.56rem;font-weight:800;">${s}</div>
              </div>
            `).join('')}
          </div>
        `, isPad);
    }
  }

  function hydrateContainer(root) {
    if (!root) return;
    root.querySelectorAll('canvas[data-bounzy]').forEach(c => {
      window.BounzyEngine.attach(c, { mood: c.dataset.bounzy, stableBody: c.dataset.stable === '1' });
      if (c.dataset.poke === '1') {
        c.addEventListener('click', e => {
          window.BounzyEngine.poke(c);
          burstConfetti(e.clientX, e.clientY, 16);
        });
      }
    });
    root.querySelectorAll('[data-jump]').forEach(el => el.addEventListener('click', () => selectScreen(el.dataset.jump)));
    root.querySelectorAll('[data-stage]').forEach(el => el.addEventListener('click', () => {
      state.activeStageId = el.dataset.stage;
      renderAllDevices();
      renderStageGrid30();
    }));
    root.querySelectorAll('[data-vinyl-color]').forEach(el => el.addEventListener('click', () => {
      state.vinylColor = !state.vinylColor;
      renderAllDevices();
    }));
    root.querySelectorAll('[data-play]').forEach(el => el.addEventListener('click', () => {
      state.isPlaying = !state.isPlaying;
      renderAllDevices();
    }));
    root.querySelectorAll('[data-prev]').forEach(el => el.addEventListener('click', () => {
      state.trackIdx = (state.trackIdx - 1 + TRACKS.length) % TRACKS.length;
      renderAllDevices();
    }));
    root.querySelectorAll('[data-next]').forEach(el => el.addEventListener('click', () => {
      state.trackIdx = (state.trackIdx + 1) % TRACKS.length;
      renderAllDevices();
    }));
    root.querySelectorAll('[data-lyric]').forEach(el => el.addEventListener('click', () => {
      state.lyricLine = Number(el.dataset.lyric) || 0;
      renderAllDevices();
    }));
    root.querySelectorAll('[data-next-lyric]').forEach(el => el.addEventListener('click', () => {
      state.lyricLine = (state.lyricLine + 1) % LYRIC_LINES.length;
      renderAllDevices();
    }));
    root.querySelectorAll('[data-rx]').forEach(el => el.addEventListener('click', e => {
      state.partyReaction = el.dataset.rx;
      burstConfetti(e.clientX, e.clientY, 14);
      renderAllDevices();
    }));
    root.querySelectorAll('[data-pick-icon]').forEach(el => el.addEventListener('click', e => {
      applyAppIcon(el.dataset.pickIcon);
      burstConfetti(e.clientX, e.clientY, 14);
    }));
    root.querySelectorAll('[data-trigger-bounce]').forEach(el => el.addEventListener('click', e => {
      const card = root.querySelector('[data-bounce-card]');
      if (card) card.classList.add('launched');
      burstConfetti(e.clientX, e.clientY, 26);
      setTimeout(() => {
        state.bouncedCount++;
        renderAllDevices();
      }, 360);
    }));
    root.querySelectorAll('[data-detect-go]').forEach(el => el.addEventListener('click', () => {
      state.detectState = 'LISTENING';
      renderAllDevices();
      setTimeout(() => {
        if (state.screen === 'detect') {
          state.detectState = 'MATCHED';
          renderAllDevices();
        }
      }, 1300);
    }));
    const kSlider = root.querySelector('[data-k-slider]');
    const kLbl = root.querySelector('[data-k-label]');
    if (kSlider) {
      kSlider.addEventListener('input', () => {
        state.karaokePct = Number(kSlider.value);
        if (kLbl) kLbl.textContent = `${state.karaokePct}%`;
      });
    }
  }

  function renderAllDevices() {
    // 1. Live Galaxy S24 FE in the Hero
    const heroScreen = document.getElementById('heroPhoneScreen');
    if (heroScreen) {
      heroScreen.innerHTML = buildScreenHtml('nowplaying', false);
      hydrateContainer(heroScreen);
    }

    // 2. Full Hardware Lab (Redmi Pad Pro / Galaxy S24 FE / Dual)
    const arena = document.getElementById('hwArena');
    const uPad = document.getElementById('unitPad');
    const uPhone = document.getElementById('unitPhone');
    const vpPad = document.getElementById('vpPad');
    const vpPhone = document.getElementById('vpPhone');
    const cap = document.getElementById('simCaption');
    if (cap) cap.textContent = CAPTIONS[state.screen] || '';

    const showPad = state.hw === 'redmipad' || state.hw === 'dual';
    const showPhone = state.hw === 's24fe' || state.hw === 'dual';
    if (arena) arena.classList.toggle('dual', state.hw === 'dual');
    if (uPad) uPad.hidden = !showPad;
    if (uPhone) uPhone.hidden = !showPhone;

    if (showPad && vpPad) {
      vpPad.innerHTML = buildScreenHtml(state.screen, true);
      hydrateContainer(vpPad);
    }
    if (showPhone && vpPhone) {
      vpPhone.innerHTML = buildScreenHtml(state.screen, false);
      hydrateContainer(vpPhone);
    }
  }

  function selectScreen(screenId) {
    state.screen = screenId;
    document.querySelectorAll('#screenNav .sp-btn').forEach(b => b.classList.toggle('active', b.dataset.screen === screenId));
    renderAllDevices();
  }

  // ==================== HERO BOUNZY & GALLERIES ====================
  const heroCanvas = document.getElementById('heroBounzyCanvas');
  const heroMoodTag = document.getElementById('heroMoodTag');
  const heroSpeech = document.getElementById('heroSpeech');
  const heroMoodBar = document.getElementById('heroMoodBar');
  const heroMoods = ['WINK_GUIDE', 'DANCING_GROOVE', 'DJ_SCRATCH', 'DRUMMER_BEAT', 'SINGING_KARAOKE', 'EMOTIONAL_TEARS', 'ANGRY_STOMP', 'BREAKDANCE_SPIN', 'CROWN_CHAMPION', 'SHADES_COOL'];
  let heroMoodIdx = 0;

  if (heroCanvas) window.BounzyEngine.attach(heroCanvas, { mood: 'WINK_GUIDE' });
  function setHeroMood(mk) {
    const spec = window.BounzyEngine.MOODS[mk] || window.BounzyEngine.MOODS.WINK_GUIDE;
    if (heroCanvas) {
      window.BounzyEngine.update(heroCanvas, { mood: mk });
      window.BounzyEngine.poke(heroCanvas);
    }
    if (heroMoodTag) heroMoodTag.textContent = spec.label;
    if (heroSpeech) {
      heroSpeech.textContent = spec.quip;
      heroSpeech.style.transform = 'scale(1.1) rotate(-3deg)';
      setTimeout(() => { heroSpeech.style.transform = 'scale(1) rotate(0deg)'; }, 180);
    }
    if (heroMoodBar) {
      heroMoodBar.querySelectorAll('.mood-btn').forEach(b => b.classList.toggle('active', b.dataset.mood === mk));
    }
  }

  if (heroMoodBar) {
    heroMoodBar.innerHTML = heroMoods.map((k, i) => `<button class="mood-btn ${i === 0 ? 'active' : ''}" data-mood="${k}">${window.BounzyEngine.MOODS[k].label}</button>`).join('');
    heroMoodBar.querySelectorAll('.mood-btn').forEach(btn => btn.addEventListener('click', e => {
      e.stopPropagation();
      setHeroMood(btn.dataset.mood);
      burstConfetti(e.clientX, e.clientY, 12);
    }));
  }
  document.getElementById('heroMascotArena')?.addEventListener('click', e => {
    heroMoodIdx = (heroMoodIdx + 1) % heroMoods.length;
    setHeroMood(heroMoods[heroMoodIdx]);
    burstConfetti(e.clientX, e.clientY, 20);
  });

  document.querySelectorAll('.jam-canvas').forEach(c => window.BounzyEngine.attach(c, { mood: c.dataset.mood || 'DANCING_GROOVE' }));
  document.querySelectorAll('.jam-card').forEach(card => card.addEventListener('click', e => {
    const c = card.querySelector('canvas');
    if (c) window.BounzyEngine.poke(c);
    setHeroMood(card.dataset.jamMood);
    burstConfetti(e.clientX, e.clientY, 16);
  }));

  const replayPackBounzy = document.getElementById('replayPackBounzy');
  const replayCardBounzy = document.getElementById('replayCardBounzy');
  if (replayPackBounzy) window.BounzyEngine.attach(replayPackBounzy, { mood: 'CROWN_CHAMPION' });
  if (replayCardBounzy) window.BounzyEngine.attach(replayCardBounzy, { mood: 'DANCING_GROOVE' });

  const cornerCanvas = document.getElementById('cornerBounzyCanvas');
  const cornerText = document.getElementById('cornerBounzyText');
  const cornerMoods = ['WINK_GUIDE', 'DJ_SCRATCH', 'DRUMMER_BEAT', 'HEART_EYES_LOVE', 'CROWN_CHAMPION', 'SLEEPY_ZZZ'];
  let cornerIdx = 0;
  if (cornerCanvas) window.BounzyEngine.attach(cornerCanvas, { mood: 'WINK_GUIDE' });
  document.getElementById('cornerBounzyBtn')?.addEventListener('click', e => {
    cornerIdx = (cornerIdx + 1) % cornerMoods.length;
    const mk = cornerMoods[cornerIdx];
    window.BounzyEngine.update(cornerCanvas, { mood: mk });
    window.BounzyEngine.poke(cornerCanvas);
    if (cornerText) cornerText.textContent = window.BounzyEngine.MOODS[mk].quip;
    burstConfetti(e.clientX, e.clientY, 14);
  });

  function applyAppIcon(iconId) {
    const spec = APP_ICONS.find(i => i.id === iconId) || APP_ICONS[0];
    state.activeIconId = spec.id;
    const src = `assets/icons/${spec.id}.svg`;
    ['navAppIcon', 'simTopIcon', 'dlAppIcon', 'creatorAppIcon', 'footerAppIcon'].forEach(id => {
      const el = document.getElementById(id);
      if (el) el.src = src;
    });
    const fav = document.getElementById('dynamicFavicon');
    if (fav) fav.href = src;
    renderIconGrid16();
    renderWidgetGrid36();
    renderAllDevices();
  }

  function renderIconGrid16() {
    const grid = document.getElementById('iconGrid16');
    if (!grid) return;
    grid.innerHTML = APP_ICONS.map(ic => `
      <button class="icon-tile ${state.activeIconId === ic.id ? 'active' : ''}" data-ic="${ic.id}">
        <img src="assets/icons/${ic.id}.svg" alt="${ic.name} XML Icon" />
        <span>${ic.name}</span>
      </button>
    `).join('');
    grid.querySelectorAll('[data-ic]').forEach(btn => btn.addEventListener('click', e => {
      applyAppIcon(btn.dataset.ic);
      burstConfetti(e.clientX, e.clientY, 14);
    }));
  }

  function renderStageGrid30() {
    const grid = document.getElementById('stageGrid30');
    if (!grid) return;
    const list = state.stageFilter === 'ALL' ? STAGE_STYLES : STAGE_STYLES.filter(s => s.cat === state.stageFilter);
    grid.innerHTML = list.map(st => `
      <div class="stage-tile ${state.activeStageId === st.id ? 'active' : ''}" data-open-stage="${st.id}">
        ${renderStageVisual(st.id, true)}
        <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;">
          <div style="min-width:0;">
            <div style="font-family:var(--font-display);font-size:0.82rem;line-height:1.1;">${st.name}</div>
            <div style="font-family:var(--font-mono);font-size:0.56rem;font-weight:800;color:var(--ink-muted);">${st.sub}</div>
          </div>
          <span class="chip chip-dark" style="font-size:0.5rem;padding:2px 6px;">TRY</span>
        </div>
      </div>
    `).join('');
    grid.querySelectorAll('[data-open-stage]').forEach(card => card.addEventListener('click', () => {
      state.activeStageId = card.dataset.openStage;
      selectScreen('nowplaying');
      renderStageGrid30();
      document.getElementById('hardware-lab')?.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }));
  }

  function renderWidgetGrid36() {
    const grid = document.getElementById('widgetGrid36');
    if (!grid) return;
    const list = state.widgetFilter === 'ALL' ? HOME_WIDGETS : HOME_WIDGETS.filter(w => w.cat === state.widgetFilter);
    grid.innerHTML = list.map(w => `
      <div class="wid-tile" style="background:${w.bg};color:${w.dark ? '#FFFDF8' : '#111'};" data-pin-w="${w.id}">
        <div style="display:flex;justify-content:space-between;align-items:center;">
          <span class="chip chip-dark" style="font-size:0.52rem;padding:2px 6px;">${w.cat}</span>
          <span class="chip chip-cream" style="font-size:0.52rem;padding:2px 6px;">${w.size}</span>
        </div>
        ${renderWidgetVisualArt(w)}
        <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;">
          <div>
            <div style="font-family:var(--font-display);font-size:0.84rem;line-height:1.1;">${w.title}</div>
            <div style="font-size:0.7rem;font-weight:700;opacity:0.82;">${w.sub}</div>
          </div>
          <span class="chip chip-dark" style="font-size:0.52rem;padding:2px 7px;">PIN</span>
        </div>
      </div>
    `).join('');
    grid.querySelectorAll('canvas[data-bounzy]').forEach(c => window.BounzyEngine.attach(c, { mood: c.dataset.bounzy, stableBody: true }));
    grid.querySelectorAll('[data-pin-w]').forEach(card => card.addEventListener('click', () => {
      state.activeWidgetId = card.dataset.pinW;
      selectScreen('widgets');
      document.getElementById('hardware-lab')?.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }));
  }

  // ==================== WIRE LAB CONTROLS & REPLAY PACK ====================
  document.querySelectorAll('#screenNav .sp-btn').forEach(b => b.addEventListener('click', () => selectScreen(b.dataset.screen)));
  document.querySelectorAll('.hw-tab').forEach(b => b.addEventListener('click', () => {
    state.hw = b.dataset.hw;
    document.querySelectorAll('.hw-tab').forEach(x => x.classList.toggle('active', x === b));
    renderAllDevices();
  }));
  document.querySelectorAll('#stageFilters .f-btn').forEach(b => b.addEventListener('click', () => {
    state.stageFilter = b.dataset.stageCat;
    document.querySelectorAll('#stageFilters .f-btn').forEach(x => x.classList.toggle('active', x === b));
    renderStageGrid30();
  }));
  document.querySelectorAll('#widgetFilters .f-btn').forEach(b => b.addEventListener('click', () => {
    state.widgetFilter = b.dataset.wCat;
    document.querySelectorAll('#widgetFilters .f-btn').forEach(x => x.classList.toggle('active', x === b));
    renderWidgetGrid36();
  }));

  const packEl = document.getElementById('ptcgpPack');
  let dragStart = null;
  function ripPack(cx, cy) {
    if (!packEl || packEl.classList.contains('ripped')) return;
    packEl.classList.add('ripped');
    const r = packEl.getBoundingClientRect();
    burstConfetti(cx || (r.left + r.width / 2), cy || (r.top + 60), 28);
  }
  packEl?.addEventListener('click', e => ripPack(e.clientX, e.clientY));
  packEl?.addEventListener('pointerdown', e => { dragStart = e.clientX; });
  packEl?.addEventListener('pointermove', e => {
    if (dragStart !== null && e.clientX - dragStart > 42) { dragStart = null; ripPack(e.clientX, e.clientY); }
  });
  packEl?.addEventListener('pointerup', () => { dragStart = null; });
  document.getElementById('btnResetPack')?.addEventListener('click', () => packEl?.classList.remove('ripped'));

  setInterval(() => {
    if (state.isPlaying && (state.screen === 'lyrics' || (state.screen === 'nowplaying' && state.hw !== 's24fe'))) {
      state.lyricLine = (state.lyricLine + 1) % LYRIC_LINES.length;
      renderAllDevices();
    }
  }, 3400);

  // Boot everything cleanly!
  renderIconGrid16();
  renderStageGrid30();
  renderWidgetGrid36();
  renderAllDevices();
  loadLatestApk();
})();
