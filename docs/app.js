/* ==========================================================================
   BOUNZE! INTERACTIVE NEO-BRUTALIST SHOWCASE ENGINE
   - Auto Latest GitHub Release APK Fetcher (minjeuuu/Bounze)
   - Interactive Bounzy Mascot Expressions + Confetti Cannon
   - Live Phone <-> Tablet (Spotify/Apple Split) 13-Screen Simulator
   - Playable Pokémon TCG Pocket Style Replay Booster Pack Tear
   ========================================================================== */

(() => {
  const REPO = 'minjeuuu/Bounze';
  const FALLBACK_APK_URL = `https://github.com/${REPO}/releases/latest/download/Bounze-Release.apk`;
  const FALLBACK_RELEASES_URL = `https://github.com/${REPO}/releases/latest`;

  // ==================== 1. AUTO-FETCH LATEST RELEASE APK ====================
  async function loadLatestReleaseApk() {
    const versionEl = document.getElementById('releaseVersionText');
    const sizeEl = document.getElementById('releaseSizeText');
    const dlBadge = document.getElementById('dlBadgeTag');
    const buttons = [
      document.getElementById('navDownloadBtn'),
      document.getElementById('heroDownloadBtn'),
      document.getElementById('mainApkDownloadBtn')
    ].filter(Boolean);

    try {
      const resp = await fetch(`https://api.github.com/repos/${REPO}/releases/latest`, {
        headers: { Accept: 'application/vnd.github+json' }
      });
      if (!resp.ok) throw new Error('No release yet');
      const rel = await resp.json();
      const assets = Array.isArray(rel.assets) ? rel.assets : [];
      // Prefer release APK over debug APK
      const apkAsset =
        assets.find(a => /\.apk$/i.test(a.name) && /release/i.test(a.name)) ||
        assets.find(a => /\.apk$/i.test(a.name));

      const tag = rel.tag_name || rel.name || 'LATEST';
      const downloadUrl = apkAsset ? apkAsset.browser_download_url : (rel.html_url || FALLBACK_RELEASES_URL);
      const sizeMb = apkAsset && apkAsset.size ? `${(apkAsset.size / (1024 * 1024)).toFixed(1)} MB` : 'SIGNED ANDROID APK';

      buttons.forEach(btn => {
        btn.href = downloadUrl;
        if (apkAsset) btn.setAttribute('download', apkAsset.name);
      });
      if (versionEl) versionEl.textContent = `LATEST RELEASE: ${tag.toUpperCase()}`;
      if (sizeEl) sizeEl.textContent = `${sizeMb} · 1-CLICK DIRECT APK`;
      if (dlBadge) dlBadge.textContent = `RELEASE ${tag.toUpperCase()} · ${sizeMb}`;
    } catch {
      buttons.forEach(btn => {
        btn.href = FALLBACK_RELEASES_URL;
      });
      if (versionEl) versionEl.textContent = 'ANDROID HI-RES BUILD READY';
      if (sizeEl) sizeEl.textContent = 'GITHUB RELEASES · AUTO-UPDATED';
    }
  }

  // ==================== 2. NEO-BRUTALIST CONFETTI BURST ====================
  function burstConfetti(x, y, count = 20) {
    const colors = ['#CCFF00', '#FF4D9E', '#7CD4FF', '#FFD84D', '#C7B8FF', '#FFFDF5'];
    for (let i = 0; i < count; i++) {
      const el = document.createElement('div');
      el.className = 'confetti-piece';
      const angle = (Math.PI * 2 * i) / count + (Math.random() - 0.5) * 0.45;
      const dist = 65 + Math.random() * 135;
      el.style.left = `${x}px`;
      el.style.top = `${y}px`;
      el.style.background = colors[i % colors.length];
      el.style.borderRadius = i % 2 === 0 ? '2px' : '50%';
      el.style.setProperty('--tx', `${Math.cos(angle) * dist}px`);
      el.style.setProperty('--ty', `${Math.sin(angle) * dist - 40}px`);
      el.style.setProperty('--rot', `${(Math.random() - 0.5) * 520}deg`);
      document.body.appendChild(el);
      setTimeout(() => el.remove(), 980);
    }
  }

  // ==================== 3. INTERACTIVE BOUNZY MASCOT ====================
  const BOUNZY_FACES = {
    wink: {
      label: 'MOOD: HAPPY BOUNCE',
      speech: 'HEY! ♫',
      svg: `
        <circle cx="72" cy="96" r="11" fill="#111111"/>
        <circle cx="76" cy="92" r="4" fill="#FFFFFF"/>
        <circle cx="69" cy="100" r="2.2" fill="#CCFF00"/>
        <path d="M111 87 L129 96 L111 105" stroke="#111111" stroke-width="7" stroke-linecap="round" stroke-linejoin="round"/>
        <rect x="49" y="111" width="19" height="9" rx="4.5" fill="#FF9DE2"/>
        <rect x="124" y="111" width="19" height="9" rx="4.5" fill="#FF9DE2"/>
        <path d="M74 122 L118 122 Q96 150 74 122 Z" fill="#111111"/>
        <path d="M84 133 Q96 144 108 133 Q96 128 84 133 Z" fill="#FF4D9E"/>`
    },
    cool: {
      label: 'MOOD: SHADES COOL',
      speech: 'HI-FI ONLY.',
      svg: `
        <rect x="49" y="83" width="40" height="24" rx="6" fill="#111111"/>
        <rect x="103" y="83" width="40" height="24" rx="6" fill="#111111"/>
        <line x1="89" y1="93" x2="103" y2="93" stroke="#111111" stroke-width="6"/>
        <line x1="56" y1="90" x2="68" y2="90" stroke="#CCFF00" stroke-width="3.5" stroke-linecap="round"/>
        <line x1="110" y1="90" x2="122" y2="90" stroke="#7CD4FF" stroke-width="3.5" stroke-linecap="round"/>
        <path d="M76 126 Q98 140 120 124" stroke="#111111" stroke-width="6.5" stroke-linecap="round" fill="none"/>`
    },
    ballad: {
      label: 'MOOD: BALLAD SOUL',
      speech: 'FEEL IT… ♪',
      svg: `
        <path d="M58 98 Q72 86 86 98" stroke="#111111" stroke-width="6.5" stroke-linecap="round" fill="none"/>
        <path d="M106 98 Q120 86 134 98" stroke="#111111" stroke-width="6.5" stroke-linecap="round" fill="none"/>
        <rect x="49" y="110" width="19" height="9" rx="4.5" fill="#7CD4FF"/>
        <rect x="124" y="110" width="19" height="9" rx="4.5" fill="#7CD4FF"/>
        <path d="M82 128 Q96 138 110 128" stroke="#111111" stroke-width="6" stroke-linecap="round" fill="none"/>`
    },
    party: {
      label: 'MOOD: PARTY HYPE',
      speech: 'DROP IT!! ★',
      svg: `
        <path d="M72 82 L75 91 L84 94 L75 97 L72 106 L69 97 L60 94 L69 91 Z" fill="#111111"/>
        <path d="M120 82 L123 91 L132 94 L123 97 L120 106 L117 97 L108 94 L117 91 Z" fill="#111111"/>
        <rect x="49" y="110" width="20" height="10" rx="5" fill="#FF4D9E"/>
        <rect x="123" y="110" width="20" height="10" rx="5" fill="#FF4D9E"/>
        <path d="M68 120 L124 120 Q96 154 68 120 Z" fill="#111111"/>
        <path d="M80 133 Q96 146 112 133 Z" fill="#CCFF00"/>`
    },
    crown: {
      label: 'MOOD: CROWN CHAMPION',
      speech: '#1 LISTENER!',
      svg: `
        <polygon points="72,46 84,26 96,42 108,26 120,46" fill="#FFD84D" stroke="#111111" stroke-width="5" stroke-linejoin="round"/>
        <circle cx="72" cy="96" r="11" fill="#111111"/>
        <circle cx="76" cy="92" r="4" fill="#FFD84D"/>
        <circle cx="120" cy="96" r="11" fill="#111111"/>
        <circle cx="124" cy="92" r="4" fill="#FFD84D"/>
        <rect x="49" y="111" width="19" height="9" rx="4.5" fill="#FF9DE2"/>
        <rect x="124" y="111" width="19" height="9" rx="4.5" fill="#FF9DE2"/>
        <path d="M74 122 L118 122 Q96 148 74 122 Z" fill="#111111"/>
        <path d="M85 133 Q96 142 107 133 Z" fill="#FF4D9E"/>`
    }
  };

  function setBounzyMood(moodKey) {
    const spec = BOUNZY_FACES[moodKey] || BOUNZY_FACES.wink;
    const face = document.getElementById('bounzyFace');
    const badge = document.getElementById('bounzyMoodBadge');
    const speech = document.getElementById('bounzySpeech');
    if (face) face.innerHTML = spec.svg;
    if (badge) badge.textContent = spec.label;
    if (speech) {
      speech.textContent = spec.speech;
      speech.style.transform = 'rotate(-5deg) scale(1.14)';
      setTimeout(() => { speech.style.transform = 'rotate(7deg) scale(1)'; }, 220);
    }
    document.querySelectorAll('#moodSwitcher .mood-chip').forEach(btn => {
      btn.classList.toggle('active', btn.dataset.mood === moodKey);
    });
  }

  let heroTapCount = 0;
  const heroTapArea = document.getElementById('heroBounzyTap');
  const heroWrap = document.getElementById('heroBounzyWrap');
  const moodKeys = Object.keys(BOUNZY_FACES);

  if (heroTapArea && heroWrap) {
    heroTapArea.addEventListener('click', (e) => {
      heroTapCount++;
      const nextMood = moodKeys[heroTapCount % moodKeys.length];
      setBounzyMood(nextMood);
      heroWrap.classList.add('spinning');
      burstConfetti(e.clientX, e.clientY, 22);
      setTimeout(() => heroWrap.classList.remove('spinning'), 460);
    });
  }

  document.querySelectorAll('#moodSwitcher .mood-chip').forEach(btn => {
    btn.addEventListener('click', (e) => {
      e.stopPropagation();
      setBounzyMood(btn.dataset.mood);
      const r = btn.getBoundingClientRect();
      burstConfetti(r.left + r.width / 2, r.top, 12);
    });
  });

  const floatingMsgs = [
    'TAP ME TO BOUNZE! ♫',
    '24-BIT FLAC READY! ⚡',
    'TRY TABLET SPLIT UI! 📲',
    'RIP THE REPLAY PACK! ✂',
    'FREE APK BELOW! ⬇'
  ];
  let floatIdx = 0;
  const floatBtn = document.getElementById('floatingBounzy');
  const floatMsg = document.getElementById('floatingBounzyMsg');
  if (floatBtn) {
    floatBtn.addEventListener('click', (e) => {
      floatIdx = (floatIdx + 1) % floatingMsgs.length;
      if (floatMsg) floatMsg.textContent = floatingMsgs[floatIdx];
      burstConfetti(e.clientX, e.clientY, 16);
    });
  }

  // ==================== 4. LIVE 13-SCREEN PHONE <-> TABLET SIMULATOR ====================
  const state = {
    device: 'phone',
    screen: 'nowplaying',
    isPlaying: true,
    vinylColor: false, // false = 180g Glossy Black, true = Album-Color Matched
    lyricLine: 1,
    karaokePct: 80
  };

  const SCREEN_CAPTIONS = {
    splash: '01 // INTERACTIVE KINETIC SPLASH · TAP BOUNZY TO SPIN',
    nowplaying: '02 // NOW PLAYING · 180G BLACK & ALBUM-COLOR VINYL + TABLET 2-PANE SPLIT',
    lyrics: '03 // TRI-LINE VOCAL SYNC LYRICS · INSTANT LOCAL-TRACK OFFSET LOCK',
    video: '04 // OFFICIAL MV THEATER · SMART AUDIO↔MV SWITCH + BORDERLESS PIP',
    library: '05 // LOCAL HI-RES LIBRARY · VINYL COLLECTOR SHELVES & SMART AUTO-SCAN',
    ythub: '06 // YOUTUBE MUSIC HUB · CHARTS, QUICK PICKS & INSTANT DOWNLOADS',
    catalog: '07 // ARTIST PROFILE & ALBUM VIEW · OFFICIAL MVS ONLY + 2-PANE ALBUM SPLIT',
    search: '08 // UNIFIED SMART SEARCH · LOCAL + YOUTUBE + TRACK VERSION GUARD',
    explore: '09 // EXPLORE STUDIO HUB · GLOBAL RADIO, LIVE TV, SONG RADAR & 12 GAMES',
    dsp: '10 // 10-BAND PARAMETRIC EQ & ZERO-ARTIFACT STUDIO KARAOKE DSP',
    widgets: '11 // 60+ NEO-BRUTAL THEMES · WCAG AUTO-CONTRAST & 36 LIVE HOME WIDGETS',
    replay: '12 // BOUNZE! REPLAY · POKÉMON TCG PACK TEAR & 5 SHAREABLE POSTERS',
    settings: '13 // POWER TOOLS · CHROMECAST STAGE, WEAR OS WATCH, TAG EDITOR & BACKUP'
  };

  const LYRIC_LINES = [
    { orig: 'Երբ գիշերը գալիս է մեղմ ու լուռ', pron: 'Yerb gishery galis e meghm u lur', tr: 'When the night arrives soft and quiet' },
    { orig: 'Լսում եմ քո ձայնը երազներիս մեջ', pron: 'Lsum em ko dzayny yerazneris mej', tr: 'I hear your voice inside my dreams' },
    { orig: 'Ամեն նոտա փայլում է աստղի պես', pron: 'Amen nota paylum e astghi pes', tr: 'Every single note shines just like a star' },
    { orig: 'Ու սիրտս պարում է ռիթմի տակ', pron: 'U sirts parum e ritmi tak', tr: 'And my heart moves softly to the rhythm' }
  ];

  function wrapTabletShell(activeNav, innerHtml) {
    if (state.device !== 'tablet') return innerHtml;
    const navItems = [
      ['library', '🎵 LIBRARY'],
      ['dsp', '🎚️ STUDIO DSP'],
      ['search', '🔎 SEARCH'],
      ['ythub', '▶ YT MUSIC'],
      ['explore', '🕹️ EXPLORE'],
      ['settings', '⚙️ SETTINGS']
    ];
    return `
      <div class="tablet-split-shell">
        <aside class="tablet-sidebar">
          <div style="display:flex;align-items:center;gap:8px;padding:7px 8px;border:2px solid #111;border-radius:11px;background:var(--lime);margin-bottom:4px;">
            <img src="assets/bounze-icon.png" alt="B" style="width:26px;height:26px;border-radius:7px;border:1.8px solid #111;" />
            <span style="font-family:var(--font-display);font-size:0.8rem;">BOUNZE!</span>
          </div>
          ${navItems.map(([k, lbl]) => `
            <button class="tablet-side-item ${activeNav === k ? 'active' : ''}" data-jump-screen="${k}">${lbl}</button>
          `).join('')}
          <div style="margin-top:auto;padding:8px;border:2px solid #111;border-radius:10px;background:var(--gold);font-family:var(--font-mono);font-size:0.64rem;font-weight:800;text-align:center;">
            🎲 DICE DROP READY
          </div>
        </aside>
        <div class="tablet-main-pane">${innerHtml}</div>
      </div>`;
  }

  function renderNowPlayingScreen() {
    const lpClass = state.vinylColor ? 'color-pressing' : 'black-pressing';
    const spinClass = state.isPlaying ? 'spinning' : '';
    const armClass = state.isPlaying ? '' : 'parked';

    const leftDeck = `
      <div style="display:flex;flex-direction:column;gap:10px;">
        <div style="display:flex;justify-content:space-between;align-items:center;">
          <span class="brutal-pill dark" style="font-size:0.62rem;">NOW PLAYING · VINYL</span>
          <div style="display:flex;gap:5px;">
            <button id="simToggleVinylColor" class="brutal-pill ${state.vinylColor ? 'gold' : 'lime'}" style="font-size:0.6rem;cursor:pointer;">
              ${state.vinylColor ? '● ALBUM COLOR LP' : '● 180G BLACK LP'}
            </button>
          </div>
        </div>

        <div class="sim-turntable">
          <div class="sim-vinyl-assembly">
            <div class="sim-sleeve">
              <span class="brutal-pill dark" style="font-size:0.55rem;padding:2px 6px;width:fit-content;">HI-RES FLAC</span>
              <div>
                <div style="font-family:var(--font-display);font-size:0.86rem;line-height:1.05;">MIDNIGHT ECHOES</div>
                <div style="font-family:var(--font-mono);font-size:0.6rem;font-weight:800;">SOLARIS · 24-BIT</div>
              </div>
            </div>
            <div class="sim-lp ${lpClass} ${spinClass}">
              <div class="sim-lp-sheen"></div>
              <div class="sim-lp-label"><div class="sim-spindle"></div></div>
            </div>
          </div>
          <div class="sim-tonearm ${armClass}"></div>
        </div>

        <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;">
          <div>
            <div style="font-family:var(--font-display);font-size:1.02rem;line-height:1.1;">Midnight Echoes (Studio Master)</div>
            <div style="font-family:var(--font-mono);font-size:0.68rem;font-weight:700;color:var(--ink-muted);">Solaris · Velvet Horizon (2026)</div>
          </div>
          <span class="brutal-pill pink" style="font-size:0.6rem;">♥ LIKED</span>
        </div>

        <div style="background:#111;color:var(--lime);font-family:var(--font-mono);font-size:0.62rem;font-weight:800;padding:5px 9px;border-radius:8px;text-align:center;">
          FLAC · 24-BIT · 96KHZ · 2,840 KBPS · 116 BPM · LOCAL
        </div>

        <!-- Waveform Scrubber -->
        <div>
          <div style="display:flex;gap:3px;align-items:flex-end;height:28px;">
            ${Array.from({ length: 24 }, (_, i) => {
              const h = 28 + ((i * 37) % 68);
              const done = i < 11;
              return `<span style="flex:1;height:${h}%;background:${done ? '#CCFF00' : '#D5D0C3'};border:1.4px solid #111;border-radius:3px;"></span>`;
            }).join('')}
          </div>
          <div style="display:flex;justify-content:space-between;font-family:var(--font-mono);font-size:0.62rem;font-weight:800;margin-top:3px;">
            <span>1:42</span><span>3:48</span>
          </div>
        </div>

        <!-- Transport Row -->
        <div style="display:flex;justify-content:center;align-items:center;gap:10px;">
          <button class="brutal-btn cream" style="padding:8px 12px;font-size:0.75rem;">⏮</button>
          <button id="simPlayPauseBtn" class="brutal-btn" style="padding:10px 22px;font-size:0.86rem;">
            ${state.isPlaying ? '⏸ PAUSE' : '▶ PLAY'}
          </button>
          <button class="brutal-btn cream" style="padding:8px 12px;font-size:0.75rem;">⏭</button>
        </div>
      </div>`;

    if (state.device === 'tablet') {
      // TRUE SPOTIFY / APPLE MUSIC 2-PANE SPLIT NOW PLAYING!
      const rightPanel = `
        <div class="app-card" style="display:flex;flex-direction:column;gap:10px;height:100%;">
          <div style="display:flex;gap:6px;">
            <span class="brutal-pill lime" style="flex:1;justify-content:center;font-size:0.64rem;">LIVE LYRICS</span>
            <span class="brutal-pill cream" style="flex:1;justify-content:center;font-size:0.64rem;">UP NEXT (18)</span>
            <span class="brutal-pill cream" style="flex:1;justify-content:center;font-size:0.64rem;">STUDIO DSP</span>
          </div>
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <span class="brutal-pill cyan" style="font-size:0.6rem;">3-LINE TRANSLATION ON</span>
            <span class="brutal-pill dark" style="font-size:0.6rem;">LOCAL SYNC: -12ms LOCK</span>
          </div>
          <div style="display:flex;flex-direction:column;gap:8px;flex:1;justify-content:center;">
            ${LYRIC_LINES.map((l, idx) => `
              <div class="lyric-row ${idx === state.lyricLine ? 'active' : ''}" data-lyric-idx="${idx}" style="cursor:pointer;">
                <div style="font-weight:800;font-size:0.82rem;">${l.orig}</div>
                <div class="lyric-pron">${l.pron}</div>
                <div class="lyric-trans">${l.tr}</div>
              </div>
            `).join('')}
          </div>
        </div>`;

      return `<div class="app-screen"><div class="split-2col">${leftDeck}${rightPanel}</div></div>`;
    }

    return `<div class="app-screen">${leftDeck}</div>`;
  }

  function renderScreenHtml() {
    switch (state.screen) {
      case 'splash':
        return `
          <div class="app-screen" style="background:var(--lime);justify-content:space-between;align-items:center;text-align:center;min-height:100%;">
            <div style="display:flex;width:100%;justify-content:space-between;">
              <span class="brutal-pill dark" style="font-size:0.62rem;">★ BOUNZE!</span>
              <span class="brutal-pill cream" style="font-size:0.62rem;">HI-FI 24-BIT · DSP</span>
            </div>
            <div style="display:flex;flex-direction:column;align-items:center;gap:14px;">
              <img src="assets/bounze-icon.png" alt="Splash" style="width:118px;height:118px;border-radius:28px;border:3.5px solid #111;box-shadow:6px 6px 0 #111;animation:bounzyHop 0.8s infinite alternate;" />
              <div style="display:flex;gap:4px;">
                ${['B','O','U','N','Z','E','!'].map((ch, i) => `
                  <span style="width:32px;height:40px;display:inline-flex;align-items:center;justify-content:center;font-family:var(--font-display);font-size:1.1rem;border:2.2px solid #111;border-radius:8px;box-shadow:2.5px 2.5px 0 #111;background:${i%2===0?'#111':['#FF4D9E','#7CD4FF','#FFD84D','#FFFDF5'][i%4]};color:${i%2===0?'#CCFF00':'#111'};">${ch}</span>
                `).join('')}
              </div>
              <span class="brutal-pill dark" style="font-size:0.62rem;">FEEL EVERY BEAT · HEAR EVERY WORD</span>
            </div>
            <div style="width:100%;">
              <div style="display:flex;justify-content:space-between;font-family:var(--font-mono);font-size:0.64rem;font-weight:800;margin-bottom:5px;">
                <span>DROP THE BEAT — LET'S BOUNZE!</span><span>100%</span>
              </div>
              <div style="display:flex;gap:3px;background:#111;padding:4px;border-radius:9px;">
                ${Array.from({ length: 14 }, (_, i) => `<span style="flex:1;height:14px;border-radius:3px;background:${i>10?'#FF4D9E':i>7?'#FFD84D':i>3?'#7CD4FF':'#CCFF00'};"></span>`).join('')}
              </div>
            </div>
          </div>`;

      case 'nowplaying':
        return renderNowPlayingScreen();

      case 'lyrics':
        return `
          <div class="app-screen" style="background:#11131C;color:#fff;min-height:100%;">
            <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:6px;">
              <span class="brutal-pill lime" style="font-size:0.62rem;">TRI-LINE VOCAL SYNC · AR → EN</span>
              <span class="brutal-pill cyan" style="font-size:0.62rem;">PCM OFFSET LOCKED: +4.20s → 0ms</span>
            </div>
            <div style="display:flex;flex-direction:column;gap:9px;margin:6px 0;">
              ${LYRIC_LINES.map((l, idx) => `
                <div class="lyric-row ${idx === state.lyricLine ? 'active' : ''}" data-lyric-idx="${idx}" style="cursor:pointer;">
                  <div style="font-weight:800;font-size:0.88rem;">${l.orig}</div>
                  <div class="lyric-pron">${l.pron}</div>
                  <div class="lyric-trans">${l.tr}</div>
                </div>
              `).join('')}
            </div>
            <div class="app-card gold" style="color:#111;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;margin-top:auto;">
              <span style="font-family:var(--font-mono);font-size:0.68rem;font-weight:800;">🎤 STUDIO KARAOKE VOCAL REMOVER: ${state.karaokePct}%</span>
              <div style="display:flex;gap:5px;">
                <button class="brutal-pill cream" style="font-size:0.6rem;cursor:pointer;" data-jump-screen="dsp">TUNE DSP</button>
                <button class="brutal-pill dark" style="font-size:0.6rem;cursor:pointer;" id="simNextLyric">NEXT LINE ▸</button>
              </div>
            </div>
          </div>`;

      case 'video':
        return `
          <div class="app-screen" style="background:#0C0D14;color:#fff;min-height:100%;">
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <span class="brutal-pill pink" style="font-size:0.62rem;">OFFICIAL MUSIC VIDEO</span>
              <div style="display:flex;gap:6px;">
                <span class="brutal-pill gold" style="font-size:0.62rem;">▣ BORDERLESS PIP</span>
                <button class="brutal-pill lime" style="font-size:0.62rem;cursor:pointer;" data-jump-screen="nowplaying">♫ SWITCH TO OFFICIAL AUDIO</button>
              </div>
            </div>
            <div style="position:relative;border-radius:16px;border:3px solid #CCFF00;background:linear-gradient(135deg,#1D1138,#FF4D9E 55%,#7CD4FF);aspect-ratio:16/9;display:flex;flex-direction:column;justify-content:space-between;padding:14px;box-shadow:5px 5px 0 #CCFF00;">
              <div style="display:flex;justify-content:space-between;">
                <span class="brutal-pill dark" style="font-size:0.6rem;">HD 1080P · AD-FREE</span>
                <span class="brutal-pill dark" style="font-size:0.6rem;">LIVE VIDEO VOCAL SYNC</span>
              </div>
              <div style="text-align:center;">
                <div style="width:52px;height:52px;margin:0 auto;border-radius:50%;background:var(--lime);border:3px solid #111;color:#111;display:flex;align-items:center;justify-content:center;font-size:1.25rem;font-weight:900;">▶</div>
              </div>
              <div style="background:rgba(17,17,17,0.88);border:2px solid #CCFF00;border-radius:10px;padding:6px 10px;text-align:center;font-family:var(--font-mono);font-size:0.72rem;color:#CCFF00;font-weight:800;">
                ♪ I hear your voice inside my dreams ♪
              </div>
            </div>
            <div class="app-card dark" style="border-color:#7CD4FF;">
              <div style="font-family:var(--font-display);font-size:0.95rem;">Smart Audio ↔ Official MV Routing</div>
              <div style="font-size:0.78rem;color:#CBD5E1;margin-top:4px;">
                Audio mode streams lossless studio Official Audio; Video mode switches smartly to the Official MV — while manually selected unofficial YouTube uploads stay strictly locked!
              </div>
            </div>
          </div>`;

      case 'library':
        return wrapTabletShell('library', `
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:6px;">
            <div>
              <div style="font-family:var(--font-display);font-size:1.15rem;">MY SOUND VAULT</div>
              <div style="font-family:var(--font-mono);font-size:0.66rem;color:var(--ink-muted);font-weight:800;">482 LOCAL TRACKS · 68% HI-RES FLAC</div>
            </div>
            <span class="brutal-pill lime" style="font-size:0.62rem;">+ SMART SCAN</span>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <span class="brutal-pill dark" style="font-size:0.62rem;">ALL TRACKS</span>
            <span class="brutal-pill gold" style="font-size:0.62rem;">ALBUMS</span>
            <span class="brutal-pill cyan" style="font-size:0.62rem;">VINYL SHELVES</span>
            <span class="brutal-pill pink" style="font-size:0.62rem;">FOLDERS</span>
            <span class="brutal-pill lilac" style="font-size:0.62rem;">PLAYLISTS</span>
          </div>
          <div style="display:grid;grid-template-columns:repeat(${state.device === 'tablet' ? 4 : 2},1fr);gap:9px;">
            ${[
              ['Velvet Horizon', 'FLAC 24-bit', '#CCFF00'],
              ['Neon Ballads', 'ALAC Lossless', '#FF9DE2'],
              ['Yerevan Nights', 'WAV Studio', '#7CD4FF'],
              ['Midnight Vinyl', 'FLAC 96kHz', '#FFD84D']
            ].map(([t, sub, bg]) => `
              <div class="app-card" style="background:${bg};padding:9px;cursor:pointer;" data-jump-screen="nowplaying">
                <div style="aspect-ratio:1;border-radius:9px;border:2px solid #111;background:#111;color:${bg};display:flex;align-items:center;justify-content:center;font-family:var(--font-display);font-size:1.2rem;margin-bottom:7px;">♫</div>
                <div style="font-weight:800;font-size:0.78rem;line-height:1.15;">${t}</div>
                <div style="font-family:var(--font-mono);font-size:0.62rem;font-weight:700;">${sub}</div>
              </div>
            `).join('')}
          </div>
        `);

      case 'ythub':
        return wrapTabletShell('ythub', `
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <span class="brutal-pill pink" style="font-size:0.64rem;">▶ YOUTUBE MUSIC HUB</span>
            <span class="brutal-pill dark" style="font-size:0.62rem;">OFFLINE DOWNLOADS READY</span>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            ${['TRENDING','ENERGIZE','CHILL','FOCUS','PARTY','WORKOUT'].map((m,i)=>`<span class="brutal-pill ${i===0?'lime':'cream'}" style="font-size:0.6rem;">${m}</span>`).join('')}
          </div>
          <div class="app-card dark" style="background:linear-gradient(135deg,#171928,#2E1740);display:flex;justify-content:space-between;align-items:center;gap:10px;">
            <div>
              <span class="brutal-pill lime" style="font-size:0.58rem;">GLOBAL #1 PICK</span>
              <div style="font-family:var(--font-display);font-size:1rem;margin-top:5px;">Golden Hour Sessions</div>
              <div style="font-family:var(--font-mono);font-size:0.65rem;color:#7CD4FF;">OFFICIAL AUDIO · 24M PLAYS</div>
            </div>
            <button class="brutal-btn" style="padding:8px 14px;font-size:0.72rem;" data-jump-screen="catalog">OPEN ALBUM ▸</button>
          </div>
          <div style="display:grid;grid-template-columns:repeat(${state.device === 'tablet' ? 3 : 2},1fr);gap:8px;">
            ${[
              ['Top Global 50', 'Charts', '#FFD84D'],
              ['Official MVs', 'HD Video', '#7CD4FF'],
              ['Offline Vault', 'MP3 / MP4', '#8CFF9B']
            ].map(([t, s, c]) => `
              <div class="app-card" style="background:${c};padding:10px;">
                <div style="font-family:var(--font-display);font-size:0.84rem;">${t}</div>
                <div style="font-family:var(--font-mono);font-size:0.64rem;font-weight:800;">${s}</div>
              </div>
            `).join('')}
          </div>
        `);

      case 'catalog':
        return wrapTabletShell('ythub', state.device === 'tablet' ? `
          <div class="split-2col" style="grid-template-columns:0.38fr 0.62fr;">
            <div style="display:flex;flex-direction:column;gap:9px;">
              <div style="aspect-ratio:1;border-radius:14px;border:2.6px solid #111;box-shadow:4px 4px 0 #111;background:linear-gradient(135deg,#FF4D9E,#FFD84D,#7CD4FF);display:flex;align-items:flex-end;padding:12px;">
                <span class="brutal-pill dark" style="font-size:0.6rem;">DELUXE EDITION · 2026</span>
              </div>
              <div style="font-family:var(--font-display);font-size:1.05rem;line-height:1.1;">VELVET HORIZON</div>
              <span class="brutal-pill dark" style="color:#7CD4FF;width:fit-content;font-size:0.64rem;">SOLARIS (VERIFIED) ▸</span>
              <div style="display:flex;gap:6px;">
                <button class="brutal-btn" style="flex:1;padding:8px;font-size:0.68rem;" data-jump-screen="nowplaying">▶ PLAY ALL</button>
                <button class="brutal-btn gold" style="flex:1;padding:8px;font-size:0.68rem;">🔀 SHUFFLE</button>
              </div>
            </div>
            <div style="display:flex;flex-direction:column;gap:7px;">
              <div style="font-family:var(--font-mono);font-size:0.68rem;font-weight:800;">2-PANE SPLIT ALBUM TRACKLIST (STRICT VERSION MATCH)</div>
              ${[
                ['01', 'Midnight Echoes', '3:48'],
                ['02', 'Paper Stars (Live Session)', '4:12'],
                ['03', 'Neon Boulevard', '3:25'],
                ['04', 'Velvet Horizon (Acoustic)', '4:01'],
                ['05', 'Afterglow Finale', '3:54']
              ].map(([n, title, dur]) => `
                <div class="app-card" style="padding:8px 11px;display:flex;align-items:center;gap:10px;cursor:pointer;" data-jump-screen="nowplaying">
                  <span style="font-family:var(--font-mono);font-weight:800;font-size:0.72rem;color:var(--ink-muted);">${n}</span>
                  <div style="flex:1;font-weight:800;font-size:0.8rem;">${title}</div>
                  <span style="font-family:var(--font-mono);font-size:0.68rem;font-weight:700;">${dur}</span>
                </div>
              `).join('')}
              <span class="brutal-pill pink" style="width:fit-content;font-size:0.6rem;margin-top:4px;">★ OFFICIAL MUSIC VIDEOS ONLY (NO FAN REUPLOADS)</span>
            </div>
          </div>
        ` : `
          <div style="display:flex;gap:12px;align-items:center;">
            <div style="width:94px;height:94px;flex-shrink:0;border-radius:14px;border:2.5px solid #111;box-shadow:3px 3px 0 #111;background:linear-gradient(135deg,#FF4D9E,#FFD84D,#7CD4FF);"></div>
            <div style="display:flex;flex-direction:column;gap:5px;">
              <div style="font-family:var(--font-display);font-size:1rem;">VELVET HORIZON</div>
              <span class="brutal-pill dark" style="color:#7CD4FF;font-size:0.62rem;width:fit-content;">SOLARIS ▸</span>
              <div style="font-family:var(--font-mono);font-size:0.64rem;font-weight:800;color:var(--ink-muted);">2026 · 12 TRACKS · 3 OFFICIAL MVS</div>
            </div>
          </div>
          <div style="display:flex;gap:8px;">
            <button class="brutal-btn" style="flex:1;padding:8px;font-size:0.7rem;" data-jump-screen="nowplaying">▶ PLAY ALL</button>
            <button class="brutal-btn gold" style="flex:1;padding:8px;font-size:0.7rem;">🔀 SHUFFLE</button>
          </div>
          ${[
            ['01', 'Midnight Echoes', '3:48'],
            ['02', 'Paper Stars (Live Session)', '4:12'],
            ['03', 'Neon Boulevard', '3:25'],
            ['04', 'Velvet Horizon (Acoustic)', '4:01']
          ].map(([n, title, dur]) => `
            <div class="app-card" style="padding:8px 10px;display:flex;align-items:center;gap:9px;cursor:pointer;" data-jump-screen="nowplaying">
              <span style="font-family:var(--font-mono);font-weight:800;font-size:0.7rem;color:var(--ink-muted);">${n}</span>
              <div style="flex:1;font-weight:800;font-size:0.78rem;">${title}</div>
              <span style="font-family:var(--font-mono);font-size:0.65rem;">${dur}</span>
            </div>
          `).join('')}
        `);

      case 'search':
        return wrapTabletShell('search', `
          <div class="app-card" style="display:flex;align-items:center;gap:8px;padding:9px 12px;">
            <span>🔎</span>
            <span style="font-family:var(--font-mono);font-size:0.74rem;font-weight:800;">"Midnight Echoes Live Version"</span>
            <span class="brutal-pill lime" style="margin-left:auto;font-size:0.58rem;">VERSION GUARD ON</span>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <span class="brutal-pill dark" style="font-size:0.6rem;">ALL</span>
            <span class="brutal-pill lime" style="font-size:0.6rem;">SONGS</span>
            <span class="brutal-pill cyan" style="font-size:0.6rem;">ARTISTS</span>
            <span class="brutal-pill gold" style="font-size:0.6rem;">ALBUMS</span>
            <span class="brutal-pill pink" style="font-size:0.6rem;">VIDEOS</span>
          </div>
          <div class="app-card cyan" style="display:flex;justify-content:space-between;align-items:center;gap:10px;">
            <div>
              <div style="font-family:var(--font-display);font-size:0.92rem;">Midnight Echoes (Live)</div>
              <div style="font-family:var(--font-mono);font-size:0.65rem;font-weight:800;">EXACT LIVE MATCH · OFFICIAL AUDIO</div>
            </div>
            <button class="brutal-btn" style="padding:7px 12px;font-size:0.68rem;" data-jump-screen="nowplaying">▶ PLAY</button>
          </div>
          <div class="app-card" style="display:flex;justify-content:space-between;align-items:center;">
            <div>
              <div style="font-weight:800;font-size:0.84rem;">Solaris · Verified Artist Profile</div>
              <div style="font-family:var(--font-mono);font-size:0.64rem;color:var(--ink-muted);">4 Albums · 18 Singles · Official MVs</div>
            </div>
            <button class="brutal-btn gold" style="padding:6px 11px;font-size:0.66rem;" data-jump-screen="catalog">VIEW ▸</button>
          </div>
        `);

      case 'explore':
        return wrapTabletShell('explore', `
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <span class="brutal-pill dark" style="font-size:0.64rem;">EXPLORE STUDIO HUB</span>
            <span class="brutal-pill pink" style="font-size:0.62rem;">12 ARCADE GAMES</span>
          </div>
          <div style="display:grid;grid-template-columns:repeat(${state.device === 'tablet' ? 3 : 2},1fr);gap:9px;">
            ${[
              ['📻 LIVE RADIO', 'Global Stations + Live Lyrics', '#CCFF00'],
              ['📺 LIVE TV', 'Music Channels + PiP', '#7CD4FF'],
              ['📡 SONG RADAR', 'Instant Shazam-Style ID', '#FFD84D'],
              ['🕹️ 12 GAMES', 'Beat Tap, Rhythm Drop, Quiz', '#FF9DE2'],
              ['📊 STATS', '24h Clock & Top Artists', '#C7B8FF'],
              ['🎁 REPLAY', 'PTCGP Booster Pack', '#8CFF9B']
            ].map(([t, s, c]) => `
              <div class="app-card" style="background:${c};padding:11px;cursor:pointer;" ${t.includes('REPLAY') ? 'data-jump-screen="replay"' : ''}>
                <div style="font-family:var(--font-display);font-size:0.86rem;">${t}</div>
                <div style="font-family:var(--font-mono);font-size:0.62rem;font-weight:800;margin-top:4px;">${s}</div>
              </div>
            `).join('')}
          </div>
        `);

      case 'dsp':
        return wrapTabletShell('dsp', `
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <span class="brutal-pill dark" style="font-size:0.64rem;">10-BAND STUDIO DSP</span>
            <span class="brutal-pill lime" style="font-size:0.62rem;">32-BIT FLOAT ENGINE</span>
          </div>
          <div class="app-card dark" style="padding:12px;">
            <div style="display:grid;grid-template-columns:repeat(10,1fr);gap:5px;align-items:flex-end;height:112px;">
              ${[76, 84, 62, 54, 48, 58, 72, 80, 68, 74].map((v, i) => `
                <div style="display:flex;flex-direction:column;align-items:center;height:100%;justify-content:flex-end;gap:4px;">
                  <div style="width:100%;height:${v}%;background:${i<3?'#FF4D9E':i<7?'#CCFF00':'#7CD4FF'};border-radius:4px;border:1.5px solid #111;"></div>
                  <span style="font-family:var(--font-mono);font-size:0.52rem;color:#CBD5E1;">${['31','62','125','250','500','1K','2K','4K','8K','16K'][i]}</span>
                </div>
              `).join('')}
            </div>
          </div>
          <div class="app-card pink" style="display:flex;flex-direction:column;gap:7px;">
            <div style="display:flex;justify-content:space-between;font-family:var(--font-mono);font-size:0.7rem;font-weight:800;">
              <span>🎤 STUDIO KARAOKE VOCAL REMOVER</span>
              <span id="simKaraokeVal">${state.karaokePct}%</span>
            </div>
            <input id="simKaraokeSlider" type="range" min="0" max="100" value="${state.karaokePct}" style="width:100%;accent-color:#111;" />
            <div style="font-size:0.72rem;font-weight:700;">Crystal-clear instrumentals · Zero muffled sound · Zero robotic artifacts</div>
          </div>
        `);

      case 'widgets':
        return wrapTabletShell('settings', `
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <span class="brutal-pill dark" style="font-size:0.64rem;">THEMES &amp; 36 HOME WIDGETS</span>
            <span class="brutal-pill gold" style="font-size:0.62rem;">WCAG AUTO-CONTRAST</span>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            ${[
              ['PAPER GRID', '#FAF7F0'],
              ['ACID LIME', '#CCFF00'],
              ['BUBBLEGUM', '#FF9DE2'],
              ['OBSIDIAN', '#141520'],
              ['DYNAMIC ART', '#7CD4FF']
            ].map(([name, bg]) => `
              <span class="brutal-pill" style="background:${bg};color:${bg==='#141520'?'#CCFF00':'#111'};font-size:0.6rem;">${name}</span>
            `).join('')}
          </div>
          <div style="display:grid;grid-template-columns:repeat(${state.device === 'tablet' ? 2 : 1},1fr);gap:9px;">
            <div class="app-card lime" style="display:flex;align-items:center;gap:10px;">
              <img src="assets/bounze-icon.png" alt="W" style="width:48px;height:48px;border-radius:11px;border:2px solid #111;" />
              <div style="flex:1;">
                <div style="font-family:var(--font-display);font-size:0.84rem;">Midnight Echoes</div>
                <div style="font-family:var(--font-mono);font-size:0.62rem;font-weight:800;">SOLARIS · 4×2 STUDIO WIDGET</div>
              </div>
              <span class="brutal-pill dark" style="font-size:0.68rem;">⏮ ⏸ ⏭</span>
            </div>
            <div class="app-card dark" style="display:flex;align-items:center;justify-content:space-between;">
              <div>
                <div style="font-family:var(--font-display);font-size:0.84rem;color:#CCFF00;">VINYL GLANCE WIDGET</div>
                <div style="font-family:var(--font-mono);font-size:0.62rem;color:#CBD5E1;">DIRECT PLAY/PAUSE BUTTONS</div>
              </div>
              <div style="width:44px;height:44px;border-radius:50%;background:#090A0D;border:2px solid #CCFF00;display:flex;align-items:center;justify-content:center;">
                <div style="width:14px;height:14px;border-radius:50%;background:#FF4D9E;"></div>
              </div>
            </div>
          </div>
        `);

      case 'replay':
        return `
          <div class="app-screen" style="background:var(--gold);align-items:center;justify-content:center;text-align:center;min-height:100%;">
            <span class="brutal-pill dark" style="font-size:0.64rem;">ROYAL GOLD GALA · 2026 REPLAY</span>
            <div style="font-family:var(--font-display);font-size:1.3rem;line-height:1.05;">4,280 REAL MINUTES<br/>612 PLAYS · 88% HI-RES</div>
            <div class="app-card" style="width:100%;max-width:340px;display:flex;align-items:center;gap:12px;text-align:left;">
              <img src="assets/bounze-icon.png" alt="Bounzy" style="width:58px;height:58px;border-radius:14px;border:2.4px solid #111;" />
              <div>
                <div style="font-family:var(--font-display);font-size:0.9rem;">#1 ANTHEM · MIDNIGHT ECHOES</div>
                <div style="font-family:var(--font-mono);font-size:0.65rem;font-weight:800;color:var(--ink-muted);">5 SHAREABLE 1080×1920 CARDS + 30FPS MP4</div>
              </div>
            </div>
            <a href="#replay-pack" class="brutal-btn" style="font-size:0.75rem;padding:10px 18px;">✂ TRY LIVE PTCGP PACK RIP BELOW ↓</a>
          </div>`;

      default:
        return wrapTabletShell('settings', `
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <span class="brutal-pill dark" style="font-size:0.64rem;">POWER TOOLS &amp; ECOSYSTEM</span>
            <span class="brutal-pill cyan" style="font-size:0.62rem;">ALL UNLOCKED</span>
          </div>
          <div style="display:grid;grid-template-columns:repeat(${state.device === 'tablet' ? 2 : 1},1fr);gap:8px;">
            ${[
              ['📺 CHROMECAST TV STAGE', 'Mirror active visual stages & live lyrics to TV', '#CCFF00'],
              ['⌚ WEAR OS WATCH SYNC', 'Wrist transport, album art & quick queue', '#7CD4FF'],
              ['🏷️ FULL TAG & LRC EDITOR', 'Edit ID3/FLAC tags, covers & synced timestamps', '#FFD84D'],
              ['☁️ BACKUP & SLEEP TIMER', 'Export/restore playlists, stats, Pomodoro & A-B Loop', '#FF9DE2']
            ].map(([t, s, c]) => `
              <div class="app-card" style="background:${c};padding:10px;">
                <div style="font-family:var(--font-display);font-size:0.84rem;">${t}</div>
                <div style="font-size:0.74rem;font-weight:700;margin-top:3px;">${s}</div>
              </div>
            `).join('')}
          </div>
        `);
    }
  }

  function renderSimulator() {
    const frame = document.getElementById('deviceFrame');
    const viewport = document.getElementById('deviceViewport');
    const caption = document.getElementById('activeScreenCaption');
    if (!frame || !viewport) return;

    frame.classList.toggle('mode-phone', state.device === 'phone');
    frame.classList.toggle('mode-tablet', state.device === 'tablet');
    if (caption) caption.textContent = SCREEN_CAPTIONS[state.screen] || '';

    viewport.innerHTML = renderScreenHtml();

    // Wire interactive controls inside the rendered screen
    const toggleVinylBtn = document.getElementById('simToggleVinylColor');
    if (toggleVinylBtn) {
      toggleVinylBtn.addEventListener('click', () => {
        state.vinylColor = !state.vinylColor;
        renderSimulator();
      });
    }
    const playPauseBtn = document.getElementById('simPlayPauseBtn');
    if (playPauseBtn) {
      playPauseBtn.addEventListener('click', () => {
        state.isPlaying = !state.isPlaying;
        renderSimulator();
      });
    }
    const nextLyrBtn = document.getElementById('simNextLyric');
    if (nextLyrBtn) {
      nextLyrBtn.addEventListener('click', () => {
        state.lyricLine = (state.lyricLine + 1) % LYRIC_LINES.length;
        renderSimulator();
      });
    }
    viewport.querySelectorAll('[data-lyric-idx]').forEach(el => {
      el.addEventListener('click', () => {
        state.lyricLine = Number(el.dataset.lyricIdx) || 0;
        renderSimulator();
      });
    });
    viewport.querySelectorAll('[data-jump-screen]').forEach(el => {
      el.addEventListener('click', () => {
        selectScreen(el.dataset.jumpScreen);
      });
    });
    const kSlider = document.getElementById('simKaraokeSlider');
    const kVal = document.getElementById('simKaraokeVal');
    if (kSlider) {
      kSlider.addEventListener('input', () => {
        state.karaokePct = Number(kSlider.value);
        if (kVal) kVal.textContent = `${state.karaokePct}%`;
      });
    }
  }

  function selectScreen(screenKey) {
    state.screen = screenKey;
    document.querySelectorAll('#screenPills .screen-pill').forEach(btn => {
      btn.classList.toggle('active', btn.dataset.screen === screenKey);
    });
    renderSimulator();
  }

  document.querySelectorAll('#screenPills .screen-pill').forEach(btn => {
    btn.addEventListener('click', () => selectScreen(btn.dataset.screen));
  });

  document.querySelectorAll('.device-btn').forEach(btn => {
    btn.addEventListener('click', () => {
      state.device = btn.dataset.device;
      document.querySelectorAll('.device-btn').forEach(b => b.classList.toggle('active', b === btn));
      renderSimulator();
    });
  });

  // Gentle auto-advance lyrics highlight when viewing Now Playing (Tablet) or Lyrics
  setInterval(() => {
    if (state.isPlaying && (state.screen === 'lyrics' || (state.screen === 'nowplaying' && state.device === 'tablet'))) {
      state.lyricLine = (state.lyricLine + 1) % LYRIC_LINES.length;
      renderSimulator();
    }
  }, 3400);

  // ==================== 5. PLAYABLE POKÉMON TCG POCKET PACK RIP ====================
  const packEl = document.getElementById('ptcgpPack');
  const resetPackBtn = document.getElementById('btnResetPack');
  let packDragStartX = null;

  function ripPack(clientX, clientY) {
    if (!packEl || packEl.classList.contains('ripped')) return;
    packEl.classList.add('ripped');
    const rect = packEl.getBoundingClientRect();
    burstConfetti(clientX || (rect.left + rect.width / 2), clientY || (rect.top + 60), 28);
  }

  if (packEl) {
    packEl.addEventListener('click', (e) => ripPack(e.clientX, e.clientY));
    packEl.addEventListener('pointerdown', (e) => { packDragStartX = e.clientX; });
    packEl.addEventListener('pointermove', (e) => {
      if (packDragStartX !== null && e.clientX - packDragStartX > 48) {
        packDragStartX = null;
        ripPack(e.clientX, e.clientY);
      }
    });
    packEl.addEventListener('pointerup', () => { packDragStartX = null; });
  }

  if (resetPackBtn && packEl) {
    resetPackBtn.addEventListener('click', () => {
      packEl.classList.remove('ripped');
    });
  }

  // ==================== 6. SCROLL REVEAL ANIMATIONS ====================
  const io = new IntersectionObserver((entries) => {
    entries.forEach(entry => {
      if (entry.isIntersecting) {
        entry.target.classList.add('visible');
        io.unobserve(entry.target);
      }
    });
  }, { threshold: 0.12 });

  document.querySelectorAll('.reveal').forEach(el => io.observe(el));

  // Boot!
  renderSimulator();
  loadLatestReleaseApk();
})();
