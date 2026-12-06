/* BOUNZE! Interactive Neo-Brutalist Showcase Script */

(() => {
  const REPO = 'minjeuuu/Bounze';
  const FALLBACK_URL = `https://github.com/${REPO}/releases/latest`;

  const KINETIC_WORDS = [
    { text: 'BOUNZE!', bg: '#CCFF00' },
    { text: 'SING LOUD.', bg: '#FF9DE2' },
    { text: 'LOCK SYNC.', bg: '#7CD4FF' },
    { text: 'THROW BEATS.', bg: '#FFD84D' },
    { text: 'SPIN VINYL.', bg: '#C7B8FF' }
  ];

  const VIBES = [
    {
      id: 'hype',
      label: 'HYPE POP',
      code: 'POP',
      mood: 'DANCING_GROOVE',
      accent: '#CCFF00',
      spinSec: 3.6,
      lyric: 'Feel the bass kick right through the floor'
    },
    {
      id: 'ballad',
      label: 'SAD BALLAD',
      code: 'CRY',
      mood: 'EMOTIONAL_TEARS',
      accent: '#7CD4FF',
      spinSec: 8.2,
      lyric: 'Still holding onto every quiet midnight echo'
    },
    {
      id: 'rock',
      label: 'ROCK STAGE',
      code: 'ROCK',
      mood: 'DRUMMER_BEAT',
      accent: '#FF5A36',
      spinSec: 2.6,
      lyric: 'Turn the amps up till the ceiling shakes tonight'
    },
    {
      id: 'karaoke',
      label: 'KARAOKE',
      code: 'KTV',
      mood: 'SINGING_KARAOKE',
      accent: '#FF9DE2',
      spinSec: 4.5,
      lyric: 'Zero center vocals, crystal stereo instrumental'
    },
    {
      id: 'club',
      label: 'DJ CLUB',
      code: 'MIX',
      mood: 'DJ_SCRATCH',
      accent: '#FFD84D',
      spinSec: 3.1,
      lyric: 'Spinning live crossfades across the Wi-Fi room'
    },
    {
      id: 'lofi',
      label: 'ZEN LO-FI',
      code: 'ZEN',
      mood: 'SLEEPY_ZZZ',
      accent: '#C7B8FF',
      spinSec: 9.4,
      lyric: 'Soft rain, warm tape hiss, focus timer locked'
    }
  ];

  const PLAYGROUND_MOODS = [
    { id: 'DANCING_GROOVE', label: 'Dance', bg: '#CCFF00' },
    { id: 'SINGING_KARAOKE', label: 'Karaoke', bg: '#FF9DE2' },
    { id: 'DRUMMER_BEAT', label: 'Rock Drums', bg: '#FF785A' },
    { id: 'EMOTIONAL_TEARS', label: 'Sad Ballad', bg: '#7CD4FF' },
    { id: 'DJ_SCRATCH', label: 'DJ Scratch', bg: '#FFD84D' },
    { id: 'BREAKDANCE_SPIN', label: 'Breakdance', bg: '#CCFF00' },
    { id: 'SYNTH_KEYTAR', label: 'Synth Solo', bg: '#FF9DE2' },
    { id: 'DISCO_FEVER', label: 'Disco Fever', bg: '#FFD84D' },
    { id: 'CROWN_CHAMPION', label: 'Champion', bg: '#FFD84D' },
    { id: 'SHADES_COOL', label: 'Shades Cool', bg: '#B7F0B1' },
    { id: 'HEART_EYES_LOVE', label: 'Heart Eyes', bg: '#FF9DE2' },
    { id: 'SLEEPY_ZZZ', label: 'Lo-Fi Sleep', bg: '#C7B8FF' }
  ];

  const APP_ICONS = [
    { id: 'acid_wink', name: 'Acid Wink', desc: 'Headphone winking Bounzy' },
    { id: 'pink_pop', name: 'Pink Pop', desc: 'Heart-eyes pop star & stage mic' },
    { id: 'cyan_wave', name: 'Cyan Wave', desc: 'Live spectrum wave monitor' },
    { id: 'obsidian', name: 'Obsidian', desc: 'Stealth neon-outline visor' },
    { id: 'poster_gold', name: 'Poster Gold', desc: 'Crowned brutalist poster stamp' },
    { id: 'matcha', name: 'Matcha', desc: 'Zen leaf sprout & warm lo-fi cup' },
    { id: 'lavender', name: 'Lavender', desc: 'Crescent moon & dream cloud' },
    { id: 'coral', name: 'Coral', desc: 'Retro stereo cassette deck' },
    { id: 'vinyl', name: 'Vinyl', desc: 'LP vinyl grooves & tonearm' },
    { id: 'cyber', name: 'Cyber', desc: 'Glitch visor & circuit nodes' },
    { id: 'chrome', name: 'Chrome', desc: 'Y2K liquid chrome star orb' },
    { id: 'cherry', name: 'Cherry', desc: 'Twin musical-note cherries' },
    { id: 'studio', name: 'Studio', desc: '3-channel tactile mixer console' },
    { id: 'radio', name: 'Radio', desc: 'Pocket FM radio & antenna' },
    { id: 'volt', name: 'Volt', desc: 'High-voltage acid lightning bolt' },
    { id: 'note', name: 'Note', desc: 'Chunky double beamed note stamp' }
  ];

  let isDark = false;
  let isSpinning = true;
  let activeVibeIdx = 0;
  let activePlayMoodIdx = 0;
  let activeIconId = 'acid_wink';
  let kineticIdx = 0;

  const root = document.documentElement;
  const themeToggleBtn = document.getElementById('themeToggleBtn');
  const kineticFlipWord = document.getElementById('kineticFlipWord');
  const heroBounzy = document.getElementById('heroBounzy');
  const playgroundBounzy = document.getElementById('playgroundBounzy');
  const creatorBounzy = document.getElementById('creatorBounzy');
  const heroQuip = document.getElementById('heroQuip');
  const vinylDisc = document.getElementById('vinylDisc');
  const vinylLabel = document.getElementById('vinylLabel');
  const vinylCode = document.getElementById('vinylCode');
  const tonearm = document.getElementById('tonearm');
  const deckSpinBtn = document.getElementById('deckSpinBtn');
  const deckSpinLabel = document.getElementById('deckSpinLabel');
  const deckLyricLine = document.getElementById('deckLyricLine');
  const deckEqBars = document.getElementById('deckEqBars');
  const vibePads = document.getElementById('vibePads');
  const playgroundStage = document.getElementById('playgroundStage');
  const playgroundMoodCode = document.getElementById('playgroundMoodCode');
  const playgroundQuip = document.getElementById('playgroundQuip');
  const playgroundMoodGrid = document.getElementById('playgroundMoodGrid');
  const pokeBounzyBtn = document.getElementById('pokeBounzyBtn');
  const iconsGrid = document.getElementById('iconsGrid');
  const previewBigIcon = document.getElementById('previewBigIcon');
  const activeIconName = document.getElementById('activeIconName');
  const activeIconDesc = document.getElementById('activeIconDesc');
  const deckBrandIcon = document.getElementById('deckBrandIcon');
  const footerIcon = document.getElementById('footerIcon');
  const siteFavicon = document.getElementById('siteFavicon');

  function applyTheme(darkMode) {
    isDark = !!darkMode;
    root.setAttribute('data-theme', isDark ? 'dark' : 'light');
    try {
      localStorage.setItem('bounze_site_theme', isDark ? 'dark' : 'light');
    } catch (_) {}
    if (window.BounzyEngine) {
      if (creatorBounzy) window.BounzyEngine.update(creatorBounzy, { dark: isDark });
    }
  }

  function initTheme() {
    let saved = null;
    try {
      saved = localStorage.getItem('bounze_site_theme');
    } catch (_) {}
    applyTheme(saved === 'dark');
    if (themeToggleBtn) {
      themeToggleBtn.addEventListener('click', () => applyTheme(!isDark));
    }
  }

  function initKineticHeadline() {
    if (!kineticFlipWord) return;
    setInterval(() => {
      kineticIdx = (kineticIdx + 1) % KINETIC_WORDS.length;
      const next = KINETIC_WORDS[kineticIdx];
      kineticFlipWord.classList.add('swapping');
      setTimeout(() => {
        kineticFlipWord.textContent = next.text;
        kineticFlipWord.style.background = next.bg;
        kineticFlipWord.classList.remove('swapping');
      }, 220);
    }, 2600);
  }

  function buildEqBars() {
    if (!deckEqBars) return;
    deckEqBars.innerHTML = '';
    for (let i = 0; i < 16; i++) {
      const bar = document.createElement('span');
      bar.className = 'eq-bar';
      const dur = (0.42 + ((i * 19) % 7) * 0.08).toFixed(2);
      const delay = ((i * 0.07) % 0.6).toFixed(2);
      const peak = 48 + ((i * 29) % 50);
      bar.style.setProperty('--eq-dur', `${dur}s`);
      bar.style.setProperty('--eq-delay', `${delay}s`);
      bar.style.setProperty('--eq-peak', `${peak}%`);
      deckEqBars.appendChild(bar);
    }
  }

  function setDeckVibe(idx) {
    activeVibeIdx = idx % VIBES.length;
    const vibe = VIBES[activeVibeIdx];
    const spec = window.BounzyEngine && window.BounzyEngine.MOODS[vibe.mood];

    if (vinylLabel) vinylLabel.style.background = vibe.accent;
    if (vinylDisc) {
      vinylDisc.style.borderColor = vibe.accent;
      vinylDisc.style.setProperty('--spin-dur', `${vibe.spinSec}s`);
    }
    if (vinylCode) vinylCode.textContent = vibe.code;
    if (deckLyricLine) deckLyricLine.textContent = vibe.lyric;
    if (heroQuip) {
      heroQuip.textContent = spec ? spec.quip : vibe.label;
      heroQuip.style.background = vibe.accent;
    }
    if (window.BounzyEngine && heroBounzy) {
      window.BounzyEngine.setMood(heroBounzy, vibe.mood);
      window.BounzyEngine.poke(heroBounzy);
    }
    if (vibePads) {
      vibePads.querySelectorAll('.vibe-pad').forEach((pad, i) => {
        const active = i === activeVibeIdx;
        pad.classList.toggle('active', active);
        pad.setAttribute('aria-selected', active ? 'true' : 'false');
      });
    }
  }

  function initDeck() {
    buildEqBars();
    if (vibePads) {
      vibePads.innerHTML = '';
      VIBES.forEach((v, idx) => {
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = 'vibe-pad' + (idx === activeVibeIdx ? ' active' : '');
        btn.textContent = v.label;
        btn.setAttribute('role', 'tab');
        btn.setAttribute('aria-selected', idx === activeVibeIdx ? 'true' : 'false');
        btn.addEventListener('click', () => setDeckVibe(idx));
        vibePads.appendChild(btn);
      });
    }
    if (deckSpinBtn) {
      deckSpinBtn.addEventListener('click', () => {
        isSpinning = !isSpinning;
        deckSpinBtn.setAttribute('aria-pressed', isSpinning ? 'true' : 'false');
        if (deckSpinLabel) deckSpinLabel.textContent = isSpinning ? 'SPINNING' : 'PAUSED';
        if (vinylDisc) vinylDisc.classList.toggle('spinning', isSpinning);
        if (tonearm) tonearm.classList.toggle('playing', isSpinning);
        if (deckEqBars) deckEqBars.classList.toggle('paused', !isSpinning);
      });
    }
    if (window.BounzyEngine && heroBounzy) {
      window.BounzyEngine.attach(heroBounzy, { mood: VIBES[0].mood, dark: true });
      heroBounzy.addEventListener('click', () => setDeckVibe(activeVibeIdx + 1));
    }
    setDeckVibe(0);
  }

  function setPlaygroundMood(idx) {
    activePlayMoodIdx = idx % PLAYGROUND_MOODS.length;
    const item = PLAYGROUND_MOODS[activePlayMoodIdx];
    const spec = window.BounzyEngine && window.BounzyEngine.MOODS[item.id];
    if (playgroundStage) playgroundStage.style.background = item.bg;
    if (playgroundMoodCode) playgroundMoodCode.textContent = spec ? spec.label : item.label.toUpperCase();
    if (playgroundQuip) playgroundQuip.textContent = spec ? spec.quip : 'BOUNZE!';
    if (window.BounzyEngine && playgroundBounzy) {
      window.BounzyEngine.setMood(playgroundBounzy, item.id);
      window.BounzyEngine.poke(playgroundBounzy);
    }
    if (playgroundMoodGrid) {
      playgroundMoodGrid.querySelectorAll('.mood-chip').forEach((el, i) => {
        el.classList.toggle('active', i === activePlayMoodIdx);
      });
    }
  }

  function initPlayground() {
    if (playgroundMoodGrid) {
      playgroundMoodGrid.innerHTML = '';
      PLAYGROUND_MOODS.forEach((m, idx) => {
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = 'mood-chip' + (idx === activePlayMoodIdx ? ' active' : '');
        btn.textContent = m.label;
        btn.addEventListener('click', () => setPlaygroundMood(idx));
        playgroundMoodGrid.appendChild(btn);
      });
    }
    if (window.BounzyEngine && playgroundBounzy) {
      window.BounzyEngine.attach(playgroundBounzy, { mood: PLAYGROUND_MOODS[0].id, dark: false });
      playgroundBounzy.addEventListener('click', () => window.BounzyEngine.poke(playgroundBounzy));
    }
    if (pokeBounzyBtn && window.BounzyEngine && playgroundBounzy) {
      pokeBounzyBtn.addEventListener('click', () => window.BounzyEngine.poke(playgroundBounzy));
    }
    if (window.BounzyEngine && creatorBounzy) {
      window.BounzyEngine.attach(creatorBounzy, { mood: 'SHADES_COOL', dark: isDark });
      creatorBounzy.addEventListener('click', () => window.BounzyEngine.poke(creatorBounzy));
    }
    setPlaygroundMood(0);
  }

  function renderIconsGrid() {
    if (!iconsGrid) return;
    iconsGrid.innerHTML = '';
    APP_ICONS.forEach((ic) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'icon-tile' + (ic.id === activeIconId ? ' active' : '');
      const img = document.createElement('img');
      img.src = `assets/icons/${ic.id}.svg`;
      img.alt = `${ic.name} app icon`;
      img.loading = 'lazy';
      const label = document.createElement('span');
      label.textContent = ic.name;
      btn.append(img, label);
      btn.addEventListener('click', () => {
        activeIconId = ic.id;
        const src = `assets/icons/${ic.id}.svg`;
        if (previewBigIcon) previewBigIcon.src = src;
        if (deckBrandIcon) deckBrandIcon.src = src;
        if (footerIcon) footerIcon.src = src;
        if (siteFavicon) siteFavicon.href = src;
        if (activeIconName) activeIconName.textContent = ic.name;
        if (activeIconDesc) activeIconDesc.textContent = ic.desc;
        renderIconsGrid();
      });
      iconsGrid.appendChild(btn);
    });
  }

  function initScrollReveals() {
    const els = document.querySelectorAll('.reveal');
    if (!('IntersectionObserver' in window)) {
      els.forEach((el) => el.classList.add('is-visible'));
      return;
    }
    const obs = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible');
          obs.unobserve(entry.target);
        }
      });
    }, { threshold: 0.12 });
    els.forEach((el) => obs.observe(el));
  }

  function initCounters() {
    const counters = document.querySelectorAll('.counter[data-target]');
    counters.forEach((el) => {
      const target = Number(el.dataset.target || 0);
      if (!target) return;
      const start = performance.now();
      const dur = 850;
      const step = (now) => {
        const p = Math.min(1, (now - start) / dur);
        const eased = 1 - Math.pow(1 - p, 3);
        el.textContent = String(Math.max(1, Math.round(target * eased)));
        if (p < 1) requestAnimationFrame(step);
      };
      requestAnimationFrame(step);
    });
  }

  async function hydrateLatestRelease() {
    try {
      const res = await fetch(`https://api.github.com/repos/${REPO}/releases/latest`, {
        headers: { Accept: 'application/vnd.github+json' }
      });
      if (!res.ok) return;
      const data = await res.json();
      const tag = data.tag_name || 'v3.8.0';
      const apkAsset = (data.assets || []).find((a) => (a.name || '').toLowerCase().endsWith('.apk'));
      const downloadUrl = apkAsset ? apkAsset.browser_download_url : (data.html_url || FALLBACK_URL);
      const sizeMb = apkAsset && apkAsset.size ? `${(apkAsset.size / (1024 * 1024)).toFixed(1)} MB APK` : 'SIGNED APK';

      const navVer = document.getElementById('navVersionTag');
      const relTag = document.getElementById('releaseTag');
      const sizeBadge = document.getElementById('apkSizeBadge');
      const dlBtn = document.getElementById('downloadApkBtn');
      if (navVer) navVer.textContent = tag;
      if (relTag) relTag.textContent = `${tag} RELEASE`;
      if (sizeBadge) sizeBadge.textContent = sizeMb;
      if (dlBtn) dlBtn.href = downloadUrl;
    } catch (_) {
      // Fallback release link remains active
    }
  }

  initTheme();
  initKineticHeadline();
  initDeck();
  initPlayground();
  renderIconsGrid();
  initScrollReveals();
  initCounters();
  hydrateLatestRelease();
})();
