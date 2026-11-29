# ORNG: Master Build Prompt (Final)

Copy everything below the line into your AI builder. It is written to be built in phases so nothing gets truncated.

---

## 0. Role & Mission

You are a senior product designer and full-stack engineer. Build **ORNG**, a complete, production-grade, **100% offline-capable** pastel music player for desktop and mobile browsers (installable PWA). ORNG plays local hi-res audio, shows synced and unsynced lyrics, and feels like a cozy collection of physical media: shelves, vinyl, cassettes, CDs, books, and iPods.

**Brand rule (critical):** The app is named ORNG, but the **default theme must never be orange**. Launch in a soft non-orange pastel (*Lavender Milk*). Orange is **not banned**: *Pastel Peach*, *Apricot Cream*, and *Warm Tangerine* ship as selectable themes and accent colors, and album-art tinting may produce orange tones naturally.

**Execution rules:**

1. No stubs, no “coming soon”, no TODO comments, no fake buttons. Every control, toggle, slider, tab, modal, theme, shelf, widget, visualizer, companion action, and game is wired to real working logic and persists.
2. Build in the **phases in Section 17**. Finish and verify each phase before the next. Never summarize or skip a feature to save space; if output limits are reached, stop at a clean module boundary and continue in the next message.
3. Where a browser limitation makes something literally impossible, implement the closest real alternative and list it in a short “Platform Notes” panel inside Settings (see Section 12). Never fake it silently.

---

## 1. Design System (the foundation for everything)

### 1.1 Tokens

Define all design values as CSS custom properties so every theme is just a token set: colors (bg, surface, surface-2, ink, ink-muted, accent, accent-2, success, warning, danger), radius scale, shadow scale, blur, border style, motion durations, and easing curves. No hard-coded colors in components.

### 1.2 Typography (only these fonts)

- **TT Bluescreens:** hero track title, album headers, big timestamps, stat numbers, game scores, widget headers.
- **Inter:** UI controls, navigation, lists, settings, lyrics.
- **Helvetica / Helvetica Neue:** alternate neo-grotesk pairing and print-style themes.
- Bundle all fonts locally (woff2) so they work offline. TT Bluescreens is a licensed font: load it from a local file the user places in the app’s fonts folder (or imports in Settings), and use a graceful fallback stack (*Inter, Helvetica Neue, Helvetica, system-ui, sans-serif*) so layout never shifts or breaks if it is missing.
- Optional pairing switcher in Settings: *TT Bluescreens + Inter*, *Helvetica Neue Clean*, *Inter + Helvetica Mono-style numerals*, *System Neo-Grotesk*. Fonts stay limited to this family set; no cursive or cartoon fonts anywhere.
- **Scale (never too small, never too big):** hero title 24 to 28px, section headings 18 to 22px, body and lists 14 to 15px, metadata and badges 12 to 13px at high contrast (minimum 4.5:1), active lyric 19 to 24px with line-height 1.6. Provide a UI text size setting (90% / 100% / 110% / 125%) that scales this whole scale proportionally.

### 1.3 Layout & Alignment

- Strict **8px grid**. All spacing, icon boxes, and component heights are multiples of 4 or 8.
- Zero overlap, zero clipped text, zero horizontal scroll, zero layout shift. Long text truncates with ellipsis; optional marquee only on the actively playing title.
- Icons optically centered inside buttons, consistent stroke weight (single icon set, 1.75px stroke), baseline-aligned with labels.
- **Desktop:** left sidebar, main stage, slide-out right panel (Queue, Lyrics, Visualizer, Info), persistent bottom player bar.
- **Mobile:** bottom navigation, floating mini-player, swipe-up full-screen Now Playing sheet, safe-area insets respected, minimum 44×44px touch targets.
- Support light and dark system preference, `prefers-reduced-motion` (replace motion with fades), and full keyboard focus rings.

---

## 2. Theme & Skin Studio (30+ looks, switchable live)

### 2.1 Pastel color themes (token sets)

*Lavender Milk* (default), *Matcha Cream*, *Sakura Cloud*, *Blueberry Frost*, *Buttercream Vanilla*, *Mint Milk*, *Periwinkle Mist*, *Cotton Candy Sky*, *Rose Quartz*, *Pastel Peach*, *Apricot Cream*, *Warm Tangerine*, *Lilac Dusk*, *Seafoam Latte*, *Monochrome Editorial* (white, soft gray, charcoal ink), and *Pastel Dark* (deep plum-slate with soft pastel accents).

### 2.2 Tactile hardware & media skins (full interactive UI layouts)

