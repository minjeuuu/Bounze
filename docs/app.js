/* ==========================================================================
   BOUNZE! COMPLETE INTERACTIVE APP SHOWCASE ENGINE
   - Zero emojis, zero em dashes
   - All 16 real XML adaptive app icons (interactive live switcher)
   - All 30 real Now Playing stage styles (live renders inside S24 FE / Redmi Pad Pro)
   - All 36 real Glance Home Screen widgets (working transport buttons)
   - Live Song Detector Radar, Tri-Line Vocal Sync, 10-Band DSP, PTCGP Replay Pack
   - Auto-Latest GitHub Release APK fetcher
   ========================================================================== */

(() => {
  const REPO = 'minjeuuu/Bounze';
  const FALLBACK_RELEASES = `https://github.com/${REPO}/releases/latest`;

  // ==================== EXACT DATA FROM BOUNZE! CODEBASE ====================
  const APP_ICONS = [
    { id: 'acid_wink', name: 'Acid Wink', bg: '#CCFF00' },
    { id: 'pink_pop', name: 'Pink Pop', bg: '#FF9DE2' },
    { id: 'cyan_wave', name: 'Cyan Wave', bg: '#7CD4FF' },
    { id: 'obsidian', name: 'Obsidian', bg: '#151720' },
    { id: 'poster_gold', name: 'Poster Gold', bg: '#FFD84D' },
    { id: 'matcha', name: 'Matcha', bg: '#B7F0B1' },
    { id: 'lavender', name: 'Lavender', bg: '#C7B8FF' },
    { id: 'coral', name: 'Coral', bg: '#FF785A' },
    { id: 'vinyl', name: 'Vinyl', bg: '#111111' },
    { id: 'cyber', name: 'Cyber', bg: '#0B1410' },
    { id: 'chrome', name: 'Chrome', bg: '#E5ECF6' },
    { id: 'cherry', name: 'Cherry', bg: '#FF4D6D' },
    { id: 'studio', name: 'Studio', bg: '#1F2433' },
    { id: 'radio', name: 'Radio', bg: '#FF9F68' },
    { id: 'volt', name: 'Volt', bg: '#111111' },
    { id: 'note', name: 'Note', bg: '#FFFBF0' }
  ];

  // Exact 30 Stage Styles from PlayerTabScreen.kt
  const STAGE_STYLES = [
    { id: 'vinyl', name: 'Vinyl Turntable', sub: '180G BLACK + COLOR', cat: 'HARDWARE', accent: '#FF9DE2' },
    { id: 'cover', name: 'Brutal Cover', sub: 'SQUARE ART', cat: 'CORE', accent: '#CCFF00' },
    { id: 'ipod', name: 'iPod Classic', sub: 'CLICK WHEEL LCD', cat: 'HARDWARE', accent: '#A8F5D4' },
    { id: 'cassette', name: 'Cassette Deck', sub: 'J-CARD + DUAL REEL', cat: 'HARDWARE', accent: '#FFB58A' },
    { id: 'cd', name: 'CD Discman', sub: 'ART PRINT CD', cat: 'HARDWARE', accent: '#C7B8FF' },
    { id: 'minidisc', name: 'Hi-Res MiniDisc', sub: 'OPTICAL MD', cat: 'HARDWARE', accent: '#8BE5C9' },
    { id: 'coverflow', name: 'Vinyl Coverflow', sub: '3D SLEEVE STACK', cat: 'CORE', accent: '#93C5FD' },
    { id: 'clear_walkman', name: 'Clear Walkman', sub: 'MEGA BASS TAPE', cat: 'HARDWARE', accent: '#7CD4FF' },
    { id: 'handheld_dmg', name: 'Handheld LCD', sub: '8-BIT OLIVE LCD', cat: 'HARDWARE', accent: '#9BBC0F' },
    { id: 'reel', name: 'Reel-to-Reel', sub: 'DUAL STUDIO TAPE', cat: 'HARDWARE', accent: '#7CD4FF' },
    { id: 'boombox', name: '80s Boombox', sub: 'TWIN WOOFERS', cat: 'HARDWARE', accent: '#FF85C8' },
    { id: 'retro_radio', name: 'Retro FM Radio', sub: 'ANALOG DIAL', cat: 'HARDWARE', accent: '#FF9F68' },
    { id: 'vu_console', name: 'VU Console', sub: 'DUAL NEEDLES', cat: 'HARDWARE', accent: '#FFD84D' },
    { id: 'drum', name: 'MPC Drum Pad', sub: '16 LIVE PADS', cat: 'HARDWARE', accent: '#C7B8FF' },
    { id: 'dual_dj', name: 'Dual DJ Deck', sub: 'SYNC + CROSSFADER', cat: 'HARDWARE', accent: '#7CD4FF' },
    { id: 'crt', name: 'CRT Monitor', sub: 'PHOSPHOR WAVE', cat: 'HARDWARE', accent: '#4BE3B0' },
    { id: 'neon_jukebox', name: 'Neon Jukebox', sub: '45 RPM ARCH', cat: 'HARDWARE', accent: '#FF4D8D' },
    { id: 'y2k', name: 'Y2K Desktop', sub: 'RETRO POPUP', cat: 'HARDWARE', accent: '#D8B4FE' },
    { id: 'swiss_poster', name: 'Swiss Poster', sub: 'TYPE + DISC', cat: 'CORE', accent: '#CCFF00' },
    { id: 'bauhaus_grid', name: 'Bauhaus Grid', sub: 'CONSTRUCTIVIST', cat: 'CORE', accent: '#7CD4FF' },
    { id: 'riso_print', name: 'Riso Halftone', sub: '2-INK ZINE', cat: 'CORE', accent: '#FF9DE2' },
    { id: 'zine_poster', name: 'Zine Poster', sub: 'RISOGRAPH PRINT', cat: 'CORE', accent: '#FFD84D' },
    { id: 'poster', name: 'Editorial Poster', sub: 'ZINE PRINT', cat: 'CORE', accent: '#FDA4AF' },
    { id: 'book', name: 'Photobook', sub: 'SPREAD VIEW', cat: 'CORE', accent: '#FDE68A' },
    { id: 'vis', name: 'Canvas Visualizer', sub: '24 AUDIO FX', cat: 'VIS', accent: '#CCFF00' },
    { id: 'retro_d3', name: 'Retro D3', sub: 'LIVE SPECTRUM', cat: 'VIS', accent: '#FFD84D' },
    { id: 'dot_scope', name: 'Dot-Matrix Scope', sub: 'LED RACK', cat: 'VIS', accent: '#7CD4FF' },
    { id: 'holo_card', name: 'Holo Photocard', sub: '3D FLIPPABLE', cat: 'ART', accent: '#FF9DE2' },
    { id: 'polaroid', name: 'Polaroid', sub: '3D SNAPSHOT', cat: 'ART', accent: '#FFD84D' },
    { id: 'cartoon', name: 'Neo-Brutal Art', sub: '30 BOARDS', cat: 'ART', accent: '#CCFF00' }
  ];

  const DEMO_TRACKS = [
    { title: 'Midnight Echoes (Master)', artist: 'Solaris', album: 'Velvet Horizon', spec: 'FLAC 24-BIT / 96KHZ' },
    { title: 'Paper Stars (Live)', artist: 'Solaris', album: 'Velvet Horizon', spec: 'WAV 24-BIT / 48KHZ' },
    { title: 'Neon Boulevard', artist: 'Kairo', album: 'Yerevan Nights', spec: 'FLAC 24-BIT / 192KHZ' },
    { title: 'Afterglow Finale', artist: 'Solaris', album: 'Velvet Horizon', spec: 'ALAC LOSSLESS' }
  ];

  // Exact 36 Home Screen Widgets from ThemeAndWidgetStudioScreen.kt
  const HOME_WIDGETS = [
    { id: 'NOW_PLAYING', title: 'Cream Pill Deck', sub: 'Lilac neo-brutal card + shadow', size: '4x2', cat: 'PLAYERS', bg: '#CBB6FF' },
    { id: 'STUDIO_DECK_PRO', title: 'Studio Deck Pro', sub: 'Cover + progress rail + transport', size: '4x2', cat: 'PLAYERS', bg: '#CCFF00' },
    { id: 'IPOD_CLASSIC', title: 'iPod Classic', sub: 'Aluminum 3x4 LCD + Click Wheel', size: '3x4', cat: 'RETRO', bg: '#DCEBF7' },
    { id: 'IPOD_MEDIUM', title: 'iPod Classic Wide', sub: 'Horizontal LCD + Click Wheel', size: '4x2', cat: 'RETRO', bg: '#E7E2F7' },
    { id: 'VINYL_RECORD', title: 'Turntable Vinyl', sub: 'Glossy 33 RPM disc + tonearm', size: '4x2', cat: 'RETRO', bg: '#FFB5A7' },
    { id: 'COMPACT_VINYL', title: 'Square Vinyl Mini', sub: 'Compact pocket vinyl sleeve', size: '2x2', cat: 'RETRO', bg: '#FFD6EC' },
    { id: 'CASSETTE_TAPE', title: 'Cassette J-Card', sub: 'Dual spool tape shell + label', size: '4x2', cat: 'RETRO', bg: '#FFB58A' },
    { id: 'CD_JEWEL_CASE', title: 'CD Jewel Discman', sub: 'Jewel case + spinning disc', size: '4x2', cat: 'RETRO', bg: '#C7B8FF' },
    { id: 'WALKMAN_DECK', title: 'Retro Walkman TPS', sub: 'Cobalt tape window + reels', size: '4x2', cat: 'RETRO', bg: '#7CD4FF' },
    { id: 'MINIDISC_DECK', title: 'Hi-Res MiniDisc', sub: 'Optical MD shutter + ATRAC', size: '4x2', cat: 'RETRO', bg: '#5EEAD4' },
    { id: 'HANDHELD_DMG', title: 'Handheld 8-Bit LCD', sub: 'Dot-matrix olive LCD + LED', size: '4x2', cat: 'RETRO', bg: '#9BBC0F' },
    { id: 'REEL_TO_REEL', title: 'Reel-to-Reel Tape', sub: 'Dual spinning aluminum reels', size: '4x2', cat: 'RETRO', bg: '#7CD4FF' },
    { id: 'BOOMBOX_80S', title: '80s Stereo Boombox', sub: 'Twin bass woofers + lime cones', size: '4x2', cat: 'RETRO', bg: '#FF85C8' },
    { id: 'RETRO_FM_RADIO', title: 'Retro FM Radio', sub: 'Walnut cabinet + glowing dial', size: '4x2', cat: 'RETRO', bg: '#FF9F68' },
    { id: 'VU_CONSOLE', title: 'Analog VU Console', sub: 'Twin backlit studio VU needles', size: '4x2', cat: 'RETRO', bg: '#FFD84D' },
    { id: 'MPC_DRUM_PAD', title: 'MPC Drum Pad', sub: '8 lit rubber pads + LCD', size: '4x2', cat: 'RETRO', bg: '#C7B8FF' },
    { id: 'DUAL_DJ_DECK', title: 'Dual DJ Deck', sub: 'Twin turntables + crossfader', size: '4x2', cat: 'RETRO', bg: '#7CD4FF' },
    { id: 'CRT_MONITOR', title: 'CRT Phosphor Scope', sub: 'Glowing green phosphor wave', size: '4x2', cat: 'RETRO', bg: '#4BE3B0' },
    { id: 'NEON_JUKEBOX', title: 'Neon Jukebox', sub: '45 RPM neon arch + circular art', size: '4x2', cat: 'RETRO', bg: '#FF4D8D' },
    { id: 'SWISS_POSTER', title: 'Swiss Poster Deck', sub: 'Editorial Neo-Brutal layout', size: '4x2', cat: 'PLAYERS', bg: '#CCFF00' },
    { id: 'BAUHAUS_GRID', title: 'Bauhaus Kinetic Grid', sub: 'Constructivist color blocks', size: '4x2', cat: 'PLAYERS', bg: '#7CD4FF' },
    { id: 'RISO_PRINT', title: 'Riso Halftone Zine', sub: '2-ink off-register screenprint', size: '4x2', cat: 'PLAYERS', bg: '#FF9DE2' },
    { id: 'COVERFLOW_3D', title: 'Vinyl Coverflow 3D', sub: 'Layered sleeves + peeking LP', size: '4x2', cat: 'PLAYERS', bg: '#93C5FD' },
    { id: 'POLAROID_CARD', title: 'Polaroid Snapshot', sub: 'Classic instant print square', size: '2x2', cat: 'PLAYERS', bg: '#FCFBF7' },
    { id: 'PHOTOCARD_HOLO', title: 'Holo Photocard', sub: 'Iridescent foil collectible', size: '2x2', cat: 'PLAYERS', bg: '#FF9DE2' },
    { id: 'BOUNZY_MASCOT', title: 'Bounzy Mascot Deck', sub: 'Live official Bounzy + controls', size: '4x2', cat: 'PLAYERS', bg: '#CCFF00' },
    { id: 'FROSTED_PILL', title: 'Frosted Glass Pill', sub: 'Translucent dark studio pill', size: '4x2', cat: 'PLAYERS', bg: '#7CD4FF' },
    { id: 'SPECTRUM_BARS', title: 'Live Spectrum Dock', sub: '12-bar EQ + codec readout', size: '4x2', cat: 'PLAYERS', bg: '#7CD4FF' },
    { id: 'Y2K_WINDOW', title: 'Y2K Pop-Up Window', sub: 'Lilac window chrome + pink bar', size: '4x2', cat: 'PLAYERS', bg: '#CBAEE9' },
    { id: 'TECH_TELEMETRY', title: 'Sector Tech HUD', sub: 'Obsidian telemetry + lime', size: '4x2', cat: 'PLAYERS', bg: '#D6FF33' },
    { id: 'CANDY_BENTO', title: 'Acid Lime Bento', sub: 'Split lavender + acid lime', size: '4x2', cat: 'PLAYERS', bg: '#CCFF00' },
    { id: 'LIVE_LYRICS', title: 'Live Synced Lyrics', sub: 'Real-time highlighted lyric card', size: '4x2', cat: 'LYRICS', bg: '#FFE14D' },
    { id: 'KARAOKE_STAGE', title: 'Karaoke Lyric Stage', sub: 'Dual spotlight karaoke deck', size: '4x2', cat: 'LYRICS', bg: '#FF9DE2' },
    { id: 'LYRIC_POSTER', title: 'Zine Lyric Poster', sub: 'Bold quote stamp + artist', size: '4x2', cat: 'LYRICS', bg: '#FF9DE2' },
    { id: 'COMPANION_TIMER', title: 'Study Focus Timer', sub: 'Precision clock + quick toggle', size: '4x2', cat: 'UTILITY', bg: '#8BE28B' },
    { id: 'MINI_BOOKSHELF', title: 'Album Bookshelf', sub: '4 numbered spines quick-play', size: '4x2', cat: 'UTILITY', bg: '#FFB86C' }
  ];

  const LYRIC_LINES = [
    { orig: 'Երբ գիշերը գալիս է մեղմ ու լուռ', pron: 'Yerb gishery galis e meghm u lur', tr: 'When the night arrives soft and quiet' },
    { orig: 'Լսում եմ քո ձայնը երազներիս մեջ', pron: 'Lsum em ko dzayny yerazneris mej', tr: 'I hear your voice inside my dreams' },
    { orig: 'Ամեն նոտա փայլում է աստղի պես', pron: 'Amen nota paylum e astghi pes', tr: 'Every single note shines just like a star' },
    { orig: 'Ու սիրտս պարում է ռիթմի տակ', pron: 'U sirts parum e ritmi tak', tr: 'And my heart moves softly to the rhythm' }
  ];

  const state = {
    hw: 's24fe', // 's24fe' | 'redmipad' | 'dual'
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
    detectState: 'IDLE', // 'IDLE' | 'LISTENING' | 'MATCHED'
    partyReaction: 'BASS DROP!',
    eqBands: [76, 84, 62, 54, 48, 58, 72, 80, 68, 74]
  };

  // ==================== CONFETTI & AUTO-LATEST APK ====================
  function burstConfetti(x, y, count = 20) {
    const colors = ['#CCFF00', '#FF4D9E', '#7CD4FF', '#FFD84D', '#C7B8FF', '#FFFDF5'];
    for (let i = 0; i < count; i++) {
      const el = document.createElement('div');
      el.className = 'confetti-bit';
      const a = (Math.PI * 2 * i) / count + (Math.random() - 0.5) * 0.4;
      const d = 60 + Math.random() * 130;
      el.style.left = `${x}px`;
      el.style.top = `${y}px`;
      el.style.background = colors[i % colors.length];
      el.style.borderRadius = i % 2 === 0 ? '2px' : '50%';
      el.style.setProperty('--tx', `${Math.cos(a) * d}px`);
      el.style.setProperty('--ty', `${Math.sin(a) * d - 36}px`);
      el.style.setProperty('--rot', `${(Math.random() - 0.5) * 520}deg`);
      document.body.appendChild(el);
      setTimeout(() => el.remove(), 940);
    }
  }

  async function loadLatestApk() {
    const vEl = document.getElementById('releaseVersionText');
    const sEl = document.getElementById('releaseSizeText');
    const badge = document.getElementById('dlBadgeTag');
    const btns = ['navDownloadBtn', 'heroDownloadBtn', 'mainApkDownloadBtn'].map(id => document.getElementById(id)).filter(Boolean);
    try {
      const res = await fetch(`https://api.github.com/repos/${REPO}/releases/latest`, { headers: { Accept: 'application/vnd.github+json' } });
      if (!res.ok) throw new Error('no release');
      const rel = await res.json();
      const assets = Array.isArray(rel.assets) ? rel.assets : [];
      const apk = assets.find(a => /\.apk$/i.test(a.name) && /release/i.test(a.name)) || assets.find(a => /\.apk$/i.test(a.name));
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
      if (sEl) sEl.textContent = 'GITHUB RELEASES / AUTO-UPDATED';
    }
  }

  // ==================== OFFICIAL BOUNZY MASCOT CONTROLS ====================
  const heroCanvas = document.getElementById('heroBounzyCanvas');
  const heroMoodTag = document.getElementById('heroMoodTag');
  const heroSpeech = document.getElementById('heroSpeech');
  const heroMoodBar = document.getElementById('heroMoodBar');
  const heroMoodKeys = ['WINK_GUIDE', 'DANCING_GROOVE', 'SINGING_KARAOKE', 'SHADES_COOL', 'ANGRY_STOMP', 'EMOTIONAL_TEARS', 'DRUMMER_BEAT', 'SYNTH_KEYTAR', 'BREAKDANCE_SPIN', 'CROWN_CHAMPION', 'SLEEPY_ZZZ', 'DJ_SCRATCH'];
  let heroMoodIdx = 0;

  if (heroCanvas) window.BounzyEngine.attach(heroCanvas, { mood: 'WINK_GUIDE' });

  function setHeroMood(moodKey) {
    const spec = window.BounzyEngine.MOODS[moodKey] || window.BounzyEngine.MOODS.WINK_GUIDE;
    window.BounzyEngine.update(heroCanvas, { mood: moodKey });
    window.BounzyEngine.poke(heroCanvas);
    if (heroMoodTag) heroMoodTag.textContent = spec.label;
    if (heroSpeech) {
      heroSpeech.textContent = spec.quip;
      heroSpeech.style.transform = 'rotate(-6deg) scale(1.14)';
      setTimeout(() => { heroSpeech.style.transform = 'rotate(6deg) scale(1)'; }, 220);
    }
    if (heroMoodBar) {
      heroMoodBar.querySelectorAll('.mood-pill-btn').forEach(b => b.classList.toggle('active', b.dataset.mood === moodKey));
    }
  }

  if (heroMoodBar) {
    heroMoodBar.innerHTML = heroMoodKeys.map((k, idx) => `
      <button class="mood-pill-btn ${idx === 0 ? 'active' : ''}" data-mood="${k}">${window.BounzyEngine.MOODS[k].label}</button>
    `).join('');
    heroMoodBar.querySelectorAll('.mood-pill-btn').forEach(btn => {
      btn.addEventListener('click', e => {
        e.stopPropagation();
        setHeroMood(btn.dataset.mood);
        const r = btn.getBoundingClientRect();
        burstConfetti(r.left + r.width / 2, r.top, 12);
      });
    });
  }

  const heroArena = document.getElementById('heroMascotArena');
  if (heroArena) {
    heroArena.addEventListener('click', e => {
      heroMoodIdx = (heroMoodIdx + 1) % heroMoodKeys.length;
      setHeroMood(heroMoodKeys[heroMoodIdx]);
      burstConfetti(e.clientX, e.clientY, 22);
    });
  }

  // Attach Jam Band 4 canvases + Replay canvases + Corner Buddy canvas
  document.querySelectorAll('.jam-canvas').forEach(c => {
    window.BounzyEngine.attach(c, { mood: c.dataset.mood || 'DANCING_GROOVE' });
  });
  document.querySelectorAll('.jam-tile').forEach(tile => {
    tile.addEventListener('click', e => {
      const m = tile.dataset.jamMood;
      const c = tile.querySelector('canvas');
      if (c) window.BounzyEngine.poke(c);
      setHeroMood(m);
      burstConfetti(e.clientX, e.clientY, 16);
    });
  });

  const replayPackBounzy = document.getElementById('replayPackBounzy');
  const replayCardBounzy = document.getElementById('replayCardBounzy');
  if (replayPackBounzy) window.BounzyEngine.attach(replayPackBounzy, { mood: 'CROWN_CHAMPION' });
  if (replayCardBounzy) window.BounzyEngine.attach(replayCardBounzy, { mood: 'DANCING_GROOVE' });

  const cornerCanvas = document.getElementById('cornerBounzyCanvas');
  const cornerBtn = document.getElementById('cornerBounzyBtn');
  const cornerText = document.getElementById('cornerBounzyText');
  const cornerMoods = ['WINK_GUIDE', 'RUNNING', 'DJ_SCRATCH', 'HEART_EYES_LOVE', 'DRUMMER_BEAT', 'SLEEPY_ZZZ', 'CROWN_CHAMPION'];
  let cornerIdx = 0;
  if (cornerCanvas) window.BounzyEngine.attach(cornerCanvas, { mood: 'WINK_GUIDE' });
  if (cornerBtn) {
    cornerBtn.addEventListener('click', e => {
      cornerIdx = (cornerIdx + 1) % cornerMoods.length;
      const mk = cornerMoods[cornerIdx];
      window.BounzyEngine.update(cornerCanvas, { mood: mk });
      window.BounzyEngine.poke(cornerCanvas);
      if (cornerText) cornerText.textContent = window.BounzyEngine.MOODS[mk].quip;
      burstConfetti(e.clientX, e.clientY, 16);
    });
  }

  // ==================== LIVE 16 XML APP ICON SWITCHER ====================
  function applyAppIcon(iconId) {
    const spec = APP_ICONS.find(i => i.id === iconId) || APP_ICONS[0];
    state.activeIconId = spec.id;
    const src = `assets/icons/${spec.id}.svg`;
    ['navAppIcon', 'heroAppIcon', 'simTopIcon', 'dlAppIcon', 'creatorAppIcon', 'footerAppIcon'].forEach(id => {
      const el = document.getElementById(id);
      if (el) el.src = src;
    });
    const fav = document.getElementById('dynamicFavicon');
    if (fav) fav.href = src;
    const heroName = document.getElementById('heroIconName');
    if (heroName) heroName.textContent = `${spec.name.toUpperCase()} XML`;
    renderIconGrid16();
    if (state.screen === 'widgets' || state.screen === 'icons' || state.screen === 'splash') renderHardwareSim();
  }

  function renderIconGrid16() {
    const grid = document.getElementById('iconGrid16');
    if (!grid) return;
    grid.innerHTML = APP_ICONS.map(ic => `
      <button class="icon-card ${state.activeIconId === ic.id ? 'active' : ''}" data-pick-icon="${ic.id}">
        <img src="assets/icons/${ic.id}.svg" alt="${ic.name} XML Icon" />
        <span>${ic.name}</span>
      </button>
    `).join('');
    grid.querySelectorAll('[data-pick-icon]').forEach(btn => {
      btn.addEventListener('click', e => {
        applyAppIcon(btn.dataset.pickIcon);
        burstConfetti(e.clientX, e.clientY, 14);
      });
    });
  }

  // ==================== BESPOKE MINI RENDERS FOR STAGE STYLES ====================
  function renderStageArtHtml(stageId, compact = false) {
    const h = compact ? '86px' : '188px';
    switch (stageId) {
      case 'vinyl':
        if (compact) {
          return `<div style="height:${h};background:#F3EFE4;border:2px solid #111;border-radius:10px;display:flex;align-items:center;justify-content:center;gap:8px;position:relative;">
            <div style="width:52px;height:52px;border-radius:8px;border:2px solid #111;background:linear-gradient(135deg,#FF4D9E,#FFD84D);"></div>
            <div style="width:54px;height:54px;border-radius:50%;background:repeating-radial-gradient(circle,#06070A 0 2px,#181A22 3px,#06070A 4px);box-shadow:0 4px 10px rgba(0,0,0,0.3);margin-left:-24px;display:flex;align-items:center;justify-content:center;"><div style="width:18px;height:18px;border-radius:50%;background:#FF4D9E;border:1.5px solid #fff;"></div></div>
          </div>`;
        }
        return `
          <div class="stage-turntable">
            <div class="vinyl-rig">
              <div class="vinyl-sleeve">
                <span class="b-pill dark" style="font-size:0.55rem;padding:2px 6px;width:fit-content;">HI-RES FLAC</span>
                <div>
                  <div style="font-family:var(--font-display);font-size:0.84rem;line-height:1.06;">MIDNIGHT ECHOES</div>
                  <div style="font-family:var(--font-mono);font-size:0.58rem;font-weight:800;">SOLARIS / 24-BIT</div>
                </div>
              </div>
              <div class="vinyl-disc ${state.vinylColor ? 'colored' : 'black'} ${state.isPlaying ? 'spinning' : ''}">
                <div class="vinyl-sheen"></div>
                <div class="vinyl-center-label"><div class="vinyl-spindle"></div></div>
              </div>
            </div>
            <div class="vinyl-arm ${state.isPlaying ? '' : 'parked'}"></div>
          </div>`;
      case 'ipod':
        return `<div style="height:${h};background:#E4E8EE;border:2.2px solid #111;border-radius:14px;padding:8px;display:flex;flex-direction:column;align-items:center;justify-content:space-between;">
          <div style="width:86%;height:44%;background:#C7D9BE;border:2px solid #111;border-radius:6px;padding:4px 6px;font-family:var(--font-mono);font-size:${compact ? '0.52rem' : '0.68rem'};font-weight:800;display:flex;flex-direction:column;justify-content:space-between;">
            <span>NOW PLAYING 1/18</span><span>Midnight Echoes</span>
          </div>
          <div style="width:${compact ? '36px' : '74px'};height:${compact ? '36px' : '74px'};border-radius:50%;background:#FFFDF8;border:2.2px solid #111;display:flex;align-items:center;justify-content:center;">
            <div style="width:${compact ? '12px' : '26px'};height:${compact ? '12px' : '26px'};border-radius:50%;background:#D4DAE3;border:1.8px solid #111;"></div>
          </div>
        </div>`;
      case 'cassette':
        return `<div style="height:${h};background:#FF9F68;border:2.2px solid #111;border-radius:14px;padding:10px;display:flex;flex-direction:column;justify-content:space-between;">
          <div style="background:#FFFDF5;border:2px solid #111;border-radius:6px;padding:3px 7px;font-family:var(--font-mono);font-size:${compact ? '0.5rem' : '0.66rem'};font-weight:800;">SIDE A / CHROME 90</div>
          <div style="display:flex;justify-content:space-around;align-items:center;background:#111;border-radius:8px;padding:${compact ? '6px' : '14px'};">
            <div style="width:${compact ? '20px' : '42px'};height:${compact ? '20px' : '42px'};border-radius:50%;border:2.5px dashed #CCFF00;animation:spinSlow 3s linear infinite;"></div>
            <div style="width:${compact ? '20px' : '42px'};height:${compact ? '20px' : '42px'};border-radius:50%;border:2.5px dashed #FF9DE2;animation:spinSlow 3s linear infinite;"></div>
          </div>
        </div>`;
      case 'crt':
      case 'dot_scope':
      case 'vis':
      case 'retro_d3':
        return `<div style="height:${h};background:#0D1318;border:2.2px solid #111;border-radius:14px;padding:10px;display:flex;flex-direction:column;justify-content:space-between;">
          <div style="font-family:var(--font-mono);font-size:${compact ? '0.52rem' : '0.64rem'};color:#4BE3B0;font-weight:800;">OSCILLOSCOPE 60FPS</div>
          <div style="display:flex;gap:4px;align-items:flex-end;height:${compact ? '42px' : '96px'};">
            ${[38, 72, 95, 58, 86, 44, 92, 68, 82, 50, 74, 40].map((v, i) => `<span style="flex:1;height:${v}%;background:${i % 3 === 0 ? '#CCFF00' : i % 3 === 1 ? '#4BE3B0' : '#7CD4FF'};border-radius:3px;"></span>`).join('')}
          </div>
        </div>`;
      case 'drum':
        return `<div style="height:${h};background:#1A1C26;border:2.2px solid #111;border-radius:14px;padding:8px;display:grid;grid-template-columns:repeat(4,1fr);gap:5px;">
          ${Array.from({ length: 8 }, (_, i) => `<div style="border-radius:6px;border:1.8px solid #111;background:${[0, 3, 5, 6].includes(i) ? ['#CCFF00', '#FF4D9E', '#7CD4FF', '#FFD84D'][i % 4] : '#2C3042'};"></div>`).join('')}
        </div>`;
      case 'boombox':
        return `<div style="height:${h};background:#FF85C8;border:2.2px solid #111;border-radius:14px;padding:8px;display:flex;align-items:center;justify-content:space-between;gap:8px;">
          <div style="width:${compact ? '36px' : '66px'};height:${compact ? '36px' : '66px'};border-radius:50%;background:#111;border:2px solid #111;display:flex;align-items:center;justify-content:center;"><div style="width:52%;height:52%;border-radius:50%;background:#CCFF00;"></div></div>
          <div style="flex:1;height:60%;background:#111;border-radius:6px;border:1.8px solid #111;"></div>
          <div style="width:${compact ? '36px' : '66px'};height:${compact ? '36px' : '66px'};border-radius:50%;background:#111;border:2px solid #111;display:flex;align-items:center;justify-content:center;"><div style="width:52%;height:52%;border-radius:50%;background:#7CD4FF;"></div></div>
        </div>`;
      case 'handheld_dmg':
        return `<div style="height:${h};background:#E5E2D7;border:2.2px solid #111;border-radius:14px;padding:8px;display:flex;flex-direction:column;justify-content:space-between;">
          <div style="flex:1;background:#9BBC0F;border:2px solid #111;border-radius:6px;padding:6px;font-family:var(--font-mono);font-size:${compact ? '0.52rem' : '0.72rem'};font-weight:800;color:#0F380F;">8-BIT STEREO<br/>HI-RES PLAY</div>
        </div>`;
      default: {
        const st = STAGE_STYLES.find(s => s.id === stageId) || STAGE_STYLES[1];
        return `<div style="height:${h};background:${st.accent};border:2.2px solid #111;border-radius:14px;padding:10px;display:flex;flex-direction:column;justify-content:space-between;">
          <span class="b-pill dark" style="font-size:${compact ? '0.5rem' : '0.62rem'};padding:2px 6px;width:fit-content;">${st.sub}</span>
          <div style="font-family:var(--font-display);font-size:${compact ? '0.8rem' : '1.25rem'};line-height:1.05;">${st.name.toUpperCase()}</div>
          <div style="font-family:var(--font-mono);font-size:${compact ? '0.52rem' : '0.66rem'};font-weight:800;">SOLARIS / MIDNIGHT ECHOES</div>
        </div>`;
      }
    }
  }

  // ==================== GALLERY RENDERERS (28 STAGES + 36 WIDGETS) ====================
  function renderStageGrid28() {
    const grid = document.getElementById('stageGrid28');
    if (!grid) return;
    const list = state.stageFilter === 'ALL' ? STAGE_STYLES : STAGE_STYLES.filter(s => s.cat === state.stageFilter);
    grid.innerHTML = list.map(st => `
      <div class="stage-card ${state.activeStageId === st.id ? 'active' : ''}" data-open-stage="${st.id}">
        ${renderStageArtHtml(st.id, true)}
        <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;">
          <div>
            <div style="font-family:var(--font-display);font-size:0.86rem;line-height:1.1;">${st.name}</div>
            <div style="font-family:var(--font-mono);font-size:0.62rem;font-weight:800;color:var(--ink-muted);">${st.sub}</div>
          </div>
          <span class="b-pill dark" style="font-size:0.55rem;padding:2px 6px;">TRY</span>
        </div>
      </div>
    `).join('');
    grid.querySelectorAll('[data-open-stage]').forEach(card => {
      card.addEventListener('click', () => {
        state.activeStageId = card.dataset.openStage;
        selectScreen('nowplaying');
        renderStageGrid28();
        document.getElementById('device-preview')?.scrollIntoView({ behavior: 'smooth', block: 'center' });
      });
    });
  }

  function renderWidgetMiniCard(w, interactive = false) {
    const isDark = ['TECH_TELEMETRY', 'CRT_MONITOR', 'FROSTED_PILL', 'NEON_JUKEBOX'].includes(w.id);
    const bg = isDark ? '#141722' : w.bg;
    const fg = isDark ? '#FFFDF5' : '#111111';
    const cur = DEMO_TRACKS[state.trackIdx % DEMO_TRACKS.length];
    const leadVisual = w.id === 'BOUNZY_MASCOT'
      ? `<canvas data-bounzy="DANCING_GROOVE" width="44" height="44" style="width:44px;height:44px;flex-shrink:0;"></canvas>`
      : `<img src="assets/icons/${state.activeIconId}.svg" alt="Cover" style="width:40px;height:40px;border-radius:10px;border:2px solid #111;flex-shrink:0;" />`;
    return `
      <div style="background:${bg};color:${fg};border:2.4px solid #111;border-radius:16px;box-shadow:4px 4px 0 #111;padding:12px;display:flex;flex-direction:column;gap:8px;">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
          <div style="display:flex;align-items:center;gap:9px;min-width:0;">
            ${leadVisual}
            <div style="min-width:0;">
              <div style="font-family:var(--font-display);font-size:0.84rem;line-height:1.1;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${cur.title}</div>
              <div style="font-family:var(--font-mono);font-size:0.6rem;font-weight:800;opacity:0.82;">${w.title.toUpperCase()} / ${w.size}</div>
            </div>
          </div>
          <span class="b-pill dark" style="font-size:0.56rem;padding:2px 6px;">${w.size}</span>
        </div>
        <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;">
          <div style="flex:1;height:7px;background:rgba(17,17,17,0.22);border:1.5px solid #111;border-radius:99px;overflow:hidden;">
            <div style="width:62%;height:100%;background:${isDark ? '#CCFF00' : '#111111'};"></div>
          </div>
          <div style="display:flex;gap:5px;">
            <button ${interactive ? 'data-wid-prev="1"' : ''} style="padding:4px 8px;border:2px solid #111;border-radius:8px;background:#FFFDF5;color:#111;font-family:var(--font-mono);font-size:0.62rem;font-weight:800;">PREV</button>
            <button ${interactive ? 'data-wid-play="1"' : ''} style="padding:4px 9px;border:2px solid #111;border-radius:8px;background:#CCFF00;color:#111;font-family:var(--font-mono);font-size:0.62rem;font-weight:800;">${state.isPlaying ? 'PAUSE' : 'PLAY'}</button>
            <button ${interactive ? 'data-wid-next="1"' : ''} style="padding:4px 8px;border:2px solid #111;border-radius:8px;background:#FFFDF5;color:#111;font-family:var(--font-mono);font-size:0.62rem;font-weight:800;">NEXT</button>
          </div>
        </div>
      </div>`;
  }

  function renderWidgetGrid36() {
    const grid = document.getElementById('widgetGrid36');
    if (!grid) return;
    const list = state.widgetFilter === 'ALL' ? HOME_WIDGETS : HOME_WIDGETS.filter(w => w.cat === state.widgetFilter);
    grid.innerHTML = list.map(w => `
      <div class="widget-card" style="background:${w.bg};" data-pin-widget="${w.id}">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;">
          <span class="b-pill dark" style="font-size:0.56rem;padding:2px 6px;">${w.cat}</span>
          <span class="b-pill cream" style="font-size:0.56rem;padding:2px 6px;">${w.size}</span>
        </div>
        <div>
          <div style="font-family:var(--font-display);font-size:0.9rem;line-height:1.12;">${w.title}</div>
          <div style="font-size:0.74rem;font-weight:700;color:#222;margin-top:3px;">${w.sub}</div>
        </div>
        <div style="display:flex;justify-content:space-between;align-items:center;border-top:2px solid #111;padding-top:7px;">
          <span style="font-family:var(--font-mono);font-size:0.6rem;font-weight:800;">DIRECT CONTROLS</span>
          <span class="b-pill dark" style="font-size:0.56rem;padding:2px 7px;">PIN LIVE</span>
        </div>
      </div>
    `).join('');
    grid.querySelectorAll('[data-pin-widget]').forEach(card => {
      card.addEventListener('click', () => {
        state.activeWidgetId = card.dataset.pinWidget;
        selectScreen('widgets');
        document.getElementById('device-preview')?.scrollIntoView({ behavior: 'smooth', block: 'center' });
      });
    });
  }

  // ==================== SAMSUNG GALAXY S24 FE + REDMI PAD PRO RENDERER ====================
  const CAPTIONS = {
    splash: '01 // KINETIC SPLASH SCREEN / LIVE OFFICIAL BOUNZY + 5-ACT COMEDY SHOW',
    nowplaying: '02 // NOW PLAYING / LIVE STAGE SWITCHER + REDMI PAD PRO 2-PANE SPLIT',
    stages: '03 // ALL 30 STAGE STYLES / TAP ANY DECK TO LAUNCH IMMEDIATELY',
    detect: '04 // DETECT SONG / LIVE ACOUSTIC RADAR + DETECTIVE BOUNZY',
    lyrics: '05 // VOCAL SYNC / CENTER-VOCAL PCM LOCK + 3-LINE TRANSLATION',
    video: '06 // VIDEO THEATER / SMART AUDIO-MV SWITCH + BORDERLESS PIP',
    widgets: '07 // HOME SCREEN / LIVE GLANCE WIDGET + 16 XML APP ICONS',
    icons: '08 // APP ICON STUDIO / 16 ADAPTIVE ANDROID XML VECTORS',
    library: '09 // MY SOUND VAULT / LOCAL HI-RES FLAC + DROP TRACK & LRC',
    ythub: '10 // YOUTUBE MUSIC HUB / GLOBAL CHARTS + OFFLINE DOWNLOADS',
    catalog: '11 // ARTIST & ALBUM VIEW / OFFICIAL MVS ONLY + 2-PANE ALBUM SPLIT',
    search: '12 // SMART SEARCH / DETECTIVE BOUNZY + TRACK VERSION GUARD',
    explore: '13 // EXPLORE STUDIO / BOUNZE! PARTY, RADIO, LIVE TV & 12 ARCADE GAMES',
    dsp: '14 // 10-BAND STUDIO DSP / ZERO-ARTIFACT KARAOKE VOCAL REMOVER',
    tools: '15 // ECOSYSTEM TOOLS / CHROMECAST TV STAGE, WEAR OS WATCH & TAGS',
    party: '16 // BOUNZE! PARTY / LIVE WIFI JAM, QR INVITE & SHARE LOCAL AUDIO + LRC'
  };

  function padRailIconSvg(key) {
    switch (key) {
      case 'library': return '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4"><rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/></svg>';
      case 'dsp': return '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M4 18V10M10 18V5M16 18V13M20 18V8"/></svg>';
      case 'search': return '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/></svg>';
      case 'explore': return '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M4 7h16M4 12h16M4 17h16"/></svg>';
      case 'party': return '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4"><circle cx="9" cy="9" r="3.5"/><circle cx="16.5" cy="10" r="2.8"/><path d="M3 19c0-3 2.8-5 6-5s6 2 6 5M15 19c0-2 1.6-3.5 3.5-3.5S22 17 22 19"/></svg>';
      default: return '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4"><circle cx="12" cy="12" r="9"/></svg>';
    }
  }

  function wrapPadRail(activeKey, innerHtml, hwMode) {
    if (hwMode !== 'redmipad') return innerHtml;
    const cur = DEMO_TRACKS[state.trackIdx % DEMO_TRACKS.length];
    const items = [
      ['library', 'Library', '#CCFF00'],
      ['dsp', 'Equalizer', '#7CD4FF'],
      ['search', 'Search', '#FF9DE2'],
      ['explore', 'Studio Hub', '#FFD84D'],
      ['party', 'BOUNZE! Party', '#8CFF9B']
    ];
    return `
      <div class="pad-shell">
        <aside class="pad-rail" aria-label="Tablet Icon Rail">
          <button data-jump="nowplaying" title="BOUNZE! Studio" style="width:46px;height:46px;border-radius:14px;border:2.2px solid #111;background:var(--lime);display:flex;align-items:center;justify-content:center;padding:3px;box-shadow:2.5px 2.5px 0 #111;">
            <img src="assets/icons/${state.activeIconId}.svg" alt="BOUNZE" style="width:36px;height:36px;border-radius:9px;border:1.8px solid #111;" />
          </button>
          <div style="width:32px;height:2px;background:rgba(17,17,17,0.2);margin:2px 0;"></div>
          ${items.map(([k, lbl, col]) => `
            <button class="pad-nav-item ${activeKey === k ? 'active' : ''}" style="${activeKey === k ? `background:${col};` : ''}" title="${lbl}" data-jump="${k}">${padRailIconSvg(k)}</button>
          `).join('')}
        </aside>
        <div class="pad-main">
          <div style="flex:1;display:flex;flex-direction:column;gap:11px;">${innerHtml}</div>
          <div class="pad-miniplayer">
            <div style="display:flex;align-items:center;gap:9px;min-width:0;cursor:pointer;" data-jump="nowplaying">
              <img src="assets/icons/${state.activeIconId}.svg" alt="Cover" style="width:34px;height:34px;border-radius:8px;border:2px solid #111;flex-shrink:0;" />
              <div style="min-width:0;">
                <div style="font-family:var(--font-display);font-size:0.74rem;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${cur.title}</div>
                <div style="font-family:var(--font-mono);font-size:0.56rem;font-weight:800;color:var(--ink-muted);">${cur.artist} / ${cur.album}</div>
              </div>
            </div>
            <div style="display:flex;align-items:center;gap:6px;">
              <button data-wid-prev="1" style="padding:4px 8px;border:1.8px solid #111;border-radius:8px;background:#FFFDF5;font-family:var(--font-mono);font-size:0.58rem;font-weight:800;">PREV</button>
              <button data-sim-play="1" style="padding:5px 12px;border:2px solid #111;border-radius:999px;background:var(--lime);font-family:var(--font-mono);font-size:0.6rem;font-weight:800;">${state.isPlaying ? 'PAUSE' : 'PLAY'}</button>
              <button data-wid-next="1" style="padding:4px 8px;border:1.8px solid #111;border-radius:8px;background:#FFFDF5;font-family:var(--font-mono);font-size:0.58rem;font-weight:800;">NEXT</button>
            </div>
            <div style="display:flex;justify-content:flex-end;align-items:center;gap:6px;">
              <button data-jump="party" class="b-pill lime" style="font-size:0.55rem;padding:3px 7px;cursor:pointer;">PARTY</button>
              <button data-jump="lyrics" class="b-pill dark" style="font-size:0.55rem;padding:3px 7px;cursor:pointer;">LYRICS</button>
            </div>
          </div>
        </div>
      </div>`;
  }

  function buildDeviceHtml(hwMode) {
    const isPad = hwMode === 'redmipad';
    const curTrack = DEMO_TRACKS[state.trackIdx % DEMO_TRACKS.length];

    switch (state.screen) {
      case 'splash':
        return `
          <div class="inapp" style="background:var(--lime);justify-content:space-between;align-items:center;text-align:center;min-height:100%;">
            <div style="display:flex;width:100%;justify-content:space-between;">
              <span class="b-pill dark" style="font-size:0.6rem;">BOUNZE!</span>
              <span class="b-pill cream" style="font-size:0.6rem;">HI-FI 24-BIT / DSP</span>
            </div>
            <div style="display:flex;flex-direction:column;align-items:center;gap:12px;">
              <canvas data-bounzy="DANCING_GROOVE" data-poke="1" width="164" height="164" style="width:164px;height:164px;cursor:pointer;"></canvas>
              <div style="display:flex;gap:4px;">
                ${['B','O','U','N','Z','E','!'].map((ch, i) => `
                  <span style="width:31px;height:38px;display:inline-flex;align-items:center;justify-content:center;font-family:var(--font-display);font-size:1.05rem;border:2.2px solid #111;border-radius:8px;box-shadow:2.5px 2.5px 0 #111;background:${i % 2 === 0 ? '#111' : ['#FF4D9E', '#7CD4FF', '#FFD84D', '#FFFDF5'][i % 4]};color:${i % 2 === 0 ? '#CCFF00' : '#111'};">${ch}</span>
                `).join('')}
              </div>
              <span class="b-pill dark" style="font-size:0.6rem;">FEEL EVERY BEAT / HEAR EVERY WORD</span>
            </div>
            <div style="width:100%;">
              <div style="display:flex;justify-content:space-between;font-family:var(--font-mono);font-size:0.62rem;font-weight:800;margin-bottom:5px;">
                <span>DROP THE BEAT. LET'S BOUNZE!</span><span>100%</span>
              </div>
              <div style="display:flex;gap:3px;background:#111;padding:4px;border-radius:9px;">
                ${Array.from({ length: 16 }, (_, i) => `<span style="flex:1;height:13px;border-radius:3px;background:${i > 12 ? '#FF4D9E' : i > 8 ? '#FFD84D' : i > 4 ? '#7CD4FF' : '#CCFF00'};"></span>`).join('')}
              </div>
            </div>
          </div>`;

      case 'nowplaying': {
        const activeSt = STAGE_STYLES.find(s => s.id === state.activeStageId) || STAGE_STYLES[0];
        const quickStages = ['vinyl', 'ipod', 'cassette', 'boombox', 'drum', 'crt', 'handheld_dmg'];
        const leftDeck = `
          <div style="display:flex;flex-direction:column;gap:9px;">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;flex-wrap:wrap;">
              <button class="b-pill dark" style="font-size:0.6rem;cursor:pointer;" data-jump="stages">STAGE: ${activeSt.name.toUpperCase()} +</button>
              ${state.activeStageId === 'vinyl' ? `
                <button data-toggle-vinyl="1" class="b-pill ${state.vinylColor ? 'gold' : 'lime'}" style="font-size:0.58rem;cursor:pointer;">
                  ${state.vinylColor ? 'COLOR LP' : 'BLACK LP'}
                </button>
              ` : `<button class="b-pill cyan" style="font-size:0.58rem;cursor:pointer;" data-jump="party">PARTY JAM</button>`}
            </div>

            <div style="display:flex;gap:5px;overflow-x:auto;padding-bottom:2px;">
              ${quickStages.map(sid => {
                const sObj = STAGE_STYLES.find(x => x.id === sid);
                return `<button data-set-stage="${sid}" class="b-pill ${state.activeStageId === sid ? 'lime' : 'cream'}" style="font-size:0.56rem;padding:3px 8px;white-space:nowrap;cursor:pointer;">${sObj.name.split(' ')[0]}</button>`;
              }).join('')}
            </div>

            ${renderStageArtHtml(state.activeStageId, false)}

            <div style="display:flex;align-items:center;gap:9px;">
              <canvas data-bounzy="${state.isPlaying ? 'DANCING_GROOVE' : 'SLEEPY_ZZZ'}" data-stable="1" width="48" height="48" style="width:48px;height:48px;flex-shrink:0;"></canvas>
              <div style="flex:1;min-width:0;">
                <div style="font-family:var(--font-display);font-size:0.98rem;line-height:1.1;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${curTrack.title}</div>
                <div style="font-family:var(--font-mono);font-size:0.65rem;font-weight:800;color:var(--ink-muted);">${curTrack.artist} / ${curTrack.album}</div>
              </div>
              <button data-jump="party" class="b-pill pink" style="font-size:0.56rem;cursor:pointer;">DROP LRC</button>
            </div>

            <div style="background:#111;color:var(--lime);font-family:var(--font-mono);font-size:0.6rem;font-weight:800;padding:5px 8px;border-radius:8px;overflow:hidden;white-space:nowrap;">
              <div style="display:inline-block;animation:mqLeft 12s linear infinite;">FLAC * 24-BIT * 96KHZ * 2840 KBPS * 116 BPM * LOCAL * FLAC * 24-BIT * 96KHZ * 2840 KBPS *</div>
            </div>

            <div>
              <div style="display:flex;gap:3px;align-items:flex-end;height:26px;">
                ${Array.from({ length: 24 }, (_, i) => `<span style="flex:1;height:${26 + ((i * 37) % 70)}%;background:${i < 11 ? '#CCFF00' : '#D4CFC1'};border:1.3px solid #111;border-radius:3px;"></span>`).join('')}
              </div>
              <div style="display:flex;justify-content:space-between;font-family:var(--font-mono);font-size:0.6rem;font-weight:800;margin-top:3px;">
                <span>1:42</span><span>3:48</span>
              </div>
            </div>

            <div style="display:flex;justify-content:center;gap:9px;">
              <button data-wid-prev="1" class="b-btn cream" style="padding:8px 13px;font-size:0.7rem;">PREV</button>
              <button data-sim-play="1" class="b-btn" style="padding:9px 22px;font-size:0.78rem;">${state.isPlaying ? 'PAUSE' : 'PLAY'}</button>
              <button data-wid-next="1" class="b-btn cream" style="padding:8px 13px;font-size:0.7rem;">NEXT</button>
            </div>
          </div>`;

        if (isPad) {
          const rightPane = `
            <div class="ui-box" style="display:flex;flex-direction:column;gap:9px;">
              <div style="display:flex;gap:6px;">
                <span class="b-pill lime" style="flex:1;justify-content:center;font-size:0.62rem;">LIVE LYRICS</span>
                <span class="b-pill cream" style="flex:1;justify-content:center;font-size:0.62rem;">UP NEXT (18)</span>
                <span class="b-pill cream" style="flex:1;justify-content:center;font-size:0.62rem;">STUDIO</span>
              </div>
              <div style="display:flex;justify-content:space-between;">
                <span class="b-pill cyan" style="font-size:0.58rem;">3-LINE TRANSLATION ON</span>
                <span class="b-pill dark" style="font-size:0.58rem;">LOCAL SYNC: 0MS LOCK</span>
              </div>
              <div style="display:flex;flex-direction:column;gap:8px;flex:1;justify-content:center;">
                ${LYRIC_LINES.map((l, idx) => `
                  <div class="lyric-item ${idx === state.lyricLine ? 'active' : ''}" data-lyric="${idx}">
                    <div style="font-weight:800;font-size:0.8rem;">${l.orig}</div>
                    <div style="font-family:var(--font-mono);font-size:0.64rem;color:${idx === state.lyricLine ? '#7CD4FF' : '#555'};">${l.pron}</div>
                    <div style="font-size:0.74rem;font-weight:700;color:${idx === state.lyricLine ? '#FFFDF5' : '#333'};">${l.tr}</div>
                  </div>
                `).join('')}
              </div>
            </div>`;
          return `<div class="inapp"><div class="split-pane">${leftDeck}${rightPane}</div></div>`;
        }
        return `<div class="inapp">${leftDeck}</div>`;
      }

      case 'stages':
        return `
          <div class="inapp">
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <span class="b-pill dark" style="font-size:0.62rem;">CHOOSE STAGE STYLE (30)</span>
              <button class="b-pill lime" style="font-size:0.6rem;cursor:pointer;" data-jump="nowplaying">BACK TO DECK</button>
            </div>
            <div style="display:grid;grid-template-columns:repeat(${isPad ? 4 : 2},1fr);gap:8px;">
              ${STAGE_STYLES.map(st => `
                <div class="ui-box" style="padding:8px;cursor:pointer;background:${state.activeStageId === st.id ? '#CCFF00' : '#FFFDF8'};" data-launch-stage="${st.id}">
                  ${renderStageArtHtml(st.id, true)}
                  <div style="font-family:var(--font-display);font-size:0.74rem;margin-top:6px;">${st.name}</div>
                  <div style="font-family:var(--font-mono);font-size:0.56rem;font-weight:800;color:var(--ink-muted);">${st.sub}</div>
                </div>
              `).join('')}
            </div>
          </div>`;

      case 'detect': {
        const isListening = state.detectState === 'LISTENING';
        const isMatched = state.detectState === 'MATCHED';
        return `
          <div class="inapp" style="background:#11131C;color:#FFFDF5;min-height:100%;justify-content:space-between;align-items:center;text-align:center;">
            <div style="display:flex;width:100%;justify-content:space-between;align-items:center;">
              <span class="b-pill lime" style="font-size:0.6rem;">BOUNZE SONG DETECTOR</span>
              <span class="b-pill cyan" style="font-size:0.6rem;">SHAZAM-GRADE RADAR</span>
            </div>

            <div class="radar-stage">
              <div class="radar-ring"></div>
              <div class="radar-ring"></div>
              <div class="radar-ring"></div>
              <button id="simDetectTrigger" style="position:relative;z-index:4;width:118px;height:118px;border-radius:50%;background:${isListening ? '#FF4D9E' : '#CCFF00'};border:3.5px solid #111;box-shadow:0 0 0 4px #FFFDF5;display:flex;flex-direction:column;align-items:center;justify-content:center;">
                <canvas id="simDetectBounzy" width="84" height="84" style="width:84px;height:84px;"></canvas>
              </button>
            </div>

            <div style="font-family:var(--font-display);font-size:1.15rem;color:var(--lime);">
              ${isListening ? 'LISTENING TO AUDIO...' : isMatched ? 'SONG IDENTIFIED!' : 'TAP RADAR TO DETECT SONG'}
            </div>
            <div style="font-family:var(--font-mono);font-size:0.66rem;color:#CBD5E1;max-width:340px;">
              ${isListening ? 'Analyzing vocal formants & acoustic fingerprint...' : 'Works with room mic, live radio, or TV audio. Saves automatically to Replay!'}
            </div>

            ${isMatched ? `
              <div class="ui-box lime" style="color:#111;width:100%;max-width:380px;display:flex;align-items:center;gap:11px;text-align:left;">
                <img src="${iconSrc}" alt="Matched" style="width:52px;height:52px;border-radius:12px;border:2.4px solid #111;" />
                <div style="flex:1;">
                  <span class="b-pill dark" style="font-size:0.55rem;padding:2px 6px;">99.4% ACOUSTIC MATCH</span>
                  <div style="font-family:var(--font-display);font-size:0.94rem;margin-top:3px;">Midnight Echoes</div>
                  <div style="font-family:var(--font-mono);font-size:0.64rem;font-weight:800;">SOLARIS / LOGGED TO REPLAY</div>
                </div>
                <button class="b-btn dark" style="padding:7px 11px;font-size:0.66rem;" data-jump="nowplaying">PLAY</button>
              </div>
            ` : `
              <button id="simDetectBtn" class="b-btn gold" style="font-size:0.78rem;padding:11px 22px;">START LIVE DETECTION</button>
            `}
          </div>`;
      }

      case 'lyrics':
        return `
          <div class="inapp" style="background:#11131C;color:#fff;min-height:100%;">
            <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:6px;">
              <span class="b-pill lime" style="font-size:0.6rem;">3-LINE VOCAL SYNC / AR TO EN</span>
              <span class="b-pill cyan" style="font-size:0.6rem;">LOCAL PCM SCAN: +6.4S LOCKED TO 0MS</span>
            </div>
            <div style="display:flex;flex-direction:column;gap:9px;margin:6px 0;">
              ${LYRIC_LINES.map((l, idx) => `
                <div class="lyric-item ${idx === state.lyricLine ? 'active' : ''}" data-lyric="${idx}">
                  <div style="font-weight:800;font-size:0.86rem;">${l.orig}</div>
                  <div style="font-family:var(--font-mono);font-size:0.66rem;color:${idx === state.lyricLine ? '#7CD4FF' : '#555'};margin-top:2px;">${l.pron}</div>
                  <div style="font-size:0.76rem;font-weight:700;color:${idx === state.lyricLine ? '#FFFDF5' : '#222'};margin-top:2px;">${l.tr}</div>
                </div>
              `).join('')}
            </div>
            <div class="ui-box gold" style="color:#111;margin-top:auto;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
              <span style="font-family:var(--font-mono);font-size:0.66rem;font-weight:800;">KARAOKE VOCAL REMOVER: ${state.karaokePct}%</span>
              <div style="display:flex;gap:6px;">
                <button class="b-pill cream" style="font-size:0.6rem;cursor:pointer;" data-jump="dsp">OPEN DSP</button>
                <button id="simNextLyricBtn" class="b-pill dark" style="font-size:0.6rem;cursor:pointer;">NEXT LINE</button>
              </div>
            </div>
          </div>`;

      case 'video':
        return `
          <div class="inapp" style="background:#0B0C12;color:#fff;min-height:100%;">
            <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:6px;">
              <span class="b-pill pink" style="font-size:0.6rem;">OFFICIAL MUSIC VIDEO</span>
              <div style="display:flex;gap:6px;">
                <span class="b-pill gold" style="font-size:0.6rem;">BORDERLESS VIDEO PIP</span>
                <button class="b-pill lime" style="font-size:0.6rem;cursor:pointer;" data-jump="nowplaying">SWITCH TO OFFICIAL AUDIO</button>
              </div>
            </div>
            <div style="border-radius:16px;border:3px solid #CCFF00;background:linear-gradient(135deg,#1D1138,#FF4D9E 55%,#7CD4FF);aspect-ratio:16/9;padding:14px;display:flex;flex-direction:column;justify-content:space-between;box-shadow:5px 5px 0 #CCFF00;">
              <div style="display:flex;justify-content:space-between;">
                <span class="b-pill dark" style="font-size:0.58rem;">1080P HD / AD-FREE</span>
                <span class="b-pill dark" style="font-size:0.58rem;">LIVE VIDEO LYRIC SYNC</span>
              </div>
              <div style="align-self:center;width:54px;height:54px;border-radius:50%;background:var(--lime);border:3px solid #111;color:#111;display:flex;align-items:center;justify-content:center;">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><polygon points="6,4 20,12 6,20"/></svg>
              </div>
              <div style="background:rgba(17,17,17,0.88);border:2px solid #CCFF00;border-radius:10px;padding:6px 10px;text-align:center;font-family:var(--font-mono);font-size:0.7rem;color:#CCFF00;font-weight:800;">
                I hear your voice inside my dreams
              </div>
            </div>
            <div class="ui-box dark" style="border-color:#7CD4FF;">
              <div style="font-family:var(--font-display);font-size:0.9rem;">SMART AUDIO / MV ROUTING + VIDEO-ONLY PIP</div>
              <div style="font-size:0.76rem;color:#CBD5E1;margin-top:4px;">Audio uses Official Audio; Video switches cleanly to the Official Music Video. Leaving the app enters borderless PiP ONLY when a video is actively playing.</div>
            </div>
          </div>`;

      case 'widgets': {
        const w = HOME_WIDGETS.find(x => x.id === state.activeWidgetId) || HOME_WIDGETS[4];
        const quickWids = ['VINYL_RECORD', 'IPOD_CLASSIC', 'CASSETTE_TAPE', 'BOUNZY_MASCOT', 'LIVE_LYRICS', 'MPC_DRUM_PAD', 'STUDIO_DECK_PRO'];
        return `
          <div class="android-home">
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <span class="b-pill lime" style="font-size:0.58rem;">${isPad ? 'REDMI PAD PRO HOME' : 'GALAXY S24 FE HOME'}</span>
              <span class="b-pill cream" style="font-size:0.58rem;">36 GLANCE WIDGETS</span>
            </div>

            <div style="display:flex;gap:5px;overflow-x:auto;padding-bottom:2px;">
              ${quickWids.map(wid => {
                const wo = HOME_WIDGETS.find(x => x.id === wid);
                return `<button data-sim-widget="${wid}" class="b-pill ${state.activeWidgetId === wid ? 'gold' : 'dark'}" style="font-size:0.56rem;padding:3px 8px;white-space:nowrap;cursor:pointer;">${wo.title}</button>`;
              }).join('')}
            </div>

            <!-- LIVE PINNED GLANCE HOME WIDGET -->
            ${renderWidgetMiniCard(w, true)}

            ${isPad ? renderWidgetMiniCard(HOME_WIDGETS.find(x => x.id === 'LIVE_LYRICS'), false) : ''}

            <div class="home-icon-dock">
              ${['acid_wink', 'pink_pop', 'obsidian', 'poster_gold'].map((icId, idx) => {
                const activeId = idx === 0 ? state.activeIconId : icId;
                const ic = APP_ICONS.find(x => x.id === activeId);
                return `
                  <div class="launcher-app-tile" style="cursor:pointer;" data-sim-icon="${ic.id}">
                    <img src="assets/icons/${ic.id}.svg" alt="${ic.name}" />
                    <span>${idx === 0 ? 'BOUNZE!' : ic.name}</span>
                  </div>`;
              }).join('')}
            </div>
          </div>`;
      }

      case 'icons':
        return `
          <div class="inapp">
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <span class="b-pill dark" style="font-size:0.62rem;">16 REAL XML APP ICONS</span>
              <span class="b-pill lime" style="font-size:0.6rem;">TAP TO APPLY LIVE</span>
            </div>
            <div style="display:grid;grid-template-columns:repeat(${isPad ? 8 : 4},1fr);gap:8px;">
              ${APP_ICONS.map(ic => `
                <button data-sim-icon="${ic.id}" style="background:${state.activeIconId === ic.id ? '#CCFF00' : '#FFFDF8'};border:2px solid #111;border-radius:13px;padding:7px 4px;display:flex;flex-direction:column;align-items:center;gap:5px;box-shadow:2.5px 2.5px 0 #111;">
                  <img src="assets/icons/${ic.id}.svg" alt="${ic.name}" style="width:44px;height:44px;border-radius:12px;border:2px solid #111;" />
                  <span style="font-family:var(--font-mono);font-size:0.54rem;font-weight:800;">${ic.name}</span>
                </button>
              `).join('')}
            </div>
          </div>`;

      case 'library':
        return wrapPadRail('library', `
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <div>
              <div style="font-family:var(--font-display);font-size:1.12rem;">MY SOUND VAULT</div>
              <div style="font-family:var(--font-mono);font-size:0.64rem;font-weight:800;color:var(--ink-muted);">482 LOCAL TRACKS / 68% HI-RES FLAC</div>
            </div>
            <button data-jump="party" class="b-pill lime" style="font-size:0.6rem;cursor:pointer;">DROP + LRC</button>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <span class="b-pill dark" style="font-size:0.58rem;">TRACKS</span>
            <span class="b-pill gold" style="font-size:0.58rem;">ALBUMS</span>
            <span class="b-pill cyan" style="font-size:0.58rem;">VINYL SHELVES</span>
            <span class="b-pill pink" style="font-size:0.58rem;">FOLDERS</span>
            <span class="b-pill lilac" style="font-size:0.58rem;">PLAYLISTS</span>
          </div>
          <div style="display:grid;grid-template-columns:repeat(${isPad ? 4 : 2},1fr);gap:9px;">
            ${[
              ['Velvet Horizon', 'FLAC 24-bit', '#CCFF00'],
              ['Neon Ballads', 'ALAC Lossless', '#FF9DE2'],
              ['Yerevan Nights', 'WAV 96kHz', '#7CD4FF'],
              ['Midnight Vinyl', 'FLAC Studio', '#FFD84D']
            ].map(([t, s, c]) => `
              <div class="ui-box" style="background:${c};padding:9px;cursor:pointer;" data-jump="nowplaying">
                <div style="aspect-ratio:1;border-radius:9px;border:2px solid #111;background:#111;color:${c};display:flex;align-items:center;justify-content:center;font-family:var(--font-display);font-size:0.95rem;margin-bottom:7px;">HI-RES</div>
                <div style="font-weight:800;font-size:0.78rem;">${t}</div>
                <div style="font-family:var(--font-mono);font-size:0.6rem;font-weight:800;">${s}</div>
              </div>
            `).join('')}
          </div>
        `, hwMode);

      case 'ythub':
        return wrapPadRail('explore', `
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <span class="b-pill pink" style="font-size:0.62rem;">YOUTUBE MUSIC HUB</span>
            <span class="b-pill dark" style="font-size:0.6rem;">OFFLINE MP3 / MP4</span>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            ${['TRENDING','ENERGIZE','CHILL','FOCUS','PARTY'].map((m, i) => `<span class="b-pill ${i === 0 ? 'lime' : 'cream'}" style="font-size:0.58rem;">${m}</span>`).join('')}
          </div>
          <div class="ui-box dark" style="background:linear-gradient(135deg,#171928,#2E1740);display:flex;justify-content:space-between;align-items:center;gap:10px;">
            <div>
              <span class="b-pill lime" style="font-size:0.56rem;">GLOBAL #1 PICK</span>
              <div style="font-family:var(--font-display);font-size:1rem;margin-top:5px;">Golden Hour Sessions</div>
              <div style="font-family:var(--font-mono);font-size:0.62rem;color:#7CD4FF;">OFFICIAL AUDIO / 24M PLAYS</div>
            </div>
            <button class="b-btn" style="padding:8px 13px;font-size:0.68rem;" data-jump="catalog">ALBUM</button>
          </div>
          <div style="display:grid;grid-template-columns:repeat(${isPad ? 3 : 2},1fr);gap:8px;">
            ${[['Top Global 50', 'Charts', '#FFD84D'], ['Official MVs', 'HD Video', '#7CD4FF'], ['Downloads', 'Offline Vault', '#8CFF9B']].map(([t, s, c]) => `
              <div class="ui-box" style="background:${c};padding:10px;">
                <div style="font-family:var(--font-display);font-size:0.84rem;">${t}</div>
                <div style="font-family:var(--font-mono);font-size:0.62rem;font-weight:800;">${s}</div>
              </div>
            `).join('')}
          </div>
        `, hwMode);

      case 'catalog':
        return wrapPadRail('explore', isPad ? `
          <div class="split-pane" style="grid-template-columns:0.38fr 0.62fr;">
            <div style="display:flex;flex-direction:column;gap:9px;">
              <div style="aspect-ratio:1;border-radius:14px;border:2.6px solid #111;box-shadow:4px 4px 0 #111;background:linear-gradient(135deg,#FF4D9E,#FFD84D,#7CD4FF);display:flex;align-items:flex-end;padding:10px;">
                <span class="b-pill dark" style="font-size:0.58rem;">DELUXE EDITION / 2026</span>
              </div>
              <div style="font-family:var(--font-display);font-size:1.04rem;line-height:1.1;">VELVET HORIZON</div>
              <span class="b-pill dark" style="color:#7CD4FF;width:fit-content;font-size:0.62rem;">SOLARIS (VERIFIED)</span>
              <div style="display:flex;gap:5px;flex-wrap:wrap;">
                <span class="b-pill gold" style="font-size:0.54rem;padding:2px 6px;">2026</span>
                <span class="b-pill cyan" style="font-size:0.54rem;padding:2px 6px;">12 TRACKS</span>
                <span class="b-pill pink" style="font-size:0.54rem;padding:2px 6px;">3 MVS</span>
              </div>
              <div style="display:flex;gap:6px;">
                <button class="b-btn" style="flex:1;padding:8px;font-size:0.66rem;" data-jump="nowplaying">PLAY ALL</button>
                <button class="b-btn gold" style="flex:1;padding:8px;font-size:0.66rem;">SHUFFLE</button>
              </div>
            </div>
            <div style="display:flex;flex-direction:column;gap:7px;">
              <div style="font-family:var(--font-mono);font-size:0.66rem;font-weight:800;">REDMI PAD PRO 2-PANE ALBUM SPLIT</div>
              ${[['01','Midnight Echoes','3:48'],['02','Paper Stars (Live)','4:12'],['03','Neon Boulevard','3:25'],['04','Velvet Horizon (Acoustic)','4:01'],['05','Afterglow Finale','3:54']].map(([n, t, d]) => `
                <div class="ui-box" style="padding:8px 11px;display:flex;align-items:center;gap:10px;cursor:pointer;" data-jump="nowplaying">
                  <span style="font-family:var(--font-mono);font-weight:800;font-size:0.7rem;color:var(--ink-muted);">${n}</span>
                  <div style="flex:1;font-weight:800;font-size:0.78rem;">${t}</div>
                  <span style="font-family:var(--font-mono);font-size:0.66rem;font-weight:700;">${d}</span>
                </div>
              `).join('')}
              <span class="b-pill pink" style="width:fit-content;font-size:0.58rem;margin-top:3px;">OFFICIAL MUSIC VIDEOS ONLY (NO FAN COVERS)</span>
            </div>
          </div>
        ` : `
          <div style="display:flex;gap:12px;align-items:center;">
            <div style="width:90px;height:90px;flex-shrink:0;border-radius:14px;border:2.5px solid #111;box-shadow:3px 3px 0 #111;background:linear-gradient(135deg,#FF4D9E,#FFD84D,#7CD4FF);"></div>
            <div style="display:flex;flex-direction:column;gap:5px;">
              <div style="font-family:var(--font-display);font-size:0.98rem;">VELVET HORIZON</div>
              <span class="b-pill dark" style="color:#7CD4FF;font-size:0.6rem;width:fit-content;">SOLARIS</span>
              <div style="display:flex;gap:4px;flex-wrap:wrap;">
                <span class="b-pill gold" style="font-size:0.54rem;padding:2px 6px;">2026</span>
                <span class="b-pill cyan" style="font-size:0.54rem;padding:2px 6px;">12 TRACKS</span>
                <span class="b-pill pink" style="font-size:0.54rem;padding:2px 6px;">3 MVS</span>
              </div>
            </div>
          </div>
          <div style="display:flex;gap:8px;">
            <button class="b-btn" style="flex:1;padding:8px;font-size:0.68rem;" data-jump="nowplaying">PLAY ALL</button>
            <button class="b-btn gold" style="flex:1;padding:8px;font-size:0.68rem;">SHUFFLE</button>
          </div>
          ${[['01','Midnight Echoes','3:48'],['02','Paper Stars (Live)','4:12'],['03','Neon Boulevard','3:25'],['04','Velvet Horizon (Acoustic)','4:01']].map(([n, t, d]) => `
            <div class="ui-box" style="padding:8px 10px;display:flex;align-items:center;gap:9px;cursor:pointer;" data-jump="nowplaying">
              <span style="font-family:var(--font-mono);font-weight:800;font-size:0.68rem;color:var(--ink-muted);">${n}</span>
              <div style="flex:1;font-weight:800;font-size:0.78rem;">${t}</div>
              <span style="font-family:var(--font-mono);font-size:0.64rem;">${d}</span>
            </div>
          `).join('')}
        `, hwMode);

      case 'search':
        return wrapPadRail('search', `
          <div class="ui-box" style="display:flex;align-items:center;gap:10px;padding:9px 12px;background:var(--lime);">
            <canvas data-bounzy="SEARCH_DETECTIVE" data-stable="1" width="46" height="46" style="width:46px;height:46px;flex-shrink:0;"></canvas>
            <div style="flex:1;min-width:0;">
              <div style="font-family:var(--font-display);font-size:0.86rem;">SEARCH LIBRARY + YOUTUBE</div>
              <div style="font-family:var(--font-mono);font-size:0.6rem;font-weight:800;">"Midnight Echoes Live Version"</div>
            </div>
            <span class="b-pill dark" style="font-size:0.54rem;">VERSION GUARD</span>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <span class="b-pill dark" style="font-size:0.58rem;">ALL</span>
            <span class="b-pill lime" style="font-size:0.58rem;">SONGS</span>
            <span class="b-pill cyan" style="font-size:0.58rem;">ARTISTS</span>
            <span class="b-pill gold" style="font-size:0.58rem;">ALBUMS</span>
            <span class="b-pill pink" style="font-size:0.58rem;">VIDEOS</span>
          </div>
          <div class="ui-box cyan" style="display:flex;justify-content:space-between;align-items:center;gap:10px;">
            <div>
              <div style="font-family:var(--font-display);font-size:0.9rem;">Midnight Echoes (Live)</div>
              <div style="font-family:var(--font-mono);font-size:0.62rem;font-weight:800;">EXACT LIVE VERSION MATCH</div>
            </div>
            <button class="b-btn" style="padding:7px 12px;font-size:0.66rem;" data-jump="nowplaying">PLAY</button>
          </div>
        `, hwMode);

      case 'explore':
        return wrapPadRail('explore', `
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <span class="b-pill dark" style="font-size:0.62rem;">STUDIO HUB</span>
            <span class="b-pill pink" style="font-size:0.6rem;">12 ARCADE GAMES</span>
          </div>
          <div style="display:grid;grid-template-columns:repeat(${isPad ? 3 : 2},1fr);gap:9px;">
            ${[
              ['BOUNZE! PARTY', 'Live Jam + Drop Track & LRC', '#CCFF00', 'party'],
              ['LIVE RADIO', 'Global Stations + Lyrics', '#FF9F68', ''],
              ['LIVE TV', 'Music Channels + PiP', '#7CD4FF', ''],
              ['DETECT SONG', 'Live Acoustic Radar', '#FFD84D', 'detect'],
              ['12 ARCADE GAMES', 'Beat Tap, Rhythm, Quiz', '#FF9DE2', ''],
              ['LISTENING STATS', 'Replay Pack + Top Artists', '#C7B8FF', '']
            ].map(([t, s, c, j]) => `
              <div class="ui-box" style="background:${c};padding:11px;cursor:pointer;" ${j ? `data-jump="${j}"` : ''}>
                <div style="font-family:var(--font-display);font-size:0.84rem;">${t}</div>
                <div style="font-family:var(--font-mono);font-size:0.6rem;font-weight:800;margin-top:4px;">${s}</div>
              </div>
            `).join('')}
          </div>
        `, hwMode);

      case 'dsp':
        return wrapPadRail('dsp', `
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <span class="b-pill dark" style="font-size:0.62rem;">10-BAND PARAMETRIC EQ</span>
            <span class="b-pill lime" style="font-size:0.6rem;">32-BIT FLOAT DSP</span>
          </div>
          <div class="ui-box dark" style="padding:12px;">
            <div style="display:grid;grid-template-columns:repeat(10,1fr);gap:5px;align-items:flex-end;height:112px;">
              ${state.eqBands.map((v, i) => `
                <div style="display:flex;flex-direction:column;align-items:center;height:100%;justify-content:flex-end;gap:4px;">
                  <div style="width:100%;height:${v}%;background:${i < 3 ? '#FF4D9E' : i < 7 ? '#CCFF00' : '#7CD4FF'};border-radius:4px;border:1.5px solid #111;"></div>
                  <span style="font-family:var(--font-mono);font-size:0.5rem;color:#CBD5E1;">${['31','62','125','250','500','1K','2K','4K','8K','16K'][i]}</span>
                </div>
              `).join('')}
            </div>
          </div>
          <div class="ui-box pink" style="display:flex;flex-direction:column;gap:7px;">
            <div style="display:flex;justify-content:space-between;font-family:var(--font-mono);font-size:0.68rem;font-weight:800;">
              <span>STUDIO KARAOKE VOCAL REMOVER</span>
              <span data-k-val="1">${state.karaokePct}%</span>
            </div>
            <input data-k-range="1" type="range" min="0" max="100" value="${state.karaokePct}" style="width:100%;accent-color:#111;" />
            <div style="font-size:0.72rem;font-weight:700;">Clean Mid/Side vocal suppression with full punchy instrumentals.</div>
          </div>
        `, hwMode);

      case 'party': {
        const partyBody = `
          <div class="ui-box dark" style="display:flex;flex-direction:column;gap:10px;border-color:#CCFF00;">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;flex-wrap:wrap;">
              <span class="b-pill lime" style="font-size:0.6rem;">LIVE ROOM: BNZ-492</span>
              <span class="b-pill pink" style="font-size:0.58rem;">3 FRIENDS SYNCED</span>
            </div>
            <div style="display:flex;align-items:center;gap:10px;">
              <canvas data-bounzy="DJ_SCRATCH" data-poke="1" width="66" height="66" style="width:66px;height:66px;flex-shrink:0;cursor:pointer;"></canvas>
              <div style="min-width:0;flex:1;">
                <div style="font-family:var(--font-display);font-size:0.95rem;color:#FFFDF5;">BOUNZE! PARTY JAM</div>
                <div style="font-family:var(--font-mono);font-size:0.6rem;color:#7CD4FF;font-weight:800;">192.168.1.24:49182 / QR INVITE READY</div>
                <div style="font-family:var(--font-mono);font-size:0.58rem;color:#CCFF00;margin-top:3px;">LATEST REACTION: ${state.partyReaction}</div>
              </div>
            </div>
            <div style="display:flex;gap:5px;flex-wrap:wrap;">
              ${['FIRE!', 'BASS DROP!', 'SING IT!', 'BOUNZE!'].map(rx => `
                <button data-party-rx="${rx}" class="b-pill ${state.partyReaction === rx ? 'gold' : 'cream'}" style="font-size:0.56rem;padding:3px 8px;cursor:pointer;">${rx}</button>
              `).join('')}
            </div>
          </div>`;

        const dropCard = `
          <div class="ui-box lime" style="display:flex;flex-direction:column;gap:8px;">
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <span class="b-pill dark" style="font-size:0.58rem;">BOUNZE! DROP</span>
              <span class="b-pill cream" style="font-size:0.56rem;">AUDIO + SYNCED .LRC</span>
            </div>
            <div style="font-family:var(--font-display);font-size:0.9rem;line-height:1.1;">SHARE LOCAL TRACK + SYNCED LRC</div>
            <div style="font-size:0.72rem;font-weight:700;">Send the real FLAC/MP3 file paired with its synced .lrc via Quick Share, or export a 1-file .bounzepack bundle!</div>
            <div style="display:flex;gap:6px;">
              <button class="b-btn dark" style="flex:1;padding:7px 8px;font-size:0.6rem;background:#111;color:#CCFF00;">AUDIO + .LRC</button>
              <button class="b-btn pink" style="flex:1;padding:7px 8px;font-size:0.6rem;">.BOUNZEPACK</button>
            </div>
          </div>`;

        return wrapPadRail('party', isPad
          ? `<div class="split-pane">${partyBody}${dropCard}</div>`
          : `${partyBody}${dropCard}`, hwMode);
      }

      default:
        return wrapPadRail('explore', `
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <span class="b-pill dark" style="font-size:0.62rem;">CAST, WATCH &amp; POWER TOOLS</span>
            <span class="b-pill cyan" style="font-size:0.6rem;">ALL UNLOCKED</span>
          </div>
          <div style="display:grid;grid-template-columns:repeat(${isPad ? 2 : 1},1fr);gap:8px;">
            ${[
              ['CHROMECAST TV STAGE', 'Mirror visual stages & live lyrics to TVs', '#CCFF00'],
              ['WEAR OS WATCH COMPANION', 'Wrist controls, album art & quick queue', '#7CD4FF'],
              ['ID3 / FLAC TAG & LRC EDITOR', 'Edit metadata, covers & synced timestamps', '#FFD84D'],
              ['BACKUP, POMODORO & TIMER', 'Export library, sleep timer & A-B loop', '#FF9DE2']
            ].map(([t, s, c]) => `
              <div class="ui-box" style="background:${c};padding:10px;">
                <div style="font-family:var(--font-display);font-size:0.84rem;">${t}</div>
                <div style="font-size:0.74rem;font-weight:700;margin-top:3px;">${s}</div>
              </div>
            `).join('')}
          </div>
        `, hwMode);
    }
  }

  function hydrateViewport(vp, bar, hwMode) {
    if (!vp || !bar) return;
    bar.innerHTML = hwMode === 's24fe'
      ? `<span>12:45</span><div class="s24-punchhole" title="Galaxy S24 FE Camera"></div><span>5G / 96%</span>`
      : `<span>12:45 / REDMI PAD PRO</span><div class="redmi-cam-dot" title="Redmi Pad Pro Camera"></div><span>WIFI 6 / 94%</span>`;

    vp.innerHTML = buildDeviceHtml(hwMode);

    // Attach all official 60fps Bounzy canvases inside this hardware viewport
    vp.querySelectorAll('canvas[data-bounzy]').forEach(c => {
      const mood = c.dataset.bounzy || 'DANCING_GROOVE';
      window.BounzyEngine.attach(c, { mood, stableBody: c.dataset.stable === '1' });
      if (c.dataset.poke === '1') {
        c.addEventListener('click', e => {
          window.BounzyEngine.poke(c);
          burstConfetti(e.clientX, e.clientY, 18);
        });
      }
    });
    const simDet = vp.querySelector('#simDetectBounzy');
    if (simDet) {
      window.BounzyEngine.attach(simDet, { mood: state.detectState === 'MATCHED' ? 'CROWN_CHAMPION' : 'SEARCH_DETECTIVE' });
    }

    // Wire simulator interactions inside viewport
    vp.querySelectorAll('[data-jump]').forEach(el => el.addEventListener('click', () => selectScreen(el.dataset.jump)));
    vp.querySelectorAll('[data-set-stage]').forEach(el => el.addEventListener('click', () => {
      state.activeStageId = el.dataset.setStage;
      renderHardwareSim();
      renderStageGrid28();
    }));
    vp.querySelectorAll('[data-launch-stage]').forEach(el => el.addEventListener('click', () => {
      state.activeStageId = el.dataset.launchStage;
      selectScreen('nowplaying');
      renderStageGrid28();
    }));
    vp.querySelectorAll('[data-sim-widget]').forEach(el => el.addEventListener('click', () => {
      state.activeWidgetId = el.dataset.simWidget;
      renderHardwareSim();
    }));
    vp.querySelectorAll('[data-sim-icon]').forEach(el => el.addEventListener('click', e => {
      applyAppIcon(el.dataset.simIcon);
      burstConfetti(e.clientX, e.clientY, 14);
    }));
    vp.querySelectorAll('[data-lyric]').forEach(el => el.addEventListener('click', () => {
      state.lyricLine = Number(el.dataset.lyric) || 0;
      renderHardwareSim();
    }));
    vp.querySelectorAll('[data-toggle-vinyl]').forEach(el => el.addEventListener('click', () => {
      state.vinylColor = !state.vinylColor;
      renderHardwareSim();
    }));
    vp.querySelectorAll('[data-sim-play],[data-wid-play]').forEach(el => el.addEventListener('click', () => {
      state.isPlaying = !state.isPlaying;
      renderHardwareSim();
    }));
    vp.querySelectorAll('[data-wid-prev]').forEach(el => el.addEventListener('click', () => {
      state.trackIdx = (state.trackIdx - 1 + DEMO_TRACKS.length) % DEMO_TRACKS.length;
      renderHardwareSim();
    }));
    vp.querySelectorAll('[data-wid-next]').forEach(el => el.addEventListener('click', () => {
      state.trackIdx = (state.trackIdx + 1) % DEMO_TRACKS.length;
      renderHardwareSim();
    }));
    vp.querySelectorAll('[data-party-rx]').forEach(el => el.addEventListener('click', e => {
      state.partyReaction = el.dataset.partyRx;
      burstConfetti(e.clientX, e.clientY, 16);
      renderHardwareSim();
    }));

    vp.querySelector('#simNextLyricBtn')?.addEventListener('click', () => {
      state.lyricLine = (state.lyricLine + 1) % LYRIC_LINES.length;
      renderHardwareSim();
    });

    const startDetect = () => {
      state.detectState = 'LISTENING';
      renderHardwareSim();
      setTimeout(() => {
        if (state.screen === 'detect') {
          state.detectState = 'MATCHED';
          renderHardwareSim();
        }
      }, 1500);
    };
    vp.querySelector('#simDetectTrigger')?.addEventListener('click', startDetect);
    vp.querySelector('#simDetectBtn')?.addEventListener('click', startDetect);

    const kRange = vp.querySelector('[data-k-range]');
    const kVal = vp.querySelector('[data-k-val]');
    if (kRange) {
      kRange.addEventListener('input', () => {
        state.karaokePct = Number(kRange.value);
        if (kVal) kVal.textContent = `${state.karaokePct}%`;
      });
    }
  }

  function renderHardwareSim() {
    const stage = document.getElementById('hwStage');
    const frame = document.getElementById('hwFrame');
    const frame2 = document.getElementById('hwFrameSecondary');
    const bar = document.getElementById('hwStatusbar');
    const vp = document.getElementById('hwViewport');
    const bar2 = document.getElementById('hwStatusbar2');
    const vp2 = document.getElementById('hwViewport2');
    const lbl = document.getElementById('hwDeviceLabel');
    const cap = document.getElementById('simCaption');
    if (!frame || !bar || !vp) return;

    const isDual = state.hw === 'dual';
    if (stage) stage.classList.toggle('dual', isDual);
    if (cap) cap.textContent = CAPTIONS[state.screen] || '';

    if (isDual) {
      frame.classList.add('s24fe');
      frame.classList.remove('redmipad');
      if (lbl) lbl.textContent = 'SAMSUNG GALAXY S24 FE / 6.7" 120HZ AMOLED';
      if (frame2) frame2.hidden = false;
      hydrateViewport(vp, bar, 's24fe');
      hydrateViewport(vp2, bar2, 'redmipad');
    } else {
      const mode = state.hw === 'redmipad' ? 'redmipad' : 's24fe';
      frame.classList.toggle('s24fe', mode === 's24fe');
      frame.classList.toggle('redmipad', mode === 'redmipad');
      if (lbl) {
        lbl.textContent = mode === 's24fe'
          ? 'SAMSUNG GALAXY S24 FE / 6.7" 120HZ AMOLED'
          : 'REDMI PAD PRO / 12.1" 2.5K 120HZ LANDSCAPE';
      }
      if (frame2) frame2.hidden = true;
      hydrateViewport(vp, bar, mode);
    }
  }

  function selectScreen(screenId) {
    state.screen = screenId;
    document.querySelectorAll('#screenNav .screen-tab').forEach(b => b.classList.toggle('active', b.dataset.screen === screenId));
    renderHardwareSim();
  }

  document.querySelectorAll('#screenNav .screen-tab').forEach(b => b.addEventListener('click', () => selectScreen(b.dataset.screen)));
  document.querySelectorAll('.hw-btn').forEach(b => {
    b.addEventListener('click', () => {
      state.hw = b.dataset.hw;
      document.querySelectorAll('.hw-btn').forEach(x => x.classList.toggle('active', x === b));
      renderHardwareSim();
    });
  });

  document.querySelectorAll('#stageFilters .filter-chip').forEach(b => {
    b.addEventListener('click', () => {
      state.stageFilter = b.dataset.stageCat;
      document.querySelectorAll('#stageFilters .filter-chip').forEach(x => x.classList.toggle('active', x === b));
      renderStageGrid28();
    });
  });

  document.querySelectorAll('#widgetFilters .filter-chip').forEach(b => {
    b.addEventListener('click', () => {
      state.widgetFilter = b.dataset.wCat;
      document.querySelectorAll('#widgetFilters .filter-chip').forEach(x => x.classList.toggle('active', x === b));
      renderWidgetGrid36();
    });
  });

  // Gentle lyric sweep when playing
  setInterval(() => {
    if (state.isPlaying && (state.screen === 'lyrics' || (state.screen === 'nowplaying' && state.hw !== 's24fe'))) {
      state.lyricLine = (state.lyricLine + 1) % LYRIC_LINES.length;
      renderHardwareSim();
    }
  }, 3400);

  // ==================== PLAYABLE PTCGP BOOSTER PACK ====================
  const packEl = document.getElementById('ptcgpPack');
  const resetPack = document.getElementById('btnResetPack');
  let dragStart = null;
  function ripPack(cx, cy) {
    if (!packEl || packEl.classList.contains('ripped')) return;
    packEl.classList.add('ripped');
    const r = packEl.getBoundingClientRect();
    burstConfetti(cx || (r.left + r.width / 2), cy || (r.top + 60), 30);
  }
  if (packEl) {
    packEl.addEventListener('click', e => ripPack(e.clientX, e.clientY));
    packEl.addEventListener('pointerdown', e => { dragStart = e.clientX; });
    packEl.addEventListener('pointermove', e => {
      if (dragStart !== null && e.clientX - dragStart > 44) { dragStart = null; ripPack(e.clientX, e.clientY); }
    });
    packEl.addEventListener('pointerup', () => { dragStart = null; });
  }
  if (resetPack && packEl) resetPack.addEventListener('click', () => packEl.classList.remove('ripped'));

  // Scroll Reveal
  const io = new IntersectionObserver(entries => {
    entries.forEach(en => { if (en.isIntersecting) { en.target.classList.add('visible'); io.unobserve(en.target); } });
  }, { threshold: 0.1 });
  document.querySelectorAll('.reveal').forEach(el => io.observe(el));

  // Boot!
  renderIconGrid16();
  renderStageGrid28();
  renderWidgetGrid36();
  renderHardwareSim();
  loadLatestApk();
})();
