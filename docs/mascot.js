window.BounzyEngine = (() => {
  const MOODS = {
    WINK_GUIDE: { label: 'WINK GUIDE', quip: 'HEY! TAP ME!', body: '#CCFF00', periodMs: 1040, amp: 0.068 },
    DANCING_GROOVE: { label: 'DANCING GROOVE', quip: 'GROOVIN!', body: '#CCFF00', periodMs: 560, amp: 0.095 },
    RUNNING: { label: 'SPEED RUN', quip: 'TOO FAST!!', body: '#CCFF00', periodMs: 320, amp: 0.095 },
    ANGRY_STOMP: { label: 'ANGRY STOMP', quip: 'WHO SKIPPED?!', body: '#FF6B57', periodMs: 320, amp: 0.055 },
    EMOTIONAL_TEARS: { label: 'BALLAD TEARS', quip: 'THIS BRIDGE HITS...', body: '#7CD4FF', periodMs: 1850, amp: 0.024 },
    SINGING_KARAOKE: { label: 'KARAOKE STAR', quip: 'LA LA LAAA!!', body: '#FF9DE2', periodMs: 620, amp: 0.10 },
    SHADES_COOL: { label: 'SHADES COOL', quip: '24-BIT ONLY.', body: '#CCFF00', periodMs: 1040, amp: 0.055 },
    DJ_SCRATCH: { label: 'DJ SCRATCH', quip: 'WICKA WICKA!', body: '#7CD4FF', periodMs: 520, amp: 0.08 },
    CROWN_CHAMPION: { label: 'CHAMPION', quip: '#1 LISTENER!', body: '#FFD84D', periodMs: 580, amp: 0.12 },
    SLEEPY_ZZZ: { label: 'SLEEPY ZZZ', quip: '5 MORE MINS...', body: '#C7B8FF', periodMs: 2100, amp: 0.028 },
    SYNTH_KEYTAR: { label: 'SYNTH KEYTAR', quip: 'SYNTH SOLO!!', body: '#FF9DE2', periodMs: 460, amp: 0.115 },
    DRUMMER_BEAT: { label: 'DRUMMER BEAT', quip: 'BA DUM TSS!', body: '#FF5C8A', periodMs: 310, amp: 0.12 },
    BREAKDANCE_SPIN: { label: 'BREAKDANCE', quip: 'WHEEEEE!!', body: '#CCFF00', periodMs: 440, amp: 0.13 },
    HEART_EYES_LOVE: { label: 'HEART EYES', quip: 'FAV TRACK!', body: '#FF9DE2', periodMs: 1300, amp: 0.05 },
    SEARCH_DETECTIVE: { label: 'SONG RADAR', quip: 'SCANNING BEAT...', body: '#7CD4FF', periodMs: 920, amp: 0.05 },
    DISCO_FEVER: { label: 'DISCO FEVER', quip: 'BOOGIE NIGHT!', body: '#FFD84D', periodMs: 520, amp: 0.105 },
    PARTY_JAM_HOST: { label: 'JAM HOST', quip: 'ROOM OPEN!', body: '#CCFF00', periodMs: 420, amp: 0.115 },
    BEAM_THROW_SEND: { label: 'BOUNZE IT', quip: 'BEAMING TRACK!', body: '#7CD4FF', periodMs: 390, amp: 0.11 },
    EUROVISION_STAGE_DIVA: { label: 'STAGE DIVA', quip: '12 POINTS!!', body: '#FFD84D', periodMs: 460, amp: 0.12 },
    KPOP_LIGHTSTICK_WAVE: { label: 'LIGHTSTICK', quip: 'ENCORE!!', body: '#FF9DE2', periodMs: 440, amp: 0.11 },
    MIDNIGHT_CITY_POP: { label: 'CITY POP', quip: 'NEON DRIVE', body: '#C7B8FF', periodMs: 680, amp: 0.068 },
    SYNTHWAVE_CRUISE: { label: 'SYNTHWAVE', quip: 'RETRO PULSE', body: '#FF785A', periodMs: 600, amp: 0.08 },
    LOFI_CAT_NAP: { label: 'LO-FI NAP', quip: 'COZY VIBES...', body: '#B7F0B1', periodMs: 1850, amp: 0.032 },
    REPLAY_HYPE_REVEAL: { label: 'REPLAY DROP', quip: 'TOP 1% FAN!', body: '#CCFF00', periodMs: 400, amp: 0.125 }
  };

  function rr(ctx, x, y, w, h, r) {
    const rad = Math.min(r, w / 2, h / 2);
    ctx.beginPath();
    ctx.moveTo(x + rad, y);
    ctx.arcTo(x + w, y, x + w, y + h, rad);
    ctx.arcTo(x + w, y + h, x, y + h, rad);
    ctx.arcTo(x, y + h, x, y, rad);
    ctx.arcTo(x, y, x + w, y, rad);
    ctx.closePath();
  }

  function ln(ctx, x1, y1, x2, y2, color, width) {
    ctx.save();
    ctx.strokeStyle = color;
    ctx.lineWidth = width;
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';
    ctx.beginPath();
    ctx.moveTo(x1, y1);
    ctx.lineTo(x2, y2);
    ctx.stroke();
    ctx.restore();
  }

  function circ(ctx, x, y, r, fill, stroke, strokeW) {
    ctx.save();
    ctx.beginPath();
    ctx.arc(x, y, r, 0, Math.PI * 2);
    if (fill) { ctx.fillStyle = fill; ctx.fill(); }
    if (stroke) { ctx.strokeStyle = stroke; ctx.lineWidth = strokeW || 2; ctx.stroke(); }
    ctx.restore();
  }

  function drawBounzyFrame(ctx, w, h, nowMs, opts) {
    const mood = opts.mood || 'WINK_GUIDE';
    const spec = MOODS[mood] || MOODS.WINK_GUIDE;
    const isDark = !!opts.dark;
    const secondary = opts.secondary || '#FF4D9E';
    const bodyColor = opts.stableBody ? (opts.bodyColor || '#CCFF00') : spec.body;
    const pokeBoost = opts.pokeBoost || 0;

    ctx.clearRect(0, 0, w, h);
    const unit = Math.min(w, h);
    const ink = '#111111';
    const rim = isDark ? '#F8FAFC' : ink;
    const sw = Math.max(2.3, unit * 0.044);

    const bouncePhase = ((nowMs % spec.periodMs) / spec.periodMs) * Math.PI * 2;
    const spinDeg = ((nowMs % 1800) / 1800) * 360;
    const blinkVal = (nowMs % 3200) / 3200;
    const rawWave = Math.sin(bouncePhase);
    const rawCos = Math.cos(bouncePhase);

    const lift = -Math.abs(rawWave) * unit * spec.amp - pokeBoost * unit * 0.14;
    let shakeX = 0;
    if (mood === 'ANGRY_STOMP') shakeX = rawWave * unit * 0.045;
    else if (mood === 'DRUMMER_BEAT' || mood === 'RUNNING' || mood === 'BEAM_THROW_SEND') shakeX = rawWave * unit * 0.06;
    else if (mood === 'DANCING_GROOVE' || mood === 'SYNTH_KEYTAR' || mood === 'DISCO_FEVER' || mood === 'PARTY_JAM_HOST' || mood === 'KPOP_LIGHTSTICK_WAVE' || mood === 'EUROVISION_STAGE_DIVA') shakeX = rawCos * unit * 0.07;
    else if (mood === 'BREAKDANCE_SPIN') shakeX = rawCos * unit * 0.09;
    else if (mood === 'HEART_EYES_LOVE' || mood === 'MIDNIGHT_CITY_POP') shakeX = rawCos * unit * 0.045;

    const squashAmt = (mood === 'DRUMMER_BEAT' || mood === 'CROWN_CHAMPION' || mood === 'BREAKDANCE_SPIN' || mood === 'REPLAY_HYPE_REVEAL') ? 0.10 :
      (mood === 'EMOTIONAL_TEARS' || mood === 'SLEEPY_ZZZ' || mood === 'LOFI_CAT_NAP') ? 0.025 : 0.055;
    const squashX = 1 + rawWave * squashAmt + pokeBoost * 0.12;
    const squashY = 1 - rawWave * squashAmt - pokeBoost * 0.08;

    let tiltDeg = rawCos * 3.8;
    if (mood === 'RUNNING' || mood === 'BEAM_THROW_SEND') tiltDeg = 12 + rawWave * 6;
    else if (mood === 'BREAKDANCE_SPIN') tiltDeg = spinDeg;
    else if (mood === 'DANCING_GROOVE' || mood === 'DISCO_FEVER' || mood === 'PARTY_JAM_HOST' || mood === 'KPOP_LIGHTSTICK_WAVE') tiltDeg = rawWave * 14;
    else if (mood === 'DRUMMER_BEAT' || mood === 'REPLAY_HYPE_REVEAL') tiltDeg = rawWave * 15;
    else if (mood === 'EMOTIONAL_TEARS') tiltDeg = -9 + rawWave * 3.5;
    else if (mood === 'SLEEPY_ZZZ' || mood === 'LOFI_CAT_NAP') tiltDeg = -6 + rawWave * 3;
    else if (mood === 'DJ_SCRATCH') tiltDeg = -4 + rawWave * 7;
    else if (mood === 'ANGRY_STOMP') tiltDeg = rawCos * 5;
    else if (mood === 'HEART_EYES_LOVE' || mood === 'EUROVISION_STAGE_DIVA') tiltDeg = rawCos * 11;
    else if (mood === 'CROWN_CHAMPION') tiltDeg = rawCos * 9;
    tiltDeg += pokeBoost * 24;

    const cx = w * 0.5 + shakeX;
    const cy = h * 0.54 + lift;

    if (mood === 'RUNNING') {
      for (let k = 0; k < 3; k++) {
        const ly = cy - unit * 0.16 + k * unit * 0.15;
        const len = unit * (0.14 + ((k + 1) % 2) * 0.08);
        const xEnd = cx - unit * 0.36;
        ln(ctx, Math.max(4, xEnd - len), ly, xEnd, ly, '#FF4D9E', sw * 0.78);
      }
    }

    const shadowScale = Math.max(0.45, Math.min(1, 1 - Math.abs(lift) / (unit * 0.25)));
    ctx.save();
    ctx.fillStyle = isDark ? 'rgba(255,255,255,0.16)' : 'rgba(17,17,17,0.24)';
    ctx.beginPath();
    ctx.ellipse(w * 0.5, h * 0.88, unit * 0.27 * shadowScale, unit * 0.045 * shadowScale, 0, 0, Math.PI * 2);
    ctx.fill();
    ctx.restore();

    const legTop = cy + unit * 0.20;
    const legBot = Math.max(h * 0.87, legTop + unit * 0.10);
    let leftSwing = rawWave * unit * 0.025;
    let rightSwing = -rawWave * unit * 0.025;
    if (mood === 'RUNNING') { leftSwing = rawWave * unit * 0.16; rightSwing = -rawWave * unit * 0.16; }
    else if (mood === 'DANCING_GROOVE' || mood === 'DISCO_FEVER' || mood === 'PARTY_JAM_HOST' || mood === 'KPOP_LIGHTSTICK_WAVE') { leftSwing = rawWave * unit * 0.095; rightSwing = rawCos * unit * 0.095; }
    else if (mood === 'EMOTIONAL_TEARS' || mood === 'SLEEPY_ZZZ' || mood === 'LOFI_CAT_NAP') { leftSwing = 0; rightSwing = 0; }
    const lFootY = mood === 'RUNNING' ? legBot - Math.abs(rawCos) * unit * 0.08 : legBot + leftSwing * 0.3;
    const rFootY = mood === 'RUNNING' ? legBot - Math.abs(rawWave) * unit * 0.08 : legBot + rightSwing * 0.3;

    if (isDark) {
      ln(ctx, cx - unit * 0.13, legTop, cx - unit * 0.15 + leftSwing, lFootY, rim, sw * 1.65);
      ln(ctx, cx + unit * 0.13, legTop, cx + unit * 0.15 + rightSwing, rFootY, rim, sw * 1.65);
    }
    ln(ctx, cx - unit * 0.13, legTop, cx - unit * 0.15 + leftSwing, lFootY, ink, sw * 1.15);
    ln(ctx, cx + unit * 0.13, legTop, cx + unit * 0.15 + rightSwing, rFootY, ink, sw * 1.15);

    const bodyW = unit * 0.58 * squashX;
    const bodyH = unit * 0.48 * squashY;
    const bodyLeft = cx - bodyW * 0.5;
    const bodyTop = cy - bodyH * 0.5;
    const bodyRad = unit * 0.17;

    ctx.save();
    ctx.translate(cx, cy);
    ctx.rotate((tiltDeg * Math.PI) / 180);
    ctx.translate(-cx, -cy);

    const armY = cy + unit * 0.04;
    const arm = (x1, y1, x2, y2, mult = 1.05) => {
      if (isDark) ln(ctx, x1, y1, x2, y2, rim, sw * (mult + 0.55));
      ln(ctx, x1, y1, x2, y2, ink, sw * mult);
    };
    if (mood === 'RUNNING') {
      arm(bodyLeft, armY, bodyLeft - unit * 0.13, armY + rawWave * unit * 0.12);
      arm(bodyLeft + bodyW, armY, bodyLeft + bodyW + unit * 0.13, armY - rawWave * unit * 0.12);
    } else if (mood === 'DANCING_GROOVE' || mood === 'CROWN_CHAMPION' || mood === 'DRUMMER_BEAT' || mood === 'DISCO_FEVER' || mood === 'BREAKDANCE_SPIN' || mood === 'PARTY_JAM_HOST' || mood === 'EUROVISION_STAGE_DIVA' || mood === 'REPLAY_HYPE_REVEAL') {
      arm(bodyLeft, armY, bodyLeft - unit * 0.15, armY - unit * 0.16 + rawWave * unit * 0.09);
      arm(bodyLeft + bodyW, armY, bodyLeft + bodyW + unit * 0.15, armY - unit * 0.16 - rawWave * unit * 0.09);
    } else if (mood === 'EMOTIONAL_TEARS') {
      arm(bodyLeft, armY, bodyLeft - unit * 0.06, armY + unit * 0.13);
      arm(bodyLeft + bodyW, armY, bodyLeft + bodyW + unit * 0.06, armY + unit * 0.13);
    } else if (mood === 'WINK_GUIDE' || mood === 'KPOP_LIGHTSTICK_WAVE' || mood === 'BEAM_THROW_SEND') {
      arm(bodyLeft, armY, bodyLeft - unit * 0.09, armY + unit * 0.07);
      arm(bodyLeft + bodyW, armY, bodyLeft + bodyW + unit * 0.16, armY - unit * 0.21 + rawWave * unit * 0.07, 1.15);
    } else {
      arm(bodyLeft, armY, bodyLeft - unit * 0.09, armY + unit * 0.04);
      arm(bodyLeft + bodyW, armY, bodyLeft + bodyW + unit * 0.09, armY + unit * 0.04);
    }

    const archRx = bodyW * 0.59, archRy = bodyH * 0.58, archCy = bodyTop + bodyH * 0.34;
    const drawArch = (color, lw, sA, eA) => {
      ctx.save(); ctx.strokeStyle = color; ctx.lineWidth = lw; ctx.lineCap = 'round';
      ctx.beginPath(); ctx.ellipse(cx, archCy, archRx, archRy, 0, sA, eA); ctx.stroke(); ctx.restore();
    };
    if (isDark) drawArch(rim, sw * 1.95, Math.PI * 1.05, Math.PI * 1.95);
    drawArch(ink, sw * 1.45, Math.PI * 1.05, Math.PI * 1.95);
    drawArch(secondary, sw * 0.55, Math.PI * 1.08, Math.PI * 1.92);

    const cupW = unit * 0.11, cupH = unit * 0.21, cupY = cy - cupH * 0.52;
    const cupPulse = (mood === 'DJ_SCRATCH' || mood === 'DRUMMER_BEAT' || mood === 'DANCING_GROOVE' || mood === 'PARTY_JAM_HOST') ? Math.abs(rawWave) * unit * 0.025 : 0;
    [bodyLeft - cupW * 0.65 - cupPulse, bodyLeft + bodyW - cupW * 0.35 + cupPulse].forEach((cupX, idx) => {
      rr(ctx, cupX, cupY, cupW, cupH, unit * 0.05);
      ctx.fillStyle = idx === 0 ? secondary : '#7CD4FF'; ctx.fill();
      ctx.strokeStyle = isDark ? rim : ink; ctx.lineWidth = sw * 0.85; ctx.stroke();
    });

    rr(ctx, bodyLeft + sw * 0.9, bodyTop + sw * 0.9, bodyW, bodyH, bodyRad);
    ctx.fillStyle = isDark ? 'rgba(248,250,252,0.85)' : ink; ctx.fill();

    rr(ctx, bodyLeft, bodyTop, bodyW, bodyH, bodyRad);
    ctx.fillStyle = bodyColor; ctx.fill();
    rr(ctx, bodyLeft + unit * 0.06, bodyTop + unit * 0.045, bodyW - unit * 0.12, unit * 0.055, unit * 0.03);
    ctx.fillStyle = 'rgba(255,255,255,0.38)'; ctx.fill();
    rr(ctx, bodyLeft, bodyTop, bodyW, bodyH, bodyRad);
    ctx.strokeStyle = ink; ctx.lineWidth = sw; ctx.stroke();

    const eyeY = cy - bodyH * 0.07, eyeSep = bodyW * 0.21, eyeR = unit * 0.052;
    const isBlinking = blinkVal > 0.94;
    if (mood === 'SHADES_COOL' || mood === 'DJ_SCRATCH' || mood === 'SYNTHWAVE_CRUISE' || mood === 'MIDNIGHT_CITY_POP') {
      const lw = bodyW * 0.33, lh = bodyH * 0.24, lL = cx - eyeSep - lw * 0.5, rL = cx + eyeSep - lw * 0.5, lT = eyeY - lh * 0.5;
      rr(ctx, lL, lT, lw, lh, unit * 0.03); ctx.fillStyle = ink; ctx.fill();
      rr(ctx, rL, lT, lw, lh, unit * 0.03); ctx.fillStyle = ink; ctx.fill();
      ln(ctx, lL + lw, eyeY - lh * 0.1, rL, eyeY - lh * 0.1, ink, sw * 0.9);
      ln(ctx, lL + lw * 0.22, lT + lh * 0.72, lL + lw * 0.58, lT + lh * 0.22, '#FFFFFF', sw * 0.55);
      ln(ctx, rL + lw * 0.22, lT + lh * 0.72, rL + lw * 0.58, lT + lh * 0.22, '#FFFFFF', sw * 0.55);
    } else if (mood === 'SLEEPY_ZZZ' || mood === 'LOFI_CAT_NAP') {
      [cx - eyeSep, cx + eyeSep].forEach((ex) => {
        ctx.save(); ctx.strokeStyle = ink; ctx.lineWidth = sw * 0.88; ctx.lineCap = 'round';
        ctx.beginPath(); ctx.moveTo(ex - eyeR, eyeY); ctx.quadraticCurveTo(ex, eyeY + eyeR * 0.85, ex + eyeR, eyeY); ctx.stroke(); ctx.restore();
      });
    } else if (mood === 'HEART_EYES_LOVE') {
      [cx - eyeSep, cx + eyeSep].forEach((ex) => {
        circ(ctx, ex - eyeR * 0.42, eyeY - eyeR * 0.18, eyeR * 0.62, '#FF2E7E');
        circ(ctx, ex + eyeR * 0.42, eyeY - eyeR * 0.18, eyeR * 0.62, '#FF2E7E');
        ctx.save(); ctx.fillStyle = '#FF2E7E'; ctx.beginPath();
        ctx.moveTo(ex - eyeR * 0.96, eyeY + eyeR * 0.05); ctx.lineTo(ex, eyeY + eyeR * 1.15); ctx.lineTo(ex + eyeR * 0.96, eyeY + eyeR * 0.05); ctx.closePath(); ctx.fill(); ctx.restore();
      });
    } else if (mood === 'ANGRY_STOMP') {
      [cx - eyeSep, cx + eyeSep].forEach((ex) => { circ(ctx, ex, eyeY + unit * 0.015, eyeR * 0.92, ink); circ(ctx, ex, eyeY, eyeR * 0.28, '#FFFFFF'); });
      ln(ctx, cx - eyeSep - eyeR * 1.1, eyeY - eyeR * 1.25, cx - eyeSep + eyeR * 0.95, eyeY - eyeR * 0.45, ink, sw * 0.95);
      ln(ctx, cx + eyeSep + eyeR * 1.1, eyeY - eyeR * 1.25, cx + eyeSep - eyeR * 0.95, eyeY - eyeR * 0.45, ink, sw * 0.95);
    } else if (mood === 'EMOTIONAL_TEARS') {
      [cx - eyeSep, cx + eyeSep].forEach((ex, idx) => {
        circ(ctx, ex, eyeY, eyeR * 0.98, ink); circ(ctx, ex - eyeR * 0.2, eyeY - eyeR * 0.25, eyeR * 0.44, '#FFFFFF');
        ln(ctx, ex, eyeY + eyeR * 0.9, ex, eyeY + bodyH * 0.36, '#38BDF8', sw * 0.72);
        const tp = ((bouncePhase / (Math.PI * 2)) + idx * 0.45) % 1;
        circ(ctx, ex, eyeY + eyeR * 1.1 + tp * bodyH * 0.28, unit * 0.032, `rgba(56,189,248,${1 - tp * 0.65})`);
      });
    } else {
      if (isBlinking) ln(ctx, cx - eyeSep - eyeR, eyeY, cx - eyeSep + eyeR, eyeY, ink, sw);
      else { circ(ctx, cx - eyeSep, eyeY, eyeR, ink); circ(ctx, cx - eyeSep - eyeR * 0.25, eyeY - eyeR * 0.25, eyeR * 0.36, '#FFFFFF'); }
      if (mood === 'WINK_GUIDE' || mood === 'CROWN_CHAMPION' || mood === 'REPLAY_HYPE_REVEAL' || isBlinking) {
        ctx.save(); ctx.strokeStyle = ink; ctx.lineWidth = sw * 0.95; ctx.lineCap = 'round';
        ctx.beginPath(); ctx.moveTo(cx + eyeSep - eyeR, eyeY + eyeR * 0.15); ctx.quadraticCurveTo(cx + eyeSep, eyeY - eyeR * 0.9, cx + eyeSep + eyeR, eyeY + eyeR * 0.15); ctx.stroke(); ctx.restore();
      } else {
        circ(ctx, cx + eyeSep, eyeY, eyeR, ink); circ(ctx, cx + eyeSep - eyeR * 0.25, eyeY - eyeR * 0.25, eyeR * 0.36, '#FFFFFF');
      }
    }

    circ(ctx, cx - eyeSep * 1.48, eyeY + unit * 0.07, unit * 0.036, 'rgba(255,107,169,0.78)');
    circ(ctx, cx + eyeSep * 1.48, eyeY + unit * 0.07, unit * 0.036, 'rgba(255,107,169,0.78)');

    const mouthY = cy + bodyH * 0.14;
    if (mood === 'ANGRY_STOMP' || mood === 'EMOTIONAL_TEARS') {
      ctx.save(); ctx.strokeStyle = ink; ctx.lineWidth = sw * 0.95; ctx.lineCap = 'round';
      ctx.beginPath(); ctx.moveTo(cx - unit * 0.085, mouthY + unit * 0.04); ctx.quadraticCurveTo(cx, mouthY - unit * 0.055, cx + unit * 0.085, mouthY + unit * 0.04); ctx.stroke(); ctx.restore();
    } else if (mood === 'SLEEPY_ZZZ' || mood === 'LOFI_CAT_NAP') {
      circ(ctx, cx, mouthY + unit * 0.01, unit * 0.035, ink);
    } else {
      ctx.save(); ctx.fillStyle = ink; ctx.beginPath();
      ctx.moveTo(cx - unit * 0.095, mouthY - unit * 0.01);
      ctx.lineTo(cx + unit * 0.095, mouthY - unit * 0.01);
      ctx.quadraticCurveTo(cx, mouthY + unit * 0.125, cx - unit * 0.095, mouthY - unit * 0.01);
      ctx.closePath(); ctx.fill(); ctx.restore();
      circ(ctx, cx, mouthY + unit * 0.05, unit * 0.032, '#FF4D9E');
    }

    if (mood === 'PARTY_JAM_HOST' || mood === 'DJ_SCRATCH') {
      circ(ctx, cx - unit * 0.34, cy + unit * 0.25, unit * 0.09, ink, rim, sw * 0.5);
      circ(ctx, cx - unit * 0.34, cy + unit * 0.25, unit * 0.036, '#CCFF00');
      circ(ctx, cx + unit * 0.34, cy + unit * 0.25, unit * 0.09, ink, rim, sw * 0.5);
      circ(ctx, cx + unit * 0.34, cy + unit * 0.25, unit * 0.036, '#FF4D9E');
    } else if (mood === 'BEAM_THROW_SEND') {
      const bx = cx + unit * 0.30 + Math.abs(rawWave) * unit * 0.11;
      const by = cy - unit * 0.28 - Math.abs(rawWave) * unit * 0.07;
      ln(ctx, cx + unit * 0.15, cy - unit * 0.08, bx, by, '#7CD4FF', sw * 0.85);
      circ(ctx, bx, by, unit * 0.055, '#CCFF00', ink, 1.8);
    } else if (mood === 'EUROVISION_STAGE_DIVA') {
      ln(ctx, cx - unit * 0.42, cy - unit * 0.44, cx - unit * 0.06 + rawWave * unit * 0.08, cy + unit * 0.28, 'rgba(255,216,77,0.65)', sw * 1.1);
      ln(ctx, cx + unit * 0.42, cy - unit * 0.44, cx + unit * 0.06 - rawWave * unit * 0.08, cy + unit * 0.28, 'rgba(255,77,158,0.65)', sw * 1.1);
    } else if (mood === 'KPOP_LIGHTSTICK_WAVE') {
      const lx = cx + unit * 0.33 + rawWave * unit * 0.10, ly = cy - unit * 0.26;
      ln(ctx, cx + unit * 0.26, cy + unit * 0.12, lx, ly, ink, sw * 0.78);
      circ(ctx, lx, ly, unit * 0.095, 'rgba(255,157,226,0.55)');
      circ(ctx, lx, ly, unit * 0.065, '#FF4D9E', ink, 1.8);
    } else if (mood === 'CROWN_CHAMPION') {
      ctx.save(); ctx.fillStyle = '#FFD84D'; ctx.strokeStyle = ink; ctx.lineWidth = sw * 0.72;
      ctx.beginPath();
      ctx.moveTo(cx - unit * 0.16, bodyTop - unit * 0.04);
      ctx.lineTo(cx - unit * 0.20, bodyTop - unit * 0.20);
      ctx.lineTo(cx - unit * 0.07, bodyTop - unit * 0.12);
      ctx.lineTo(cx, bodyTop - unit * 0.24);
      ctx.lineTo(cx + unit * 0.07, bodyTop - unit * 0.12);
      ctx.lineTo(cx + unit * 0.20, bodyTop - unit * 0.20);
      ctx.lineTo(cx + unit * 0.16, bodyTop - unit * 0.04);
      ctx.closePath(); ctx.fill(); ctx.stroke(); ctx.restore();
    } else if (mood === 'REPLAY_HYPE_REVEAL') {
      const cols = ['#CCFF00', '#FF4D9E', '#7CD4FF', '#FFD84D'];
      for (let i = 0; i < 6; i++) {
        const a = (i * Math.PI) / 3 + rawWave * 0.25;
        circ(ctx, cx + Math.cos(a) * unit * 0.40, cy - unit * 0.04 + Math.sin(a) * unit * 0.34, unit * 0.032, cols[i % cols.length], ink, 1.2);
      }
    } else if (mood === 'DRUMMER_BEAT') {
      const lx = cx - unit * 0.36, ly = cy - unit * 0.16 + rawWave * unit * 0.09;
      const rx = cx + unit * 0.36, ry = cy - unit * 0.16 - rawWave * unit * 0.09;
      ln(ctx, cx - unit * 0.20, cy + unit * 0.04, lx, ly, '#FFD84D', sw * 0.72);
      ln(ctx, cx + unit * 0.20, cy + unit * 0.04, rx, ry, '#FFD84D', sw * 0.72);
      circ(ctx, lx, ly, unit * 0.04, '#CCFF00', ink, 1.8);
      circ(ctx, rx, ry, unit * 0.04, '#FF4D9E', ink, 1.8);
    } else if (mood === 'DISCO_FEVER') {
      const dy = cy - unit * 0.41;
      circ(ctx, cx, dy, unit * 0.075, '#E2E8F0', ink, sw * 0.5);
      circ(ctx, cx + rawCos * unit * 0.03, dy, unit * 0.024, '#CCFF00');
    } else if (mood === 'MIDNIGHT_CITY_POP' || mood === 'SYNTHWAVE_CRUISE') {
      circ(ctx, cx + unit * 0.34, cy - unit * 0.30, unit * 0.085, '#FF4D9E', ink, 1.6);
      ln(ctx, cx + unit * 0.26, cy - unit * 0.28, cx + unit * 0.42, cy - unit * 0.28, '#FFD84D', 1.8);
    } else if (mood === 'LOFI_CAT_NAP') {
      circ(ctx, cx + unit * 0.30, cy + unit * 0.24, unit * 0.075, '#FFB86C', ink, 1.6);
    } else if (mood === 'SINGING_KARAOKE') {
      const mx = cx + unit * 0.30, my = cy + unit * 0.06 + rawWave * unit * 0.04;
      ln(ctx, mx - unit * 0.04, my + unit * 0.14, mx, my, ink, sw * 0.9);
      circ(ctx, mx, my, unit * 0.06, '#E2E8F0', ink, sw * 0.55);
    }

    ctx.restore();
  }

  const registry = new Map();
  const visibleCanvases = new Set();
  const observer = typeof IntersectionObserver !== 'undefined'
    ? new IntersectionObserver((entries) => {
        for (const item of entries) {
          if (item.isIntersecting) visibleCanvases.add(item.target);
          else visibleCanvases.delete(item.target);
        }
      }, { rootMargin: '120px' })
    : null;

  function attach(canvas, opts) {
    if (!canvas) return null;
    const baseW = Number(canvas.dataset.baseW || canvas.getAttribute('width') || canvas.clientWidth || 120);
    const baseH = Number(canvas.dataset.baseH || canvas.getAttribute('height') || canvas.clientHeight || 120);
    canvas.dataset.baseW = String(baseW);
    canvas.dataset.baseH = String(baseH);
    canvas.style.width = baseW + 'px';
    canvas.style.height = baseH + 'px';
    const entry = {
      canvas,
      ctx: canvas.getContext('2d'),
      baseW,
      baseH,
      opts: Object.assign({ mood: 'WINK_GUIDE', dark: false, pokeBoost: 0 }, opts)
    };
    registry.set(canvas, entry);
    visibleCanvases.add(canvas);
    if (observer) observer.observe(canvas);
    return entry;
  }

  function update(canvas, patch) {
    const entry = registry.get(canvas);
    if (entry) Object.assign(entry.opts, patch);
  }

  function setMood(canvas, mood) {
    if (!MOODS[mood]) return;
    update(canvas, { mood });
  }

  function poke(canvas) {
    const entry = registry.get(canvas);
    if (entry) entry.opts.pokeBoost = 1.0;
  }

  function tick(now) {
    if (!document.hidden) {
      for (const [canvas, entry] of registry.entries()) {
        if (!document.body.contains(canvas)) {
          if (observer) observer.unobserve(canvas);
          visibleCanvases.delete(canvas);
          registry.delete(canvas);
          continue;
        }
        if (observer && !visibleCanvases.has(canvas)) continue;
        if (entry.opts.pokeBoost > 0.01) entry.opts.pokeBoost *= 0.88;
        else entry.opts.pokeBoost = 0;

        const dpr = Math.min(window.devicePixelRatio || 1, 2);
        const cssW = Math.min(Math.max(entry.baseW || 84, 44), 260);
        const cssH = Math.min(Math.max(entry.baseH || 84, 44), 260);
        const targetW = Math.round(cssW * dpr);
        const targetH = Math.round(cssH * dpr);
        if (canvas.width !== targetW || canvas.height !== targetH) {
          canvas.width = targetW;
          canvas.height = targetH;
        }
        if (entry.ctx) {
          entry.ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
          drawBounzyFrame(entry.ctx, cssW, cssH, now, entry.opts);
        }
      }
    }
    requestAnimationFrame(tick);
  }

  requestAnimationFrame(tick);

  return { MOODS, attach, update, setMood, poke };
})();