- **iPod Classic:** pastel anodized aluminum body, working circular **click wheel** (circular drag scrolls menus and adjusts volume; center select; Menu, Play/Pause, Next, Prev), backlit LCD with battery icon, and a **Cover Flow** album browser with perspective carousel.
- **CD Jewel Case & Discman:** glossy transparent case with holographic disc shimmer, spinning disc, optional flip-top Discman lid view with anti-skip buffer badge, Y2K silver-pastel accents.
- **Vinyl Turntable:** spinning platter with album art label, animated tonearm that lowers onto the groove on play, pitch fader bound to playback speed, subtle grain, mechanical buttons.
- **Cassette Deck:** translucent shell, reels that spin at rates matching playback position (more tape on the supply side early, shifting as the song progresses), handwritten-style label drawn in an Inter-based label treatment, chunky Play/Rewind/FF/Eject keys, needle VU meters driven by the real analyser.
- **Mini-Disc / Pocket Player:** compact segmented-LCD readouts and tactile buttons.
- **Book / Journal / Photobook:** open two-page spread on cream or pastel paper. Left page: framed art, liner notes, collectible photo inserts. Right page: tracklist or synced lyrics. Real page-turn animation (CSS 3D), chapter numbers, ribbon bookmark.
- **Bookshelf Studio:** the whole library as a cozy multi-tier shelf (see Section 3).
- **Editorial Magazine / Gallery:** museum typography, 1px grid lines, generous whitespace, gallery-framed art.

### 2.3 Extras

- **Album-art pastel extractor:** toggle that samples the cover (canvas, k-means or median-cut), pastelizes the dominant colors (cap saturation, lift lightness), and tints tokens with a smooth transition. Contrast must stay AA after tinting.
- **Custom Theme Builder:** background, accent (full pastel spectrum including peach and orange), glass blur, corner radius, border style, and decorative elements (sparkles, grid paper, dot matrix, minimal stickers). Live preview, unlimited saved custom themes, export and import as JSON.
- Skins and color themes combine independently (any color theme on any skin where it makes sense).

---

## 3. Shelf & Collection System

- **Shelf styles:** Pastel Wood Bookshelf, Floating Frosted Glass Shelf, Acrylic CD Rack, Record-Store Vinyl Crate (flip sleeves front to back), Cozy Desk Hutch.
- **Spine view and cover view** toggle. Spines are procedurally generated from album title, artist, and palette (varied heights and widths, type set in Inter or TT Bluescreens). Hover or focus slides the item forward; click or Enter pulls it out.
- **Inspection modal:** flip the case to see the back tracklist; slide vinyl from sleeve; open the jewel case; flip through the digital booklet, liner notes, and collectible cards.
- **Organization:** user categories (Favorites, Chill, Hi-Res, Moods), shelf dividers, drag-and-drop between shelves, auto-sort (artist, year, color gradient, recently added).
- **Decor:** unlockable potted plants, tiny books, fairy lights, bookends, and the companion perched on the edge. Decor is bought with Note Coins (Section 9).

---

## 4. Offline-First Architecture

- Installable **PWA** with a Service Worker that precaches the full app shell, fonts, icons, WASM decoders, and demo assets. Verify the app opens and every feature works in Airplane Mode.
- **IndexedDB** for tracks (audio blobs or File System Access handles), art, lyrics, playlists, shelves, settings, stats, companion state, scores. Use the origin private file system where available. Request persistent storage and show a storage meter.
- **Backup and restore:** export and import the full profile as one `.json` (or `.zip` including audio when chosen). Versioned schema with migrations.
- Zero network calls at runtime. No analytics, no CDN dependencies.
- **Preloaded demo tracks:** generate 5 original short demo tracks procedurally (Web Audio synthesis, so there are no licensing issues) with matching `.lrc` lyrics and generative covers, so every feature works on first launch.

---

## 5. Universal Audio Engine

