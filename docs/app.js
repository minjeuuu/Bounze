/* BOUNZE! Minimal Interactive Showcase Script */

(() => {
  const REPO = 'minjeuuu/Bounze';
  const FALLBACK_URL = `https://github.com/${REPO}/releases/latest`;

  const MODULES = [
    {
      id: 'now-playing',
      label: 'Now Playing',
      badge: 'NOW PLAYING',
      title: 'Borderless Vinyl & Waveform Stage',
      caption: 'Native full-resolution local album art, real waveform seekbar, background video audio, and reactive mascot.',
      bullets: [
        '14 deck skins plus 20 custom stages synced live to connected TV displays',
        'Keep listening to exact video audio when closing Now Playing or leaving the app',
        'Exact-title audio matching and cover-safe unofficial video playback'
      ]
    },
    {
      id: 'lyrics',
      label: 'Lyrics & Karaoke',
      badge: 'KARAOKE DSP',
      title: 'Zero-Voice STFT Karaoke & Synced Lyrics',
      caption: '2048-point STFT M/S Wiener vocal nulling, 14 genre presets, key transpose, and smooth syllable-by-syllable sweep.',
      bullets: [
        'Fast-attack center vocal removal with unitary phase preservation and zero pumping',
        'Confidence-gated local LRC vocal offset alignment and 1-tap Auto-Align',
        'Live synced lyrics over playing video and real-time in-stream Radio ICY sync'
      ]
    },
    {
      id: 'explore',
      label: 'Studio Hub',
      badge: 'STUDIO HUB',
      title: '3D Book Shelves, Export Lab & Focus Desk',
      caption: 'Interactive 3D hardcover track shelves with spring pull-out physics, unified Track/Artist/Album print lab, and Zen Focus timer.',
      bullets: [
        'Individual track album covers on physical books with neighbor-lean physics',
        'Creative Export Lab with 8 brutalist templates and instant Track/Artist/Album picker',
        'Click-free procedural ambient soundscapes and fullscreen Zen Focus mode'
      ]
    },
    {
      id: 'party',
      label: 'BOUNZE! Party',
      badge: 'ZERO-IP LAN',
      title: 'BOUNZE! Party & BOUNZE! It',
      caption: 'Host local Wi-Fi listening rooms or transfer complete tracks with tags, HD art, and synced .lrc files with zero IP typing.',
      bullets: [
        'Automatic Android NSD + UDP multicast radar discovery across Wi-Fi',
        '4-character room codes, QR invites, live synced lyrics, and shared queues',
        'Fast TCP track bundle throw with HTTP Range streaming and cover delivery'
      ]
    },
    {
      id: 'replay',
      label: 'Replay',
      badge: 'REPLAY 1080P',
      title: 'Weekly, Monthly, Quarterly & Yearly Replay',
      caption: 'Track-matched palette stories with 1080x1920 30fps smooth crossfade MP4 and PNG export.',
      bullets: [
        'Interactive period and year switching across your entire listening history',
        'Hardware-accelerated 1080p BT.709 Story MP4 with overlapping card-swipe transitions',
        'Multi-source track credits (Producer, Composer, Lyricist, Key, BPM, Label)'
      ]
    }
  ];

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

  const MASCOT_MOODS = [
    { id: 'DANCING_GROOVE', label: 'Dance' },
    { id: 'SINGING_KARAOKE', label: 'Karaoke' },
    { id: 'DRUMMER_BEAT', label: 'Rock' },
    { id: 'EMOTIONAL_TEARS', label: 'Ballad' },
    { id: 'DJ_SCRATCH', label: 'DJ' }
  ];

  let activeDevice = 'phone';
  let activeScreenIdx = 0;
  let activeMoodIdx = 0;
  let activeIconId = 'acid_wink';

  const phoneFrame = document.getElementById('phoneFrame');
  const tabletFrame = document.getElementById('tabletFrame');
  const stageBadge = document.getElementById('stageBadge');
  const stageTitle = document.getElementById('stageTitle');
  const phoneCaption = document.getElementById('phoneCaption');
  const stageBullets = document.getElementById('stageBullets');
  const screenTabsEl = document.getElementById('screenTabs');
  const moodPillsEl = document.getElementById('moodPills');
  const mascotMoodLabel = document.getElementById('mascotMoodLabel');
  const heroCanvas = document.getElementById('heroBounzy');
  const iconsStripEl = document.getElementById('iconsStrip');
  const activeIconLabel = document.getElementById('activeIconLabel');
  const brandIcon = document.getElementById('brandIcon');
  const creatorIcon = document.getElementById('creatorIcon');

  function updateDeviceView() {
    document.querySelectorAll('.seg-btn').forEach((btn) => {
      const on = btn.dataset.device === activeDevice;
      btn.classList.toggle('active', on);
      btn.setAttribute('aria-selected', on ? 'true' : 'false');
    });
    const isPhone = activeDevice === 'phone';
    if (phoneFrame) phoneFrame.classList.toggle('hidden', !isPhone);
    if (tabletFrame) tabletFrame.classList.toggle('hidden', isPhone);
    if (screenTabsEl) screenTabsEl.classList.toggle('hidden', !isPhone);
  }

  function renderActiveModule() {
    const mod = MODULES[activeScreenIdx] || MODULES[0];
    if (stageBadge) stageBadge.textContent = mod.badge;
    if (stageTitle) stageTitle.textContent = mod.title;
    if (phoneCaption) phoneCaption.textContent = mod.caption;
    if (stageBullets) {
      stageBullets.innerHTML = '';
      mod.bullets.forEach((b) => {
        const li = document.createElement('li');
        li.textContent = b;
        stageBullets.appendChild(li);
      });
    }
  }

  function renderScreenTabs() {
    if (!screenTabsEl) return;
    screenTabsEl.innerHTML = '';
    MODULES.forEach((mod, idx) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'screen-tab' + (idx === activeScreenIdx ? ' active' : '');
      btn.textContent = mod.label;
      btn.setAttribute('role', 'tab');
      btn.setAttribute('aria-selected', idx === activeScreenIdx ? 'true' : 'false');
      btn.addEventListener('click', () => {
        activeScreenIdx = idx;
        renderActiveModule();
        renderScreenTabs();
      });
      screenTabsEl.appendChild(btn);
    });
  }

  function setMascotMood(idx) {
    activeMoodIdx = idx % MASCOT_MOODS.length;
    const mood = MASCOT_MOODS[activeMoodIdx];
    if (mascotMoodLabel) mascotMoodLabel.textContent = mood.label.toUpperCase();
    if (window.BounzyEngine && heroCanvas) {
      window.BounzyEngine.setMood(heroCanvas, mood.id);
      window.BounzyEngine.poke(heroCanvas);
    }
    if (moodPillsEl) {
      moodPillsEl.querySelectorAll('.mood-pill').forEach((el, i) => {
        el.classList.toggle('active', i === activeMoodIdx);
      });
    }
  }

  function initMascot() {
    if (!moodPillsEl) return;
    moodPillsEl.innerHTML = '';
    MASCOT_MOODS.forEach((mood, idx) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'mood-pill' + (idx === activeMoodIdx ? ' active' : '');
      btn.textContent = mood.label;
      btn.addEventListener('click', () => setMascotMood(idx));
      moodPillsEl.appendChild(btn);
    });
    if (window.BounzyEngine && heroCanvas) {
      window.BounzyEngine.attach(heroCanvas, { mood: MASCOT_MOODS[activeMoodIdx].id, dark: false });
      heroCanvas.addEventListener('click', () => setMascotMood(activeMoodIdx + 1));
    }
  }

  function renderIcons() {
    if (!iconsStripEl) return;
    iconsStripEl.innerHTML = '';
    APP_ICONS.forEach((ic) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'icon-btn' + (ic.id === activeIconId ? ' active' : '');
      const img = document.createElement('img');
      img.src = `assets/icons/${ic.id}.svg`;
      img.alt = `${ic.name} icon`;
      img.loading = 'lazy';
      const span = document.createElement('span');
      span.textContent = ic.name;
      btn.append(img, span);
      btn.addEventListener('click', () => {
        activeIconId = ic.id;
        const src = `assets/icons/${ic.id}.svg`;
        if (brandIcon) brandIcon.src = src;
        if (creatorIcon) creatorIcon.src = src;
        if (activeIconLabel) activeIconLabel.textContent = ic.name;
        renderIcons();
      });
      iconsStripEl.appendChild(btn);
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
      const sizeMb = apkAsset && apkAsset.size ? `${(apkAsset.size / (1024 * 1024)).toFixed(1)} MB APK` : 'Signed APK';

      const verEl = document.getElementById('versionBadge');
      const sizeEl = document.getElementById('apkSizeBadge');
      const relEl = document.getElementById('releaseTag');
      if (verEl) verEl.textContent = tag;
      if (sizeEl) sizeEl.textContent = sizeMb;
      if (relEl) relEl.textContent = `Release ${tag}`;

      ['topApkBtn', 'heroApkBtn', 'footerApkBtn'].forEach((id) => {
        const el = document.getElementById(id);
        if (el) el.href = downloadUrl;
      });
    } catch (_) {
      // Fallback links already point to latest release page
    }
  }

  document.querySelectorAll('.seg-btn').forEach((btn) => {
    btn.addEventListener('click', () => {
      activeDevice = btn.dataset.device || 'phone';
      updateDeviceView();
    });
  });

  renderActiveModule();
  renderScreenTabs();
  updateDeviceView();
  initMascot();
  renderIcons();
  hydrateLatestRelease();
})();
