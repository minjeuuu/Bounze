<div align="center">

<img src="docs/assets/bounze-icon.svg" alt="BOUNZE! App Icon" width="136" height="136" />

# BOUNZE!

**A Neo-Brutalist Android music, video, karaoke, live radio, and live TV player featuring studio mastering DSP, word-intact vocal-locked lyrics, Japanese Kanji protection, uninterrupted video and PiP continuity, cross-network listening rooms, 76 reactive Bounzy animations, dynamic audio-backed Replay stories, 36 instant-sync home widgets, and 16 custom launcher icons.**

Designed, engineered, and maintained by **Matthew Corpuz**

[![Latest Release](https://img.shields.io/github/v/release/minjeuuu/Bounze?style=for-the-badge&color=CCFF00&labelColor=0B0B0F&logo=android&logoColor=CCFF00)](https://github.com/minjeuuu/Bounze/releases/latest)
[![APK Build](https://img.shields.io/github/actions/workflow/status/minjeuuu/Bounze/android.yml?style=for-the-badge&label=RELEASE%20BUILD&color=7CD4FF&labelColor=0B0B0F&logo=githubactions&logoColor=7CD4FF)](https://github.com/minjeuuu/Bounze/actions/workflows/android.yml)
[![Android](https://img.shields.io/badge/ANDROID-8.0%2B%20PHONES%20%26%20TABLETS-FF5C93?style=for-the-badge&labelColor=0B0B0F&logo=android&logoColor=FF5C93)](https://github.com/minjeuuu/Bounze/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/minjeuuu/Bounze/total?style=for-the-badge&color=FFD447&labelColor=0B0B0F)](https://github.com/minjeuuu/Bounze/releases)

[Live Interactive Website](https://minjeuuu.github.io/Bounze/) · [Download Latest APK](https://github.com/minjeuuu/Bounze/releases/latest) · [Release History](https://github.com/minjeuuu/Bounze/releases) · [Issue Tracker](https://github.com/minjeuuu/Bounze/issues)

</div>

---

## Overview

**BOUNZE!** unifies lossless local library management, official studio audio and video streaming, real-time spectral karaoke vocal removal, live broadcast radio and TV directories, multi-language synced lyrics, synchronized social listening sessions, creative poster exports, and customizable Android home-screen widgets inside a cohesive Neo-Brutalist workspace for phones, foldables, and tablets.

Every view pairs thick ink outlines, hard offset shadows, spring-driven interactions, and customizable typography with **Bounzy**, an audio-reactive mascot that responds live to bass drops, vocal delivery, BPM, and track mood.

---

## Feature Breakdown

### 1. Local Lossless Player & 3D Physical Library

- **Full Audio Codec Coverage:** Native playback for FLAC, WAV, ALAC, MP3, AAC, M4A, OGG, and OPUS with high-resolution embedded cover extraction, accurate metadata tagging, and clean gapless transitions.
- **3D Physical Book Shelves:** Renders albums and tracks as standing hardcover spines with textured page edges, cloth labels, silk bookmarks, and pull-out spring motion alongside grid and list layouts.
- **Neo-Brutalist Library Controls:** Tactile **Spine View** and **Auto Sort** buttons across shelves, clickable `#` album track headers supporting Track #, Title A-Z, Duration, Most Played, Date Added, and Reverse ordering, plus global top toast feedback whenever a track is liked or unliked from any screen.
- **Native Android `MediaStyle` Notifications:** Clean lock-screen and shade transport notifications displaying square album artwork, seek progress, play/pause, previous/next, karaoke toggle, and speed controls.

---

### 2. Studio Karaoke & 32-Bit Mastering DSP

Real-time stereo audio processing tuned to strip center-panned lead vocals while maintaining full instrumental punch, clarity, and volume:

| DSP Stage | Implementation Details |
| :--- | :--- |
| **STFT Spectral Core** | 2048-point FFT with 75% overlap-add synthesis (`512`-sample hop) and 7-bin spectral smoothing to eliminate metallic warble, static artifacts, and pumping. |
| **3-Band Frequency Architecture** | Preserves mono kick and sub-bass below `165 Hz`, deeply suppresses center-panned vocal formants across `165 Hz - 6.8 kHz`, lifts stereo instrumental side channels, and retains open high-frequency air above `7.5 kHz`. |
| **Headroom & Loudness Control** | Automatic RMS gain compensation matched with controlled side headroom (`1.26x` max) and a soft-knee true-peak limiter so instrumentals stay loud and distortion-free. |
| **4 Vocal Modes** | Instant switching between **Full Instrumental**, **Guide Vocal**, **Duet**, and **Acapella**. |
| **14 Genre Karaoke Presets** | Wrapped Neo-Brutalist grid with zero horizontal scrolling: Studio Pop, Ballad, Rock & Metal, Acoustic, K-Pop, Hip-Hop, EDM, Jazz, Lo-Fi, Choir, Live Concert, Podcast, Retro Vinyl, and Custom. |
| **Pitch, Tempo & 10-Band EQ** | Real-time `+/-12` semitone transpose, speed control, 10-band parametric equalizer with saveable custom profiles, bass boost, stereo virtualizer, 8 reverb rooms, and stereo echo. |

---

### 3. Vocal-Locked Lyrics, Kanji Guard & Instagram Story Cards

- **Word-Intact Syllable Sync:** Keeps every word whole on screen while bolding and highlighting the currently sung syllable progressively in sync with vocals, preventing mid-word cuts or backward jumps.
- **Japanese Kanji Protection:** Song-level Kana detection, metadata awareness, and Shinjitai Kanji checks keep Kanji-only lines in Japanese songs locked to Japanese readings and translations instead of misclassifying them as Chinese Hanzi.
- **Music Video & Live Broadcast Alignment:** Accounts for cinematic music video intros, spoken scenes, and extended outros using SponsorBlock off-topic boundaries and vocal-band energy alignment, alongside live ICY stream sync for broadcast radio.
- **Local `.lrc` Offset Correction:** Automatic vocal-envelope scanning realigns mistimed local `.lrc` files, complemented by manual `+/-100ms` and `+/-500ms` offset buttons.
- **Tri-Line Translation & Pronunciation:** Displays original script, pronunciation guide (Romaji, Revised Romanization, Pinyin, Baybayin, IPA-friendly transliteration), and translation across 800+ languages.
- **Instagram Story Lyric Cards:** Select lines from any song and export `1080x1920` Neo-Brutalist lyric posters directly to Instagram Stories or the Android share sheet.

---

### 4. Artist Catalog, Official Studio Audio, Streams & In-App YouTube Music Sync

- **Verified Official Studio Audio:** Selecting any track inside an album routes to official studio audio (`- Topic` / Art Track) instead of music video audio or fan reuploads while preserving the exact single, EP, or album title and artwork selected.
- **Official Album Video Suite:** Collects verified **Official Music Videos**, fallback **Official Performance Videos**, and **Official Visualizers** per track while filtering out reactions, interviews, vlogs, and unofficial fan uploads.
- **Editorial Artist & Album Views:** Full-bleed artist banners without duplicate circular portraits, clean artist headers, discography sorting, and a persistent floating **Now Playing** bar accessible directly from Artist and Album pages.
- **Uninterrupted Video, PiP & Stream Resilience:** Fast-start Media3 load controls (`600ms` initial playback threshold), live-window recovery, adaptive retry backoff, and `VideoContinuityRegistry` position persistence ensure entering Picture-in-Picture, collapsing video, rotating the screen, or switching tabs continues seamlessly without restarting from `00:00`.
- **Direct In-App YouTube Music Sign-In:** Sign in and sync personal YouTube Music playlists and liked tracks inside an embedded in-app window without external browser redirects, paired with wrapped hub buttons.
- **Multi-Source Credits & Offline Downloader:** Resolves Producer, Composer, Lyricist, Arranger, Mix/Master Engineer, Record Label, Release Date, Musical Key, BPM, Genre, and ISRC metadata, and downloads offline tracks with embedded cover art and synced lyrics.

---

### 5. Global Live Radio & Free Live TV Studio

- **Live Provider-Driven Radio:** Streams exclusively from live radio directories including global Radio-Browser mirrors (`fi1`, `nl1`, `fr1`, `at1`, `de2`, `us1`, and more), SomaFM, Nightride FM, and Icecast directories with continuous pagination.
- **Expanded Free Live TV Directories:** Aggregates public broadcast, news, music TV, movies, anime, sports, documentary, and regional streams from IPTV-Org, Free-TV, Pluto, Plex, Samsung TV Plus, Stirr, DistroTV, and country/category CDN mirrors with unrestricted playback.
- **Live Broadcast Song Detection:** Recognizes tracks playing over live Radio or TV streams and opens synced lyrics immediately.

---

### 6. Cross-Network BOUNZE! Party & BOUNZE! It

- **BOUNZE! Party (Local Wi-Fi & Global Internet):** Host synchronized rooms using a 6-character Room Code and clean `https://bounze.app/party/XXXXXX` invite links that work cleanly on Facebook, Messenger, X, and SMS without ever sharing raw local IP addresses. Friends join over local Wi-Fi or across separate Wi-Fi, 4G, and 5G networks with shared queue controls, synced lyrics, and mascot reactions.
- **BOUNZE! It (Local & Cross-Network File Transfer):** Beam complete local audio tracks bundled with full tags, cover art, and `.lrc` lyrics over local Wi-Fi or across any internet connection using a 6-character transfer code.

---

### 7. Bounzy Companion (76 Reactive Moods & 10 Choreography Routines)

**Bounzy** reads live bass energy, beat pulses, vocal loudness, BPM, and lyric sentiment to animate in real time across **76 moods** and **10 dance routines**:

- **Performance & Stage:** `EUROVISION_STAGE_DIVA`, `KPOP_LIGHTSTICK_WAVE`, `KARAOKE_MIC_DROP`, `FESTIVAL_CONFETTI_CANNON`, `FIREWORKS_FINALE`, `SINGING_KARAOKE`, `KARAOKE_STAR`, `CONDUCTOR_MAESTRO`, `ORCHESTRA_GRAND_FINALE`, `UPBEAT_PARTY_JUMP`, `DISCO_FEVER`, `CHAMPION_TROPHY_HOIST`.
- **Instruments & DJ:** `DJ_SCRATCH`, `VINYL_SCRATCH_DUEL`, `BEATBOX_BOOMBOX`, `GUITAR_SHRED`, `AIR_GUITAR_SOLO`, `DRUMMER_BEAT`, `SYNTH_KEYTAR`, `PIANO_VIRTUOSO`, `SAX_JAZZ_GROOVE`, `VIOLIN_EMOTE`, `ACOUSTIC_CAMPFIRE_STRUM`, `VINYL_RECORD_COLLECTOR`.
- **Atmosphere & Chill:** `MIDNIGHT_CITY_POP`, `SYNTHWAVE_CRUISE`, `CHERRY_BLOSSOM_SWAY`, `LOFI_CAT_NAP`, `RAINY_LOFI`, `CHILL_LOFI_SIP`, `COFFEE_MORNING_VIBE`, `SUNSET_BEACH_SWAY`, `SLEEPY_CLOUD_DRIFT`, `STAR_GAZER`, `FLOATING_ZEN`, `ASTRONAUT_ZERO_G`.
- **High Energy & Emotions:** `RAVE_BASS_DROP`, `HEADBANG_METAL`, `BREAKDANCE_SPIN`, `NEON_SKATER_FLIP`, `CYBER_HOLOGRAM_DANCE`, `CYBER_GLITCH_PULSE`, `SPEED_DEMON_HYPER`, `MOONWALK_SLIDE`, `HEART_EYES_LOVE`, `ROMANTIC_SWAY`, `HEARTBROKEN_RAIN`, `EMOTIONAL_TEARS`, `SAD_CRYING`, `ANGRY_STOMP`.

---

### 8. Dynamic Audio-Backed Replay / Wrapped Studio & Auto-Playlists

- **Scheduled Organic Launch Popups:** Automatically unveils themed **Monthly Recap**, **Spring Mixtape**, **Mid-Year Rewind**, **Autumn Tape**, and **Year in Review** editions on milestone calendar windows.
- **Built-In Soundtrack & Tactile Sound Effects:** Automatically cues and crossfades your real top tracks from the hook/chorus as slides advance, layered with synthesized foil-rip, slide-pop, shutter-save, and finale chimes.
- **Full-Bleed Collector Story Deck:** Clean story playback with adaptive palettes, Neo-Brutalist marquee ribbons, dynamic listener archetypes, mascot commentary, and 6 switchable collector poster layouts.
- **1-Tap Auto-Playlists & Gallery Exports:** Automatically generates savable playlists (`Top 25`, `After Hours`, and `On Repeat`) and exports sharp `1080x1920` static PNG posters and `1080x1920` 30fps MP4 reels ready for Instagram Stories, TikTok, and gallery archiving.

---

### 9. Creative Export Lab, Visualizers, Zen Desk & Adaptive Tablet UI

- **Creative Export Lab:** Builds high-resolution receipts, vinyl sleeve posters, cassette J-cards, magazine covers, and gallery prints from any Artist, Album, Track, or library view.
- **Neo-Brutalist Visualizers & Stage Skins:** Combines halftone textures, rotating starburst badges, lightning bolts, and crop marks with Liquid Glass, Retro 3D, Vinyl, Cassette, CD Jewel, iPod, VU Meter, and Poster Now Playing stages plus marquee scrolling for long track titles.
- **Zen Focus Desk:** Drift-free Pomodoro focus timer (`5m`, `15m`, `25m`, `50m`, `90m`) with continuous procedural ambient soundscapes (rain, cafe, brown noise, ocean, fireplace, wind).
- **TV Cast Stage Projection:** Casts active Now Playing stage skins, live spectrum bars, artwork, and synced lyrics to external displays.
- **Phone & Tablet Landscape Workspaces:** Full-width Library, Explore, and DSP studio panes on tablets, full-screen landscape Settings and Modals, and contextual guide arrows across screens.

---

### 10. 36 Instant-Sync Live Home Widgets

All 36 Jetpack Glance home-screen widgets synchronize playback state, cover artwork, live lyrics, and theme styling immediately from both playback events and **Theme & Widget Studio**:

| Family | Widgets |
| :--- | :--- |
| **Turntables & Audio Hardware** | Vinyl Record, Compact Vinyl, Studio Deck Pro, Dual DJ Deck, Cassette Tape, Reel-to-Reel, Walkman Deck, CD Jewel Case, MiniDisc Deck, Boombox 80s, MPC Drum Pad, Retro FM Radio, VU Console |
| **Retro Tech & Handhelds** | iPod Classic, iPod Medium, Handheld DMG, CRT Monitor, Y2K Window, Neon Jukebox, Tech Telemetry |
| **Print & Editorial Cards** | Swiss Poster, Bauhaus Grid, Riso Print, Polaroid Card, Holographic Photocard, Candy Bento, Mini Bookshelf, 3D CoverFlow, Frosted Pill, Now Playing |
| **Lyrics, Mascot & Focus** | Live Lyrics, Lyric Poster, Karaoke Stage, Spectrum Bars, Bounzy Mascot Deck, Companion Focus Timer |

---

### 11. 16 Unified Built-In App Icons

Switchable anytime inside **Settings -> App Icon**:

<p align="center">
  <img src="docs/assets/icons/acid_wink.svg" width="52" alt="Acid Wink" title="Acid Wink" />
  <img src="docs/assets/icons/pink_pop.svg" width="52" alt="Pink Pop" title="Pink Pop" />
  <img src="docs/assets/icons/cyan_wave.svg" width="52" alt="Cyan Wave" title="Cyan Wave" />
  <img src="docs/assets/icons/obsidian.svg" width="52" alt="Obsidian" title="Obsidian" />
  <img src="docs/assets/icons/poster_gold.svg" width="52" alt="Poster Gold" title="Poster Gold" />
  <img src="docs/assets/icons/matcha.svg" width="52" alt="Matcha" title="Matcha" />
  <img src="docs/assets/icons/lavender.svg" width="52" alt="Lavender" title="Lavender" />
  <img src="docs/assets/icons/coral.svg" width="52" alt="Coral" title="Coral" />
</p>
<p align="center">
  <img src="docs/assets/icons/vinyl.svg" width="52" alt="Vinyl" title="Vinyl" />
  <img src="docs/assets/icons/cyber.svg" width="52" alt="Cyber" title="Cyber" />
  <img src="docs/assets/icons/chrome.svg" width="52" alt="Chrome" title="Chrome" />
  <img src="docs/assets/icons/cherry.svg" width="52" alt="Cherry" title="Cherry" />
  <img src="docs/assets/icons/studio.svg" width="52" alt="Studio" title="Studio" />
  <img src="docs/assets/icons/radio.svg" width="52" alt="Radio" title="Radio" />
  <img src="docs/assets/icons/volt.svg" width="52" alt="Volt" title="Volt" />
  <img src="docs/assets/icons/note.svg" width="52" alt="Note" title="Note" />
</p>

| Icon | Design | Icon | Design |
| :--- | :--- | :--- | :--- |
| **Acid Wink** | Cream-face headphone winking Bounzy on acid lime | **Vinyl** | LP vinyl grooves & tonearm |
| **Pink Pop** | Heart-eyes pop star & stage microphone | **Cyber** | Glitch visor & circuit nodes |
| **Cyan Wave** | Live spectrum wave display | **Chrome** | Liquid chrome star orb |
| **Obsidian** | Stealth neon-outline visor | **Cherry** | Twin musical-note cherries |
| **Poster Gold** | Crowned editorial poster stamp | **Studio** | 3-channel tactile mixer console |
| **Matcha** | Zen leaf sprout & warm lo-fi cup | **Radio** | Pocket FM tuner & antenna |
| **Lavender** | Crescent moon & dream cloud | **Volt** | High-voltage acid lightning bolt |
| **Coral** | Retro stereo cassette deck | **Note** | Chunky double beamed note |

---

## Technical Stack

- **Interface & Widgets:** Jetpack Compose, Material 3, custom Canvas graphics, Jetpack Glance AppWidgets, adaptive WindowSizeClass phone/tablet layouts.
- **Audio & Video Pipeline:** AndroidX Media3 ExoPlayer, custom `BaseAudioProcessor` 2048-point STFT karaoke and mastering DSP, procedural PCM sound synthesis, `VideoContinuityRegistry`, and `StreamResilienceEngine`.
- **Persistence:** Room SQLite (`OrngDatabase`) for local tracks, playlists, 3D shelf placements, custom EQ presets, and listening analytics.
- **Networking & Lyrics:** OkHttp + Kotlin Coroutines, multi-mirror Radio-Browser and IPTV aggregation, embedded in-app OAuth cookie capture, multi-provider synced lyrics, `JapaneseKanjiGuard`, and `BounzeCloudRelayBridge`.

---

## Download

Get the latest signed Android APK (`Android 8.0+`, phones, foldables, and tablets) from the [**Latest Release**](https://github.com/minjeuuu/Bounze/releases/latest) page.

---

## Creator & Links

**BOUNZE!** is designed, engineered, and maintained by **Matthew Corpuz**.

- **Website:** https://minjeuuu.github.io/Bounze/
- **GitHub:** https://github.com/minjeuuu
- **Facebook:** https://www.facebook.com/anmnso
- **Instagram:** https://www.instagram.com/an_mnso
- **Releases:** https://github.com/minjeuuu/Bounze/releases
- **Issues:** https://github.com/minjeuuu/Bounze/issues

---

## Intellectual Property, Android Trademarks & Legal Notices

### 1. Exclusive Ownership & All Rights Reserved

© 2026 **Matthew Corpuz**. All Rights Reserved.

**BOUNZE!**, the **Bounzy** mascot character and animations, custom launcher icons, widget designs, UI themes, graphic assets, branding, original Kotlin source code, and compiled Android release APKs are the exclusive intellectual property of **Matthew Corpuz**. No license is granted to copy, clone, redistribute, repackage, rebrand, decompile, or commercially exploit this software or its visual assets without prior written permission from the copyright holder.

### 2. Android & Third-Party Trademarks

- **Android**, **Google**, **Google Play**, **YouTube**, and **YouTube Music** are registered trademarks of **Google LLC**.
- **Instagram** and **Facebook** are registered trademarks of **Meta Platforms, Inc.**
- **Spotify**, **Apple Music**, **iPod**, and **Walkman** are trademarks of their respective owners, referenced solely for descriptive comparison or aesthetic tribute.
- **BOUNZE!** is an independent Android application and is not affiliated with, sponsored by, or endorsed by Google LLC, Meta Platforms, Inc., or any broadcast network.

### 3. Open-Source Components & Broadcast Streams

- Open-source Android libraries used internally (including AndroidX Jetpack Compose, Media3, Glance, Room, OkHttp, and Coil) remain subject to their respective Apache 2.0 / MIT licenses.
- Live Radio and Live TV streams are aggregated dynamically from publicly available third-party broadcast directories; **BOUNZE!** does not host, store, or claim ownership over external broadcast streams or third-party music copyrights.