- **Formats:** FLAC, WAV, MP3, M4A/AAC, OGG, Opus, AIFF, WebM, ALAC. Use native `decodeAudioData`/media elements first; for formats the browser cannot decode (commonly AIFF and ALAC), bundle offline WASM decoders and route through the same Web Audio graph. If a file truly cannot be decoded, show a friendly toast with the reason instead of failing silently.
- **Technical badges:** read real metadata (codec, bit depth, sample rate, bitrate, channels) and show badges like `FLAC · 24-bit · 96 kHz · 1411 kbps`. Show “Hi-Res” only when it is actually true (above 16-bit/44.1 kHz).
- **Controls:** Play/Pause, Prev/Next, Restart, skip ±5/10/15/30s, Shuffle (standard and Smart Shuffle avoiding same artist/album back-to-back), Repeat (off, all, one, A-B loop), volume with mute, keyboard and Media Session hardware key support.
- **Gapless and crossfade:** gapless via pre-buffering the next track; crossfade 0 to 12s with equal-power curves; optional BPM-aware transition alignment.
- **Speed and pitch:** 0.25x to 3.0x with pitch-preserve toggle. Presets: Slowed + Reverb, Nightcore, Lo-Fi Radio, Acoustic Warmth (each sets speed, EQ, and reverb together and is editable).
- **Karaoke mode:** real-time center-channel cancellation (mid/side) with a strength slider.
- **A-B loop, bookmarks, trimmer:** set A and B on the waveform with drag handles; timestamped bookmarks with notes; trim a selection and export as WAV (and a ringtone-length preset).
- **Waveform scrubber:** precomputed peaks cached in IndexedDB, hover time preview, drag-seek with no lag, buffered range display.
- **Loudness:** ReplayGain tags honored plus computed loudness normalization toggle; Skip Silence detector with threshold control.

---

## 6. DSP & Equalizer

- **10-band graphic EQ** (32 Hz to 16 kHz) with vertical sliders, a smooth live response curve, preamp, reset, and A/B compare.
- **15+ presets:** Flat, Vocal Boost, Bass Boost, Treble Boost, Acoustic, Lo-Fi, Classical, Pop, Rock, Jazz, Electronic, Late Night, Studio Monitor, Podcast, Small Speakers. Unlimited custom presets; per-track and per-album EQ assignment.
- **Effects:** Bass Boost, Stereo Widener, 8D Auto-Panner (adjustable orbit speed), L/R Balance, Mono Downmix, Reverb (Small Room, Concert Hall, Cathedral, Dreamy Cloud via generated impulse responses), with wet/dry controls.
- Clipping protection (limiter) always on after the chain, with a clip indicator.

---

## 7. Visualizer Studio (thousands of combinations, 60fps)

A modular engine driven by `AnalyserNode` FFT, waveform data, and a real beat/onset detector. Final visual = **Geometry × Motion × Palette × Reactivity × Parameters**.

- **22 geometries:** Floating Bars, Liquid Sine Ribbons, Circular Album-Art Halo, Particle Constellation, Kaleidoscope, Ribbon Mesh, Blooming Floral Rings, Minimal Oscilloscope, Floating Bubbles, Isometric Cubes, Starfield Warp, Soundwave Topography, Origami Polygons, Reactive Grid, Aura Cloud Blobs, Cassette Reels, Spinning Vinyl, CD Spinner, Dot Matrix, Typographic Beat Pulse (TT Bluescreens), Pastel Lava Lamp, Paper Lantern Rain.
- **15 motion modifiers:** Gravity Bounce, Zero-G Float, Orbital Spin, Mirror Symmetry (2x/4x/8x), Fluid Ripple, Spring Elasticity, Spiral Vortex, Pendulum Sway, Breath Pulse, Magnetic Cursor/Touch Attraction, Drift, Wobble, Shatter and Reform, Wave Propagation, Gentle Zoom.
- **14 palettes** (pastel, plus peach and tangerine sets, plus album-art-derived) and **8 reactivity modes** (Bass, Mid/Vocal, Treble Sparkle, Full Spectrum, BPM Beat-Snap, Chill Ambient, Onset-Triggered, Dynamics-Driven).
- That is 22 × 15 × 14 × 8 = **36,960 base combinations**, before the parameter sliders. Show this live count in the UI computed from the actual registries, not hard-coded.
- **Controls:** density, glow softness, speed, symmetry, blur, color harmony, trail length, reactivity gain. **Surprise Me** randomizer, unlimited saved favorites, shareable preset codes, auto-cycle every N seconds or on track change.
- **Theater / Screensaver mode:** all chrome hidden, floating minimal track info and lyrics, tap to reveal controls, Wake Lock to keep the screen on, burn-in drift.
- Performance: Canvas2D/WebGL with an adaptive quality governor that lowers particle counts if frame time exceeds budget, and pauses rendering when the tab is hidden.

---

## 8. Lyrics Engine

