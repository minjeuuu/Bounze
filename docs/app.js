/* BOUNZE! Ultra Neo-Brutalist Interactive Script */

(() => {
  const REPO = 'minjeuuu/Bounze';
  const FALLBACK_URL = `https://github.com/${REPO}/releases/latest`;

  const SITE_SKINS = [
    { id: 'paper', label: 'PAPER', dot: '#CCFF00', dark: false },
    { id: 'obsidian', label: 'DARK', dot: '#141620', dark: true },
    { id: 'pop', label: 'POP', dot: '#FF9DE2', dark: false },
    { id: 'cyber', label: 'MINT', dot: '#7CD4FF', dark: false }
  ];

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
      title: 'Hype Groove',
      sub: 'FLAC 24-BIT',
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
      title: 'Midnight Echo',
      sub: 'ALAC LOSSLESS',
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
      title: 'Amp Breaker',
      sub: 'WAV 96KHZ',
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
      title: 'Stage Instrumental',
      sub: 'STFT -34dB',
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
      title: 'Wi-Fi Room Drop',
      sub: 'PARTY SYNC',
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
      title: 'Rain Desk Focus',
      sub: 'AMBIENT MIX',
      code: 'ZEN',
      bpm: 82,
      mood: 'SLEEPY_ZZZ',
      accent: '#C7B8FF',
      spinSec: 9.2,
      notes: [196, 246.9, 293.7, 349.2],
      lyric: 'Warm rain subtle tape hiss focus timer locked'
    }
  ];

  const REPLAY_PERIODS = {
    weekly: {
      badge: 'WEEKLY REPLAY',
      hours: '18.4 HRS',
      plays: '142 PLAYS * 24-BIT LOSSLESS',
      track: 'Starlight Overdrive',
      artist: 'Midnight Collective',
      bg: '#CCFF00'
    },
    monthly: {
      badge: 'MONTHLY REPLAY',
      hours: '74.2 HRS',
      plays: '598 PLAYS * 14 KARAOKE SESSIONS',
      track: 'Velvet Tape Memories',
      artist: 'Neon Arcade',
      bg: '#FF9DE2'
    },
    quarterly: {
      badge: 'QUARTERLY REPLAY',
      hours: '219.8 HRS',
      plays: '1,820 PLAYS * 48 ARTISTS',
      track: 'Electric Skyline',
      artist: 'Chrome Pulse',
      bg: '#7CD4FF'
    },
    yearly: {
      badge: 'YEARLY REPLAY',
      hours: '864.5 HRS',
      plays: '7,412 PLAYS * TOP 1% AUDIOPHILE',
      track: 'Midnight Encore (Live)',
      artist: 'Studio Session',
      bg: '#FFD84D'
    }
  };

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
    { id: 'SLEEPY_ZZZ', label: 'Lo-Fi Sleep', bg: '#C7B8FF' },
    { id: 'PARTY_JAM_HOST', label: 'Jam Host', bg: '#CCFF00' },
    { id: 'BEAM_THROW_SEND', label: 'Bounze It', bg: '#7CD4FF' },
    { id: 'EUROVISION_STAGE_DIVA', label: 'Stage Diva', bg: '#FFD84D' },
    { id: 'KPOP_LIGHTSTICK_WAVE', label: 'Lightstick', bg: '#FF9DE2' },
    { id: 'MIDNIGHT_CITY_POP', label: 'City Pop', bg: '#C7B8FF' },
    { id: 'SYNTHWAVE_CRUISE', label: 'Synthwave', bg: '#FF785A' },
    { id: 'LOFI_CAT_NAP', label: 'Lo-Fi Nap', bg: '#B7F0B1' },
    { id: 'REPLAY_HYPE_REVEAL', label: 'Replay Drop', bg: '#CCFF00' }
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

  let activeSkinIdx = 0;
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
  const themeCycleBtn = document.getElementById('themeCycleBtn');
  const themeSwatchDot = document.getElementById('themeSwatchDot');
  const themeCycleName = document.getElementById('themeCycleName');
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

  const widgetDisc = document.getElementById('widgetDisc');
  const widgetTrackTitle = document.getElementById('widgetTrackTitle');
  const widgetTrackSub = document.getElementById('widgetTrackSub');
  const widgetEqBars = document.getElementById('widgetEqBars');
  const widgetLyricPill = document.getElementById('widgetLyricPill');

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

  const replayCard = document.getElementById('replayCard');
  const replayPeriodBadge = document.getElementById('replayPeriodBadge');
  const replayHours = document.getElementById('replayHours');
  const replayPlays = document.getElementById('replayPlays');
  const replayTopTrack = document.getElementById('replayTopTrack');
  const replayTopArtist = document.getElementById('replayTopArtist');
  const replayPills = document.getElementById('replayPills');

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
    if (!sparkLayer || !x || !y) return;
    const colors = ['#CCFF00', '#FF9DE2', '#7CD4FF', '#FFD84D'];
    for (let i = 0; i < 8; i++) {
      const dot = document.createElement('span');
      dot.className = 'spark-dot';
      const ang = (Math.PI * 2 * i) / 8 + (Math.random() * 0.35);
      const dist = 26 + Math.random() * 34;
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

  function applySkin(skinId) {
    const idx = SITE_SKINS.findIndex((s) => s.id === skinId);
    activeSkinIdx = idx >= 0 ? idx : 0;
    const spec = SITE_SKINS[activeSkinIdx];
    root.setAttribute('data-skin', spec.id);
    if (themeSwatchDot) themeSwatchDot.style.background = spec.dot;
    if (themeCycleName) themeCycleName.textContent = spec.label;
    document.querySelectorAll('.pal-btn').forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.skin === spec.id);
    });
    try {
      localStorage.setItem('bounze_site_skin', spec.id);
    } catch (_) {}
    if (window.BounzyEngine && creatorBounzy) {
      window.BounzyEngine.update(creatorBounzy, { dark: spec.dark });
    }
  }

  function initThemeSkins() {
    let saved = 'paper';
    try {
      saved = localStorage.getItem('bounze_site_skin') || 'paper';
    } catch (_) {}
    applySkin(saved);

    if (themeCycleBtn) {
      themeCycleBtn.addEventListener('click', (e) => {
        const next = SITE_SKINS[(activeSkinIdx + 1) % SITE_SKINS.length];
        applySkin(next.id);
        burstSparks(e.clientX, e.clientY);
      });
    }
    document.querySelectorAll('.pal-btn').forEach((btn) => {
      btn.addEventListener('click', (e) => {
        applySkin(btn.dataset.skin);
        burstSparks(e.clientX, e.clientY);
      });
    });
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
    gain.gain.exponentialRampToValueAtTime(0.05, now + 0.02);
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
    if (deckEqBars) {
      deckEqBars.innerHTML = '';
      for (let i = 0; i < 16; i++) {
        const bar = document.createElement('span');
        bar.className = 'eq-bar';
        bar.style.setProperty('--eq-dur', `${(0.4 + ((i * 19) % 7) * 0.08).toFixed(2)}s`);
        bar.style.setProperty('--eq-delay', `${((i * 0.07) % 0.6).toFixed(2)}s`);
        bar.style.setProperty('--eq-peak', `${46 + ((i * 29) % 52)}%`);
        deckEqBars.appendChild(bar);
      }
    }
    if (widgetEqBars) {
      widgetEqBars.innerHTML = '';
      for (let i = 0; i < 8; i++) {
        const bar = document.createElement('span');
        bar.style.setProperty('--eq-dur', `${(0.45 + ((i * 13) % 5) * 0.09).toFixed(2)}s`);
        bar.style.setProperty('--eq-delay', `${(i * 0.08).toFixed(2)}s`);
        bar.style.setProperty('--eq-peak', `${48 + ((i * 23) % 48)}%`);
        widgetEqBars.appendChild(bar);
      }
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
    if (widgetTrackTitle) widgetTrackTitle.textContent = vibe.title;
    if (widgetTrackSub) widgetTrackSub.textContent = vibe.sub;
    if (widgetLyricPill) widgetLyricPill.textContent = vibe.lyric;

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
        if (deckSpinLabel) deckSpinLabel.textContent = isSpinning ? 'PLAY' : 'PAUSE';
        if (vinylDisc) vinylDisc.classList.toggle('spinning', isSpinning);
        if (widgetDisc) widgetDisc.classList.toggle('spinning', isSpinning);
        document.querySelectorAll('.tape-spool').forEach((s) => s.classList.toggle('spinning', isSpinning));
        if (tonearm) tonearm.classList.toggle('playing', isSpinning);
        if (deckEqBars) deckEqBars.classList.toggle('paused', !isSpinning);
        restartBeatEngine();
      });
    }
    if (deckAudioBtn) {
      deckAudioBtn.addEventListener('click', () => {
        isAudioOn = !isAudioOn;
        deckAudioBtn.setAttribute('aria-pressed', isAudioOn ? 'true' : 'false');
        if (deckAudioLabel) deckAudioLabel.textContent = isAudioOn ? 'ON' : 'SYNTH';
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

  function initLab() {
    const tabs = document.querySelectorAll('.lab-tab');
    const panels = {
      karaoke: document.getElementById('labKaraoke'),
      shelves: document.getElementById('labShelves'),
      radar: document.getElementById('labRadar'),
      replay: document.getElementById('labReplay'),
      stages: document.getElementById('labStages')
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

    if (karaokeFader) karaokeFader.addEventListener('input', updateKaraokeVisuals);
    updateKaraokeVisuals();
    setInterval(updateKaraokeVisuals, 180);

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

    // Replay Period Switcher
    if (replayPills) {
      replayPills.querySelectorAll('[data-period]').forEach((btn) => {
        btn.addEventListener('click', (e) => {
          const p = REPLAY_PERIODS[btn.dataset.period] || REPLAY_PERIODS.weekly;
          replayPills.querySelectorAll('[data-period]').forEach((b) => b.classList.toggle('active', b === btn));
          if (replayCard) replayCard.style.background = p.bg;
          if (replayPeriodBadge) replayPeriodBadge.textContent = p.badge;
          if (replayHours) replayHours.textContent = p.hours;
          if (replayPlays) replayPlays.textContent = p.plays;
          if (replayTopTrack) replayTopTrack.textContent = p.track;
          if (replayTopArtist) replayTopArtist.textContent = p.artist;
          burstSparks(e.clientX, e.clientY);
        });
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
      const dark = SITE_SKINS[activeSkinIdx].dark;
      window.BounzyEngine.attach(creatorBounzy, { mood: 'SHADES_COOL', dark });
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
      const footerVer = document.getElementById('footerVersionChip');
      const sizeBadge = document.getElementById('apkSizeBadge');
      const dlBtn = document.getElementById('downloadApkBtn');
      if (navVer) navVer.textContent = tag;
      if (relTag) relTag.textContent = `${tag} RELEASE`;
      if (footerVer) footerVer.textContent = tag;
      if (sizeBadge) sizeBadge.textContent = sizeMb;
      if (dlBtn) dlBtn.href = downloadUrl;
    } catch (_) {
      // Fallback release link remains active
    }
  }

  initThemeSkins();
  initScrollMeter();
  initKineticHeadline();
  initDeck();
  initLab();
  initPlayground();
  renderIconsGrid();
  initScrollReveals();
  initCounters();
  hydrateLatestRelease();


  // Live 8-Widget Sync, 3D Pointer Tilt & Floating Quick Dock
  (function initBounzeSiteEnhancements() {
    const wBounzy = document.getElementById('widgetBounzy');
    const wIpodTitle = document.getElementById('widgetIpodTitle');
    const wHoloTitle = document.getElementById('widgetHoloTitle');
    const wMascotMood = document.getElementById('widgetMascotMood');
    const vuL = document.getElementById('vuNeedleL');
    const vuR = document.getElementById('vuNeedleR');
    const quickDock = document.getElementById('floatingQuickDock');
    const qSynth = document.getElementById('quickDockSynthBtn');
    const qTheme = document.getElementById('quickDockThemeBtn');

    if (wBounzy && window.BounzyEngine) {
      window.BounzyEngine.attach(wBounzy, { mood: 'DANCING_GROOVE', dark: false });
      wBounzy.addEventListener('click', () => window.BounzyEngine.poke(wBounzy));
    }

    setInterval(() => {
      const vibe = VIBES[activeVibeIdx] || VIBES[0];
      if (wIpodTitle && vibe) wIpodTitle.textContent = vibe.title;
      if (wHoloTitle && vibe) wHoloTitle.textContent = vibe.title;
      if (wMascotMood && vibe) {
        const sp = window.BounzyEngine && window.BounzyEngine.MOODS[vibe.mood];
        wMascotMood.textContent = sp ? sp.quip : 'GROOVIN!';
      }
      if (wBounzy && vibe && window.BounzyEngine) {
        window.BounzyEngine.setMood(wBounzy, isSpinning ? vibe.mood : 'SLEEPY_ZZZ');
      }
      if (vuL && vuR) {
        const angL = isSpinning ? (-32 + Math.random() * 68) : -40;
        const angR = isSpinning ? (-32 + Math.random() * 68) : -40;
        vuL.style.transform = `translateX(-50%) rotate(${angL.toFixed(1)}deg)`;
        vuR.style.transform = `translateX(-50%) rotate(${angR.toFixed(1)}deg)`;
      }
    }, 220);

    const liveDeck = document.getElementById('liveDeck');
    if (liveDeck && window.matchMedia('(pointer: fine)').matches) {
      liveDeck.addEventListener('mousemove', (e) => {
        const r = liveDeck.getBoundingClientRect();
        const nx = (e.clientX - r.left) / r.width - 0.5;
        const ny = (e.clientY - r.top) / r.height - 0.5;
        liveDeck.style.transform = `perspective(900px) rotateX(${(-ny * 5).toFixed(2)}deg) rotateY(${(nx * 6).toFixed(2)}deg)`;
      });
      liveDeck.addEventListener('mouseleave', () => {
        liveDeck.style.transform = '';
      });
    }

    if (quickDock) {
      const syncDock = () => {
        if (window.scrollY > 360) quickDock.classList.add('visible');
        else quickDock.classList.remove('visible');
      };
      window.addEventListener('scroll', syncDock, { passive: true });
      syncDock();
    }
    if (qSynth && deckAudioBtn) {
      qSynth.addEventListener('click', () => {
        deckAudioBtn.click();
        qSynth.textContent = isAudioOn ? 'MUTE' : 'SYNTH';
      });
    }
    if (qTheme && themeCycleBtn) {
      qTheme.addEventListener('click', () => themeCycleBtn.click());
    }
  })();



  // Site v2 Interactive Polish: All 8 Live Widgets, Stage Skins Lab & Replay Mascot
  (function initBounzeSiteV2Polish() {
    const replayBounzy = document.getElementById('replayBounzy');
    const wBounzy = document.getElementById('widgetBounzy');
    const wMascotCard = document.getElementById('widgetMascotCard');
    const wMascotTag = document.getElementById('widgetMascotTag');
    const wMascotMood = document.getElementById('widgetMascotMood');
    const wIpodWheel = document.getElementById('widgetIpodWheelBtn');
    const wIpodProg = document.getElementById('widgetIpodProg');
    const wIpodSub = document.getElementById('widgetIpodSub');
    const wHoloOuter = document.getElementById('widgetHoloOuter');
    const wHoloBadge = document.getElementById('widgetHoloBadge');
    const wHoloSub = document.getElementById('widgetHoloSub');
    const wVuCard = document.getElementById('widgetVuCard');
    const wVuBadge = document.getElementById('widgetVuBadge');
    const vuLedL = document.getElementById('vuLedL');
    const vuLedR = document.getElementById('vuLedR');
    const wTapeClock = document.getElementById('widgetTapeClock');
    const stagePreview = document.getElementById('stagePreviewBox');
    const stageBadge = document.getElementById('stageSkinBadge');
    const stageCenter = document.getElementById('stageVisualCenter');
    const stagePills = document.getElementById('stageSkinPills');

    if (replayBounzy && window.BounzyEngine) {
      window.BounzyEngine.attach(replayBounzy, { mood: 'REPLAY_HYPE_REVEAL', dark: false });
      replayBounzy.addEventListener('click', () => window.BounzyEngine.poke(replayBounzy));
    }

    const widgetMoodCycle = ['PARTY_JAM_HOST', 'EUROVISION_STAGE_DIVA', 'KPOP_LIGHTSTICK_WAVE', 'BEAM_THROW_SEND', 'DANCING_GROOVE', 'DJ_SCRATCH', 'REPLAY_HYPE_REVEAL'];
    let widgetMoodIdx = 0;
    let manualWidgetMoodUntil = 0;
    if (wMascotCard && wBounzy && window.BounzyEngine) {
      wMascotCard.addEventListener('click', (e) => {
        widgetMoodIdx = (widgetMoodIdx + 1) % widgetMoodCycle.length;
        const mKey = widgetMoodCycle[widgetMoodIdx];
        manualWidgetMoodUntil = Date.now() + 8000;
        window.BounzyEngine.setMood(wBounzy, mKey);
        window.BounzyEngine.poke(wBounzy);
        const sp = window.BounzyEngine.MOODS[mKey];
        if (wMascotMood && sp) wMascotMood.textContent = sp.quip;
        if (wMascotTag && sp) wMascotTag.textContent = sp.label;
        spawnSparks(e.clientX, e.clientY);
      });
    }

    if (wIpodWheel) {
      wIpodWheel.addEventListener('click', (e) => {
        e.stopPropagation();
        activeVibeIdx = (activeVibeIdx + 1) % VIBES.length;
        if (typeof applyVibe === 'function') applyVibe(activeVibeIdx);
        spawnSparks(e.clientX, e.clientY);
      });
    }

    const holoStates = [
      { badge: 'LIMITED PRESS', sub: 'SIDE A · 24-BIT COLLECTOR' },
      { badge: 'TOP #1 PLAYED', sub: '142 PLAYS · ZERO SKIPS' },
      { badge: 'HI-RES FLAC', sub: '96 KHZ · STUDIO MASTER' }
    ];
    let holoIdx = 0;
    if (wHoloOuter) {
      wHoloOuter.addEventListener('click', (e) => {
        holoIdx = (holoIdx + 1) % holoStates.length;
        if (wHoloBadge) wHoloBadge.textContent = holoStates[holoIdx].badge;
        if (wHoloSub) wHoloSub.textContent = holoStates[holoIdx].sub;
        spawnSparks(e.clientX, e.clientY);
      });
    }

    let vuBoost = false;
    if (wVuCard) {
      wVuCard.addEventListener('click', (e) => {
        vuBoost = !vuBoost;
        if (wVuBadge) wVuBadge.textContent = vuBoost ? '+6 dB HOT' : '0 dB';
        spawnSparks(e.clientX, e.clientY);
      });
    }

    let tapeSeconds = 134;
    let tapeSide = 'SIDE A';
    const tapeWidget = document.querySelector('.w-cassette');
    if (tapeWidget) {
      tapeWidget.addEventListener('click', (e) => {
        tapeSide = tapeSide === 'SIDE A' ? 'SIDE B' : 'SIDE A';
        spawnSparks(e.clientX, e.clientY);
      });
    }

    let ipodPct = 36;
    setInterval(() => {
      if (isSpinning) {
        tapeSeconds = (tapeSeconds + 1) % 3600;
        ipodPct = (ipodPct + 2.5) % 100;
      }
      if (wTapeClock) {
        const mm = String(Math.floor(tapeSeconds / 60)).padStart(2, '0');
        const ss = String(tapeSeconds % 60).padStart(2, '0');
        wTapeClock.textContent = `${tapeSide} · ${mm}:${ss}`;
      }
      if (wIpodProg) wIpodProg.style.width = `${Math.max(8, ipodPct)}%`;
      const vibe = VIBES[activeVibeIdx] || VIBES[0];
      if (wIpodSub && vibe) wIpodSub.textContent = `NOW PLAYING · ${vibe.bpm} BPM`;
      if (vuLedL && vuLedR) {
        const hot = isSpinning && (vuBoost || Math.random() > 0.62);
        vuLedL.classList.toggle('peak', hot);
        vuLedR.classList.toggle('peak', hot && Math.random() > 0.25);
      }
      if (wBounzy && window.BounzyEngine && Date.now() > manualWidgetMoodUntil) {
        window.BounzyEngine.update(wBounzy, { dark: false });
      }
    }, 650);

    const STAGE_RENDERERS = {
      vinyl: {
        label: 'VINYL TURNTABLE',
        cls: 'skin-vinyl',
        html: '<div class="stage-vinyl-platter spinning"><span></span></div>'
      },
      cassette: {
        label: 'CASSETTE DECK',
        cls: 'skin-cassette',
        html: '<div class="w-tape-box" style="width:100%;max-width:260px;"><span class="tape-spool spinning"></span><span class="tape-bridge">CHROME 90 · SIDE A</span><span class="tape-spool spinning"></span></div>'
      },
      cd: {
        label: 'CD JEWEL CASE',
        cls: 'skin-cd',
        html: '<div class="stage-vinyl-platter spinning" style="background:conic-gradient(#FFFBF0,#7CD4FF,#FF9DE2,#CCFF00,#FFFBF0);"><span></span></div>'
      },
      ipod: {
        label: 'CLICK-WHEEL PLAYER',
        cls: 'skin-ipod',
        html: '<div class="w-ipod-wheel" style="width:82px;height:82px;"><span style="width:26px;height:26px;"></span></div>'
      },
      poster: {
        label: 'EDITORIAL POSTER',
        cls: 'skin-poster',
        html: '<div style="border:2.5px solid #111;background:#FFFBF0;padding:12px 18px;border-radius:12px;box-shadow:4px 4px 0 #111;font-weight:900;text-align:center;">ISSUE 01 · SIDE A<br/><span style="font-size:0.75rem;opacity:0.75;">24-BIT STUDIO EDITION</span></div>'
      },
      visualizer: {
        label: 'BEAT VISUALIZER',
        cls: 'skin-visualizer',
        html: '<div style="display:flex;align-items:flex-end;gap:7px;height:86px;">' +
          [42, 74, 58, 86, 64, 80, 48, 70].map((h, i) =>
            `<span style="width:14px;height:${h}px;border-radius:5px;border:2px solid #111;background:${['#CCFF00','#FF4D9E','#7CD4FF','#FFD84D'][i%4]};"></span>`
          ).join('') + '</div>'
      }
    };

    if (stagePills && stagePreview && stageBadge && stageCenter) {
      stagePills.querySelectorAll('[data-stage]').forEach((btn) => {
        btn.addEventListener('click', (e) => {
          const key = btn.dataset.stage;
          const spec = STAGE_RENDERERS[key];
          if (!spec) return;
          stagePills.querySelectorAll('[data-stage]').forEach((b) => b.classList.toggle('active', b === btn));
          stagePreview.className = `stage-preview-box ${spec.cls}`;
          stageBadge.textContent = spec.label;
          stageCenter.innerHTML = spec.html;
          spawnSparks(e.clientX, e.clientY);
        });
      });
    }
  })();


  (function initReplaySuspenseSim() {
    const btn = document.getElementById('launchReplaySimBtn');
    const card = document.getElementById('replayCard');
    const hours = document.getElementById('replayHours');
    const track = document.getElementById('replayTopTrack');
    const artist = document.getElementById('replayTopArtist');
    const badge = document.getElementById('replayPeriodBadge');
    if (!btn || !card) return;
    let busy = false;
    btn.addEventListener('click', (e) => {
      if (busy) return;
      busy = true;
      spawnSparks(e.clientX, e.clientY);
      const origH = hours ? hours.textContent : '18.4 HRS';
      const origT = track ? track.textContent : 'Starlight Overdrive';
      const origA = artist ? artist.textContent : 'Midnight Collective';
      const origB = badge ? badge.textContent : 'WEEKLY REPLAY';
      card.style.transform = 'scale(0.95) rotate(-1.5deg)';
      if (badge) badge.textContent = 'COUNTING PLAYS...';
      if (hours) hours.textContent = '3... 2... 1...';
      if (track) track.textContent = 'HOLD EVERYTHING';
      if (artist) artist.textContent = 'Loading your #1 obsession';
      setTimeout(() => {
        card.style.transform = 'scale(1.03) rotate(1.2deg)';
        if (badge) badge.textContent = 'REVEALED!';
        if (hours) hours.textContent = origH;
        if (track) track.textContent = origT;
        if (artist) artist.textContent = origA;
        const rect = card.getBoundingClientRect();
        spawnSparks(rect.left + rect.width * 0.5, rect.top + rect.height * 0.4);
        setTimeout(() => {
          card.style.transform = '';
          if (badge) badge.textContent = origB;
          busy = false;
        }, 900);
      }, 950);
    });
  })();



  // Site v3: Hero Fading Phrases, Interactive Lab Bounzy, Auto-Choreo & Stage Swatches
  (function initBounzeSiteV3() {
    const fadeEl = document.getElementById('heroFadingPhrase');
    const phrases = [
      'Studio karaoke vocal removal with full bass punch',
      'Whole-word syllable lyrics locked to the singer',
      'Cross-network BOUNZE! Party with clean 6-char codes',
      'Audio-backed Replay stories & 1080p MP4 reels',
      '36 real-time home widgets & 16 custom app icons',
      'Seamless Picture-in-Picture & background video audio'
    ];
    let pIdx = 0;
    if (fadeEl) {
      setInterval(() => {
        fadeEl.classList.add('fading-out');
        setTimeout(() => {
          pIdx = (pIdx + 1) % phrases.length;
          fadeEl.textContent = phrases[pIdx];
          fadeEl.classList.remove('fading-out');
        }, 280);
      }, 3100);
    }

    const labBounzy = document.getElementById('labBounzy');
    const labMoodByTab = {
      karaoke: 'SINGING_KARAOKE',
      shelves: 'DANCING_GROOVE',
      radar: 'PARTY_JAM_HOST',
      replay: 'REPLAY_HYPE_REVEAL',
      stages: 'DJ_SCRATCH'
    };
    if (labBounzy && window.BounzyEngine) {
      window.BounzyEngine.attach(labBounzy, { mood: 'SINGING_KARAOKE', dark: false });
      labBounzy.addEventListener('click', (e) => {
        window.BounzyEngine.poke(labBounzy);
        spawnSparks(e.clientX, e.clientY);
      });
      document.querySelectorAll('.lab-tab').forEach((tab) => {
        tab.addEventListener('click', () => {
          const m = labMoodByTab[tab.dataset.lab] || 'DANCING_GROOVE';
          window.BounzyEngine.setMood(labBounzy, m);
          window.BounzyEngine.poke(labBounzy);
        });
      });
    }

    const autoBtn = document.getElementById('autoChoreoBtn');
    const bgSwatches = document.getElementById('stageBgSwatches');
    let autoDanceOn = true;
    if (autoBtn) {
      autoBtn.addEventListener('click', (e) => {
        autoDanceOn = !autoDanceOn;
        autoBtn.textContent = autoDanceOn ? 'Auto Dance: ON' : 'Auto Dance: OFF';
        autoBtn.setAttribute('aria-pressed', String(autoDanceOn));
        spawnSparks(e.clientX, e.clientY);
      });
    }
    setInterval(() => {
      if (!autoDanceOn || !playgroundBounzy || !window.BounzyEngine) return;
      const btns = playgroundMoodGrid ? Array.from(playgroundMoodGrid.querySelectorAll('button')) : [];
      if (btns.length > 0) {
        const nextIdx = (activePlayMoodIdx + 1) % btns.length;
        btns[nextIdx].click();
      }
    }, 3400);

    if (bgSwatches && playgroundStage) {
      bgSwatches.querySelectorAll('.s-swatch').forEach((sw) => {
        sw.addEventListener('click', (e) => {
          bgSwatches.querySelectorAll('.s-swatch').forEach((b) => b.classList.toggle('active', b === sw));
          playgroundStage.style.background = sw.dataset.bg || '#CCFF00';
          if (playgroundBounzy && window.BounzyEngine) window.BounzyEngine.poke(playgroundBounzy);
          spawnSparks(e.clientX, e.clientY);
        });
      });
    }
  })();


  (function initHeroFadePhrases() {
    const el = document.getElementById('heroFadePhrase');
    if (!el) return;
    const lines = [
      'Lossless 24-bit playback meets Neo-Brutalist tactile control.',
      'Sing loud with crisp studio instrumentals and whole-word synced lyrics.',
      'Host BOUNZE! Party jams across Wi-Fi, 4G, and 5G with a 6-char code.',
      'Pin 36 live home widgets and switch between 16 bespoke app icons.',
      'Unwrap audio-backed Replay stories and export 1080x1920 posters.'
    ];
    let idx = 0;
    setInterval(() => {
      el.classList.add('fading');
      setTimeout(() => {
        idx = (idx + 1) % lines.length;
        el.textContent = lines[idx];
        el.classList.remove('fading');
      }, 280);
    }, 3200);
  })();

})();
