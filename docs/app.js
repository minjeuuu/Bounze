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
      bpm: 124,
      mood: 'DANCING_GROOVE',
      accent: '#CCFF00',
      spinSec: 3.4,
      notes: [220, 261.6, 329.6, 392],
      lyric: 'Feel the bass kick right through the studio floor'
    },
    {
      id: 'ballad',
      label: 'SAD BALLAD',
      code: 'CRY',
      bpm: 72,
      mood: 'EMOTIONAL_TEARS',
      accent: '#7CD4FF',
      spinSec: 8.2,
      notes: [174.6, 220, 261.6, 329.6],
      lyric: 'Holding onto every quiet midnight echo tonight'
    },
    {
      id: 'rock',
      label: 'ROCK STAGE',
      code: 'ROCK',
      bpm: 146,
      mood: 'DRUMMER_BEAT',
      accent: '#FF5A36',
      spinSec: 2.5,
      notes: [164.8, 196, 246.9, 329.6],
      lyric: 'Turn the amps up till the whole room shakes'
    },
    {
      id: 'karaoke',
      label: 'KARAOKE',
      code: 'KTV',
      bpm: 112,
      mood: 'SINGING_KARAOKE',
      accent: '#FF9DE2',
      spinSec: 4.5,
      notes: [246.9, 293.7, 369.9, 440],
      lyric: 'Zero center vocals pure stereo instrumental live'
    },
    {
      id: 'club',
      label: 'DJ CLUB',
      code: 'MIX',
      bpm: 132,
      mood: 'DJ_SCRATCH',
      accent: '#FFD84D',
      spinSec: 3.0,
      notes: [196, 233.1, 293.7, 392],
      lyric: 'Spinning synced drops across the Wi-Fi room'
    },
    {
      id: 'lofi',
      label: 'ZEN LO-FI',
      code: 'ZEN',
      bpm: 82,
      mood: 'SLEEPY_ZZZ',
      accent: '#C7B8FF',
      spinSec: 9.2,
      notes: [196, 246.9, 293.7, 349.2],
      lyric: 'Warm rain subtle tape hiss focus timer locked'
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

  const SHELF_BOOKS = [
    { title: 'STARLIGHT', artist: 'Midnight Pop', bg: '#CCFF00', ink: '#111111', h: 152 },
    { title: 'VELVET TAPE', artist: 'Lo-Fi Club', bg: '#FF9DE2', ink: '#111111', h: 140 },
    { title: 'NEON PULSE', artist: 'Synthwave', bg: '#7CD4FF', ink: '#111111', h: 160 },
    { title: 'OBSIDIAN', artist: 'Alt Rock', bg: '#1B1F2E', ink: '#CCFF00', h: 148 },
    { title: 'GOLDEN HOUR', artist: 'Acoustic', bg: '#FFD84D', ink: '#111111', h: 136 },
    { title: 'CHERRY POP', artist: 'Indie Dance', bg: '#FF4D6D', ink: '#FFFBF0', h: 156 },
    { title: 'DREAM CLOUD', artist: 'Ambient', bg: '#C7B8FF', ink: '#111111', h: 144 }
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
  let isAudioOn = false;
  let audioCtx = null;
  let beatTimer = null;
  let beatStep = 0;
  let lyricWordTimer = null;
  let activeWordIdx = 0;
  let activeVibeIdx = 0;
  let activePlayMoodIdx = 0;
  let activeIconId = 'acid_wink';
  let kineticIdx = 0;
  let pulledBookIdx = 2;

  const root = document.documentElement;
  const scrollMeterFill = document.getElementById('scrollMeterFill');
  const sparkLayer = document.getElementById('sparkLayer');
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
  const deckAudioBtn = document.getElementById('deckAudioBtn');
  const deckAudioLabel = document.getElementById('deckAudioLabel');
  const deckBpmTag = document.getElementById('deckBpmTag');
  const deckLyricWords = document.getElementById('deckLyricWords');
  const deckEqBars = document.getElementById('deckEqBars');
  const vibePads = document.getElementById('vibePads');

  const karaokeFader = document.getElementById('karaokeFader');
  const karaokePct = document.getElementById('karaokePct');
  const nullDbValue = document.getElementById('nullDbValue');
  const instPresValue = document.getElementById('instPresValue');
  const karaokeModeValue = document.getElementById('karaokeModeValue');
  const vocalWaveBars = document.getElementById('vocalWaveBars');
  const instWaveBars = document.getElementById('instWaveBars');
  const bookStage = document.getElementById('bookStage');
  const shelfActiveInfo = document.getElementById('shelfActiveInfo');
  const radarScope = document.getElementById('radarScope');
  const demoRoomCode = document.getElementById('demoRoomCode');
  const radarStatusText = document.getElementById('radarStatusText');
  const throwBurstBtn = document.getElementById('throwBurstBtn');
  const newCodeBtn = document.getElementById('newCodeBtn');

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

  function burstSparks(x, y) {
    if (!sparkLayer) return;
    const colors = ['#CCFF00', '#FF9DE2', '#7CD4FF', '#FFD84D'];
    for (let i = 0; i < 8; i++) {
      const dot = document.createElement('span');
      dot.className = 'spark-dot';
      const ang = (Math.PI * 2 * i) / 8 + (Math.random() * 0.35);
      const dist = 28 + Math.random() * 34;
      dot.style.left = `${x}px`;
      dot.style.top = `${y}px`;
      dot.style.background = colors[i % colors.length];
      dot.style.setProperty('--tx', `${Math.round(Math.cos(ang) * dist)}px`);
      dot.style.setProperty('--ty', `${Math.round(Math.sin(ang) * dist)}px`);
      dot.style.setProperty('--rot', `${Math.round(Math.random() * 180 - 90)}deg`);
      sparkLayer.appendChild(dot);
      setTimeout(() => dot.remove(), 650);
    }
  }

  function applyTheme(darkMode) {
    isDark = !!darkMode;
    root.setAttribute('data-theme', isDark ? 'dark' : 'light');
    try {
      localStorage.setItem('bounze_site_theme', isDark ? 'dark' : 'light');
    } catch (_) {}
    if (window.BounzyEngine && creatorBounzy) {
      window.BounzyEngine.update(creatorBounzy, { dark: isDark });
    }
  }

  function initTheme() {
    let saved = null;
    try {
      saved = localStorage.getItem('bounze_site_theme');
    } catch (_) {}
    applyTheme(saved === 'dark');
    if (themeToggleBtn) {
      themeToggleBtn.addEventListener('click', (e) => {
        applyTheme(!isDark);
        burstSparks(e.clientX, e.clientY);
      });
    }
  }

  function initScrollMeter() {
    if (!scrollMeterFill) return;
    const update = () => {
      const h = document.documentElement.scrollHeight - window.innerHeight;
      const pct = h > 0 ? Math.min(100, Math.max(0, (window.scrollY / h) * 100)) : 0;
      scrollMeterFill.style.width = `${pct.toFixed(1)}%`;
    };
    window.addEventListener('scroll', update, { passive: true });
    update();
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

  /* Optional WebAudio tactile synth groove (zero external files, user-opt-in only) */
  function playSynthPulse(vibe) {
    if (!isAudioOn || !isSpinning) return;
    const AudioCtor = window.AudioContext || window.webkitAudioContext;
    if (!AudioCtor) return;
    if (!audioCtx) audioCtx = new AudioCtor();
    if (audioCtx.state === 'suspended') audioCtx.resume();

    const now = audioCtx.currentTime;
    const freq = vibe.notes[beatStep % vibe.notes.length];
    beatStep++;

    const osc = audioCtx.createOscillator();
    const gain = audioCtx.createGain();
    osc.type = vibe.id === 'rock' ? 'sawtooth' : (vibe.id === 'lofi' || vibe.id === 'ballad' ? 'sine' : 'triangle');
    osc.frequency.setValueAtTime(freq, now);

    gain.gain.setValueAtTime(0.0001, now);
    gain.gain.exponentialRampToValueAtTime(0.055, now + 0.02);
    gain.gain.exponentialRampToValueAtTime(0.0001, now + 0.24);

    osc.connect(gain);
    gain.connect(audioCtx.destination);
    osc.start(now);
    osc.stop(now + 0.26);
  }

  function restartBeatEngine() {
    if (beatTimer) clearInterval(beatTimer);
    if (!isAudioOn || !isSpinning) return;
    const vibe = VIBES[activeVibeIdx];
    const intervalMs = Math.max(220, Math.round((60000 / vibe.bpm) / 2));
    playSynthPulse(vibe);
    beatTimer = setInterval(() => playSynthPulse(VIBES[activeVibeIdx]), intervalMs);
  }

  function renderSyncedLyricSweep(vibe) {
    if (!deckLyricWords) return;
    if (lyricWordTimer) clearInterval(lyricWordTimer);
    const words = vibe.lyric.split(' ');
    activeWordIdx = 0;
    deckLyricWords.innerHTML = '';
    words.forEach((w, idx) => {
      const span = document.createElement('span');
      span.className = 'l-word' + (idx === 0 ? ' active' : '');
      span.textContent = w;
      deckLyricWords.appendChild(span);
    });
    const wordStepMs = Math.max(260, Math.round(60000 / vibe.bpm));
    lyricWordTimer = setInterval(() => {
      if (!isSpinning) return;
      activeWordIdx = (activeWordIdx + 1) % words.length;
      const nodes = deckLyricWords.querySelectorAll('.l-word');
      nodes.forEach((el, idx) => {
        el.classList.toggle('past', idx < activeWordIdx);
        el.classList.toggle('active', idx === activeWordIdx);
      });
    }, wordStepMs);
  }

  function buildEqBars() {
    if (!deckEqBars) return;
    deckEqBars.innerHTML = '';
    for (let i = 0; i < 16; i++) {
      const bar = document.createElement('span');
      bar.className = 'eq-bar';
      const dur = (0.4 + ((i * 19) % 7) * 0.08).toFixed(2);
      const delay = ((i * 0.07) % 0.6).toFixed(2);
      const peak = 46 + ((i * 29) % 52);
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
    if (deckBpmTag) deckBpmTag.textContent = `${vibe.bpm} BPM`;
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
    renderSyncedLyricSweep(vibe);
    restartBeatEngine();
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
        btn.addEventListener('click', (e) => {
          setDeckVibe(idx);
          burstSparks(e.clientX, e.clientY);
        });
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
        restartBeatEngine();
      });
    }
    if (deckAudioBtn) {
      deckAudioBtn.addEventListener('click', () => {
        isAudioOn = !isAudioOn;
        deckAudioBtn.setAttribute('aria-pressed', isAudioOn ? 'true' : 'false');
        if (deckAudioLabel) deckAudioLabel.textContent = isAudioOn ? 'SYNTH ON' : 'SYNTH OFF';
        restartBeatEngine();
      });
    }
    if (window.BounzyEngine && heroBounzy) {
      window.BounzyEngine.attach(heroBounzy, { mood: VIBES[0].mood, dark: true });
      heroBounzy.addEventListener('click', (e) => {
        setDeckVibe(activeVibeIdx + 1);
        burstSparks(e.clientX, e.clientY);
      });
    }
    setDeckVibe(0);
  }

  /* Interactive Hands-On Mini Lab */
  function initLab() {
    const tabs = document.querySelectorAll('.lab-tab');
    const panels = {
      karaoke: document.getElementById('labKaraoke'),
      shelves: document.getElementById('labShelves'),
      radar: document.getElementById('labRadar')
    };

    tabs.forEach((tab) => {
      tab.addEventListener('click', () => {
        const key = tab.dataset.lab;
        tabs.forEach((t) => {
          const on = t.dataset.lab === key;
          t.classList.toggle('active', on);
          t.setAttribute('aria-selected', on ? 'true' : 'false');
        });
        Object.entries(panels).forEach(([k, el]) => {
          if (el) el.classList.toggle('hidden', k !== key);
        });
      });
    });

    // Karaoke Dual-Wave Visualizer
    const vocalBase = [42, 65, 86, 94, 78, 88, 96, 82, 74, 90, 84, 62, 50, 38];
    const instBase = [66, 78, 60, 74, 88, 70, 62, 84, 92, 68, 76, 86, 72, 64];

    function buildWaveLane(container, count, color) {
      if (!container) return;
      container.innerHTML = '';
      for (let i = 0; i < count; i++) {
        const el = document.createElement('span');
        el.className = 'mini-bar';
        el.style.background = color;
        container.appendChild(el);
      }
    }

    buildWaveLane(vocalWaveBars, vocalBase.length, '#FF9DE2');
    buildWaveLane(instWaveBars, instBase.length, '#CCFF00');

    function updateKaraokeVisuals() {
      const pct = Number(karaokeFader ? karaokeFader.value : 92);
      const frac = pct / 100;
      if (karaokePct) karaokePct.textContent = `${pct}%`;
      if (nullDbValue) nullDbValue.textContent = pct === 0 ? '0.0 dB' : `-${(frac * 35.2).toFixed(1)} dB`;
      if (instPresValue) instPresValue.textContent = `${Math.round(99 - frac * 2)}% WIDE`;
      if (karaokeModeValue) {
        karaokeModeValue.textContent = pct >= 80 ? 'INSTRUMENTAL' : pct >= 35 ? 'GUIDE VOCAL' : 'ORIGINAL MIX';
      }
      if (vocalWaveBars) {
        vocalWaveBars.querySelectorAll('.mini-bar').forEach((bar, i) => {
          const jitter = Math.sin(Date.now() * 0.006 + i * 0.9) * 8;
          const h = Math.max(6, Math.round((vocalBase[i] + jitter) * (1 - frac * 0.9)));
          bar.style.height = `${h}%`;
          bar.style.opacity = String(Math.max(0.22, 1 - frac * 0.72));
        });
      }
      if (instWaveBars) {
        instWaveBars.querySelectorAll('.mini-bar').forEach((bar, i) => {
          const jitter = Math.cos(Date.now() * 0.0055 + i * 0.8) * 10;
          const h = Math.min(98, Math.max(24, Math.round(instBase[i] + jitter + frac * 6)));
          bar.style.height = `${h}%`;
        });
      }
    }

    if (karaokeFader) {
      karaokeFader.addEventListener('input', updateKaraokeVisuals);
    }
    updateKaraokeVisuals();
    setInterval(updateKaraokeVisuals, 180);

    // 3D Physical Book Shelf
    function renderBooks() {
      if (!bookStage) return;
      bookStage.innerHTML = '';
      SHELF_BOOKS.forEach((bk, idx) => {
        const el = document.createElement('button');
        el.type = 'button';
        el.className = 'shelf-book';
        el.style.setProperty('--book-bg', bk.bg);
        el.style.setProperty('--book-ink', bk.ink);
        el.style.setProperty('--bh', `${bk.h}px`);
        if (idx === pulledBookIdx) el.classList.add('pulled');
        else if (idx === pulledBookIdx - 1) el.classList.add('lean-left');
        else if (idx === pulledBookIdx + 1) el.classList.add('lean-right');

        const title = document.createElement('span');
        title.className = 'book-spine-title';
        title.textContent = bk.title;
        const ribbon = document.createElement('span');
        ribbon.className = 'book-ribbon';
        el.append(title, ribbon);
        el.addEventListener('click', (e) => {
          pulledBookIdx = idx;
          if (shelfActiveInfo) shelfActiveInfo.textContent = `PULLED: ${bk.title} - ${bk.artist.toUpperCase()}`;
          renderBooks();
          burstSparks(e.clientX, e.clientY);
        });
        bookStage.appendChild(el);
      });
    }
    renderBooks();

    // Zero-IP Radar Demo
    const codes = ['BNZ4', 'KTV9', 'POP7', 'JAM2', 'VIN8', 'SYNC'];
    let codeCursor = 0;
    function triggerBurst(msg) {
      if (radarScope) {
        radarScope.classList.remove('bursting');
        void radarScope.offsetWidth;
        radarScope.classList.add('bursting');
      }
      if (radarStatusText && msg) radarStatusText.textContent = msg;
    }

    document.querySelectorAll('.radar-peer').forEach((peerBtn) => {
      peerBtn.addEventListener('click', (e) => {
        const name = peerBtn.dataset.peer || 'Nearby Device';
        triggerBurst(`Connected directly to ${name} over local Wi-Fi NSD radar with zero IP typing.`);
        burstSparks(e.clientX, e.clientY);
      });
    });
    if (throwBurstBtn) {
      throwBurstBtn.addEventListener('click', (e) => {
        triggerBurst('BOUNZE! It bundle thrown: lossless audio + full tags + HD cover art + synced .lrc delivered.');
        burstSparks(e.clientX, e.clientY);
      });
    }
    if (newCodeBtn) {
      newCodeBtn.addEventListener('click', () => {
        codeCursor = (codeCursor + 1) % codes.length;
        if (demoRoomCode) demoRoomCode.textContent = codes[codeCursor];
      });
    }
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
        btn.addEventListener('click', (e) => {
          setPlaygroundMood(idx);
          burstSparks(e.clientX, e.clientY);
        });
        playgroundMoodGrid.appendChild(btn);
      });
    }
    if (window.BounzyEngine && playgroundBounzy) {
      window.BounzyEngine.attach(playgroundBounzy, { mood: PLAYGROUND_MOODS[0].id, dark: false });
      playgroundBounzy.addEventListener('click', (e) => {
        window.BounzyEngine.poke(playgroundBounzy);
        burstSparks(e.clientX, e.clientY);
      });
    }
    if (pokeBounzyBtn && window.BounzyEngine && playgroundBounzy) {
      pokeBounzyBtn.addEventListener('click', (e) => {
        window.BounzyEngine.poke(playgroundBounzy);
        burstSparks(e.clientX, e.clientY);
      });
    }
    if (window.BounzyEngine && creatorBounzy) {
      window.BounzyEngine.attach(creatorBounzy, { mood: 'SHADES_COOL', dark: isDark });
      creatorBounzy.addEventListener('click', (e) => {
        window.BounzyEngine.poke(creatorBounzy);
        burstSparks(e.clientX, e.clientY);
      });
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
      btn.addEventListener('click', (e) => {
        activeIconId = ic.id;
        const src = `assets/icons/${ic.id}.svg`;
        if (previewBigIcon) previewBigIcon.src = src;
        if (deckBrandIcon) deckBrandIcon.src = src;
        if (footerIcon) footerIcon.src = src;
        if (siteFavicon) siteFavicon.href = src;
        if (activeIconName) activeIconName.textContent = ic.name;
        if (activeIconDesc) activeIconDesc.textContent = ic.desc;
        burstSparks(e.clientX, e.clientY);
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
    }, { threshold: 0.1 });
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
  initScrollMeter();
  initKineticHeadline();
  initDeck();
  initLab();
  initPlayground();
  renderIconsGrid();
  initScrollReveals();
  initCounters();
  hydrateLatestRelease();
})();