- **Formats:** synced `.lrc` (`[mm:ss.xx]`, multiple timestamps per line, `[offset:]`), enhanced word-by-word (`<mm:ss.xx>`) with karaoke-style word fill, plain unsynced text, embedded tags (USLT/SYLT, Vorbis LYRICS), and automatic pairing by filename or by matching artist/title.
- **Interaction:** click or tap a line to seek, smooth auto-scroll with the active line scaled and inactive lines softly blurred, manual scroll that pauses auto-follow with a “Resume” chip, timing offset buttons (−0.5s, −0.1s, +0.1s, +0.5s) saved per track.
- **Translation/romanization:** dual-line display with a second `.lrc` or inline pairing.
- **LRC Studio:** paste or load plain lyrics, tap a key (Space or Enter) to stamp each line in real time while the track plays, nudge individual stamps, preview live, undo/redo, and export `.lrc` (plain or enhanced).
- **Lyric Card Generator:** pick lines, choose a pastel template and font pairing, preview, and export as PNG (canvas, fully offline).

---

## 9. Music Companion

- **Six companions** (original, tasteful vector art, animated with CSS/SVG or canvas): Sleepy Mochi Cat, Fluffy Cloud Bunny, Tiny Pastel Ghost, Mini Shiba, Little Star Spirit, Tiny Vinyl Bear.
- **Reactivity:** tiny headphones; bobs in sync with detected BPM; sways on ballads; naps with floating `zZz` when paused; holds a microphone in Lyrics/Karaoke mode; reacts to skips, loops, and long listening streaks.
- **Interaction:** tap or pet for springy reactions, hearts, sparkles, and small status bubbles. Optional low-frequency idle chatter that can be turned off.
- **Wardrobe and room:** earn **Note Coins** from listening time and game wins; spend them on accessories (beret, sunglasses, bow, scarf, headphones, tiny plant, cozy rug), shelf decor, themes, and visualizer geometries. Placement modes: Corner Buddy, Mini-Player, Shelf Perch, Stage, Hidden.
- Anti-farming rules: coins from listening accrue only during real playback, capped per day, shown in a transparent coin ledger.

---

## 10. ORNG Arcade (offline, music-reactive)

1. **Rhythm Tap:** 4 lanes; notes generated from the current song’s analyzed onsets and BPM (analyze offline once per track and cache the beat map); keyboard and touch input; Perfect/Good/Miss windows, combo multiplier, accuracy grade, per-song high scores. Latency calibration screen.
2. **Guess the Track:** 3s, 5s, or 10s snippets from the library or demos; multiple-choice title or artist; timer, streaks, difficulty levels.
3. **Lyric Fill-in-the-Blank:** pulls lines from `.lrc` or plain lyrics, hides a key word, supports typing or choices; disabled gracefully with a helpful message for tracks without lyrics.
4. **Companion Beat Catcher:** move the companion to catch notes, discs, and stars spawned on the beat while dodging glitch blocks; lives, power-ups.
5. **Album Cover Memory Match:** card flip using real covers (falls back to generative covers), timed and chill modes, grid sizes 3×4 to 5×6.

- All scores, unlocks, and coins persist locally. Include a pause menu, restart, and reduced-motion variants in every game.

---

## 11. Library, Playlists, Metadata & Micro-Tools

- **Import:** drag-and-drop files or folders anywhere, file picker, folder picker (File System Access API where supported, `webkitdirectory` fallback), import progress with cancel, duplicate detection.
- **Browse:** Shelves, Songs, Albums, Artists, Genres, Years, Folders, Favorites, Recently Added, Recently Played.
- **Playlists:** drag-to-reorder, custom pastel cover designer, Smart Playlists (Most Played, Recently Played, Never Played, Hi-Res Lossless Only, Has Synced Lyrics, Late Night Chill, plus a rule builder), `.m3u`/`.m3u8`/JSON import and export.
- **Tag editor and booklet:** Title, Artist, Album, Track No., Year, Genre, BPM, 1 to 5 star rating, mood tags, cover art, liner notes, photo gallery. Batch edit. Edits stored in the library (non-destructive to the original files).
- **Queue:** Up Next with drag-reorder, Play Next, Add to Queue, history, save queue as playlist.
- **Search:** instant fuzzy search across titles, artists, albums, tags, and lyric text, with highlighted matches.
- **Tools:** Sleep Timer with gentle fade-out; Ambient Sound Mixer (Soft Rain, Coffee Shop, Vinyl Crackle, Ocean Waves, Fireplace, White/Pink/Brown noise, all synthesized or bundled offline) with per-layer volume; Pomodoro/Study mode in the header; **ORNG Wrapped** with calendar heatmap, format breakdown, top tracks, and streaks; optional tactile UI sounds; Picture-in-Picture mini-player; `Cmd/Ctrl + K` command palette; full keyboard shortcut map with a cheat-sheet overlay.
- **Resilience:** generative pastel covers for missing art, undo toasts for destructive actions, graceful handling of corrupt or unsupported files.

---

## 12. Widgets (honest, real implementation)

True OS homescreen widgets are not possible from a plain web page, so build the real, achievable stack and say so in Settings under **Platform Notes**:

- **Widget Studio (in-app):** live previewer and customizer for `2×2`, `4×1`, `4×2`, `4×4`, Lockscreen, and Menu Bar/Taskbar styles. Customize transparency, theme tint, corner radius, font size, and technical badge visibility. Save unlimited layouts.
- **Widget types:** Now Playing Glass; Live Synced Lyrics; Spinning Vinyl / CD / Cassette / iPod Mini; Mini Bookshelf (top 3 to 5 albums, one tap to play); Companion Status; Listening Stats and Streak.
- **Real outside-the-app delivery:** (a) **Document Picture-in-Picture** always-on-top floating widget on supporting desktop browsers, (b) PiP video-canvas fallback elsewhere, (c) **Media Session API** metadata, artwork, and controls for lockscreen and notification shade, (d) PWA **Widgets** manifest entries with adaptive-card templates for Windows where supported, (e) a one-click **export widget as image/HTML snippet** for use in external widget apps.

---

## 13. Technical Requirements

- **Stack:** TypeScript, a lightweight component framework (or well-structured vanilla modules), Web Audio API, Canvas/WebGL, IndexedDB via a small wrapper, Vite build. No runtime network dependencies. Clear folder structure: `audio/`, `dsp/`, `lyrics/`, `library/`, `ui/`, `themes/`, `visualizer/`, `companion/`, `arcade/`, `widgets/`, `storage/`.
- Single source of truth state store with persisted slices; every setting survives reload.
- 60fps animations using transforms and opacity; audio on a dedicated graph with no UI-thread stalls (Workers/AudioWorklet for analysis and decoding).
- Accessibility: semantic HTML, ARIA for sliders and the click wheel, keyboard operability everywhere, screen-reader labels, visible focus, color contrast AA.
- Error handling: no uncaught exceptions; every failure shows a gentle toast with an action (Retry, Undo, Learn why).
- Browser targets: current Chrome, Edge, Safari, Firefox, with feature detection and documented fallbacks.

---

## 14. Quality Bar: Acceptance Checklist

The build is not done until all are true:

- [ ] Launches in Lavender Milk, never orange; orange themes are selectable and look polished.
- [ ] Works fully in Airplane Mode after first load; reload preserves everything.
- [ ] FLAC, WAV, MP3 (and the other listed formats) import and play; badges are accurate.
- [ ] Synced, enhanced, and unsynced lyrics all render; click-to-seek and offset work; LRC Studio exports valid `.lrc`.
- [ ] Every theme and skin is switchable live with no layout breakage on desktop and mobile.
- [ ] No overlapping, clipped, or misaligned elements at 360px, 768px, 1280px, and 1920px widths.
- [ ] All 5 games are playable and award coins; coins unlock real items.
- [ ] Every visualizer geometry, motion, palette, and reactivity mode renders and is reactive.
- [ ] Backup export, then wipe, then import restores the entire profile.
- [ ] Zero console errors during a full manual walkthrough of every screen.

---

## 15. Out of Scope (do not add)

No accounts, no servers, no streaming-service integrations, no ads, no tracking, and no copyrighted music or artwork in the bundle.

---

## 16. Fonts Allowed (reminder)

TT Bluescreens, Inter, Helvetica / Helvetica Neue only, plus system sans fallbacks. Nothing else.

---

## 17. Build Phases (follow in order)

1. **Foundation:** tokens, layout grid, PWA shell, storage layer, state store, demo tracks.
2. **Core player:** import, formats, playback controls, waveform, queue, library views.
3. **Lyrics:** LRC parsing, sync UI, LRC Studio.
4. **DSP:** EQ, effects, speed/pitch, karaoke, crossfade, A-B loop.
5. **Themes and skins:** color themes, theme builder, then each hardware skin one by one.
6. **Shelves and collection:** shelf styles, inspection modal, decor.
7. **Visualizer Studio.**
8. **Companion and Arcade** (with the coin economy).
9. **Widgets and system integration.**
10. **Polish pass:** accessibility, performance, error states, acceptance checklist, final walkthrough.

At the end of each phase, output a short “Phase complete” report listing what works and any Platform Notes, then continue.

---

*End of prompt.*
