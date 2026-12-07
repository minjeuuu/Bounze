<div align="center">

<img src="docs/assets/bounze-icon.svg" alt="BOUNZE! App Icon" width="132" height="132" />

# BOUNZE!

**A Neo-Brutalist Android music, video, karaoke, live radio, and live TV player built around tactile physical design, studio mastering DSP, vocal-locked lyrics, cross-network listening rooms, 76 reactive Bounzy animations, 36 live home widgets, and 16 custom launcher icons.**

Designed and created by **Matthew Corpuz**

[![Latest Release](https://img.shields.io/github/v/release/minjeuuu/Bounze?style=for-the-badge&color=CCFF00&labelColor=0B0B0F&logo=android&logoColor=CCFF00)](https://github.com/minjeuuu/Bounze/releases/latest)
[![APK Status](https://img.shields.io/github/actions/workflow/status/minjeuuu/Bounze/android.yml?style=for-the-badge&label=RELEASE%20BUILD&color=7CD4FF&labelColor=0B0B0F&logo=githubactions&logoColor=7CD4FF)](https://github.com/minjeuuu/Bounze/actions/workflows/android.yml)
[![Android](https://img.shields.io/badge/ANDROID-8.0%2B%20PHONES%20%26%20TABLETS-FF5C93?style=for-the-badge&labelColor=0B0B0F&logo=android&logoColor=FF5C93)](https://github.com/minjeuuu/Bounze/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/minjeuuu/Bounze/total?style=for-the-badge&color=FFD447&labelColor=0B0B0F)](https://github.com/minjeuuu/Bounze/releases)

[Live Showcase](https://minjeuuu.github.io/Bounze/) · [Download Latest APK](https://github.com/minjeuuu/Bounze/releases/latest) · [All Releases](https://github.com/minjeuuu/Bounze/releases) · [Report an Issue](https://github.com/minjeuuu/Bounze/issues)

</div>

---

## Overview

**BOUNZE!** brings local lossless audio, verified official streaming, studio karaoke vocal removal, live broadcast radio and TV, synced lyrics, social listening parties, creative poster exports, and customizable home-screen decks into a single Neo-Brutalist Android app built for phones, foldables, and tablets.

Every surface uses bold ink outlines, hard offset shadows, responsive spring physics, and high-contrast color palettes paired with a live audio-reactive companion mascot named **Bounzy**.

---

## Core Capabilities

### 1. Local Lossless Player & Physical 3D Library

- **High-Resolution Format Support:** Plays FLAC, WAV, ALAC, MP3, AAC, M4A, OGG, and OPUS with native embedded cover art extraction, clean tag reading, and gapless transitions.
- **3D Physical Book Shelves:** Displays albums and tracks as standing hardcover spines with textured page edges, cloth labels, silk bookmarks, and pull-out spring motion alongside classic grid and list views.
- **Tactile Library Controls:** Neo-Brutalist **Spine View** and **Auto Sort** switches across shelves, clickable `#` album track headers for Track #, A-Z, Duration, Most Played, Date Added, and Reverse sorting, plus global top toast notifications whenever tracks are liked or unliked from any tab or album screen.
- **Clean Native Android Media Notifications:** Full album artwork, scrubbable timeline, play/pause, skip, karaoke toggle, and speed controls using native `MediaStyle` notifications.

---

### 2. Studio Karaoke & 32-Bit Audio DSP

**BOUNZE!** includes a real-time stereo DSP pipeline tuned to keep backing tracks loud, wide, and punchy while removing center-panned lead vocals cleanly:

| Module | Specification |
| :--- | :--- |
| **STFT Spectral Wiener Core** | 2048-point FFT with 75% overlap-add synthesis and temporal mask smoothing to eliminate metallic warble, static crackle, and gating artifacts. |
| **3-Band Frequency Architecture** | Preserves mono kick and sub-bass below `190 Hz`, attenuates center-panned vocal formants across `190 Hz - 6.1 kHz`, lifts stereo side instrumentation, and retains crisp high-frequency air above `7.6 kHz`. |
| **Loudness Matching & Limiter** | Automatic RMS gain compensation keeps instrumental playback at full volume, backed by a soft-knee true-peak limiter. |
| **4 Vocal Modes** | Instant switching between **Full Instrumental**, **Guide Vocal**, **Duet**, and **Acapella**. |
| **14 Genre Karaoke Presets** | Wrapped Neo-Brutalist preset grid with zero horizontal scrolling: Studio Pop, Ballad, Rock & Metal, Acoustic, K-Pop, Hip-Hop, EDM, Jazz, Lo-Fi, Choir, Live Concert, Podcast, Retro Vinyl, and Custom. |
| **Pitch, Speed & 10-Band EQ** | Real-time `+/-12` semitone transpose, speed presets, 10-band parametric equalizer with saveable custom profiles, bass boost, virtualizer, 8 reverb rooms, and stereo echo. |

---

### 3. Vocal-Locked Lyrics, Translation & Story Cards

- **Word-Intact Syllable Highlighting:** Words stay completely intact while the active syllable bolds and highlights smoothly in sync with the singer, without breaking words apart mid-word.
- **Japanese Kanji Guard:** Automatically identifies Japanese songs from Kana, metadata, and Shinjitai markers so Kanji-only lines in J-Pop, J-Rock, and Anime songs stay locked to Japanese readings and translations instead of being read as Chinese Hanzi.
- **Music Video & Live Broadcast Alignment:** Compensates for cinematic music video intros, spoken dialogue scenes, and extended outros using SponsorBlock off-topic boundaries and vocal-band energy detection, alongside live ICY stream sync for broadcast radio.
- **Local `.lrc` Offset Correction:** Automatic vocal-envelope scanning aligns mistimed local `.lrc` files, paired with fine manual `+/-100ms` and `+/-500ms` controls.
- **3-Line Display & 800+ Languages:** Displays original script, pronunciation / romanization (including Baybayin, Romaji, Pinyin, and Revised Romanization), and natural translation side by side.
- **Instagram Story Lyric Cards:** Pick favorite lines from any track and export crisp `1080x1920` Neo-Brutalist lyric posters straight to Instagram Stories or the Android share sheet.

---

### 4. Artist Catalog, Official Studio Audio & In-App YouTube Music Sync

- **Verified Studio Audio Lock:** Tapping a track inside an album resolves official studio art tracks (`- Topic`) rather than music video audio or fan uploads, while preserving the exact single, EP, or album title and artwork you chose.
- **Official Album Video Suite:** Surfaces verified **Official Music Videos**, fallback **Official Performance Videos**, and **Official Visualizers** per track while filtering out reactions, interviews, lyric reuploads, and non-music clips.
- **Editorial Artist & Album Views:** Full-bleed Neo-Brutalist artist profiles with deduplicated hero imagery, clean artist headers, discography filtering, and a persistent floating **Now Playing** bar so you can jump straight into the player without backing out.
- **Uninterrupted Video & PiP Continuity:** Entering Picture-in-Picture, collapsing the theater, rotating the screen, or navigating across tabs preserves the exact playback timestamp via `VideoContinuityRegistry` so videos continue smoothly instead of restarting from `00:00`.
- **Direct In-App YouTube Music Sign-In:** Link your YouTube Music library directly inside an embedded in-app sign-in window with wrapped Neo-Brutalist hub controls.
- **Multi-Source Credits & Offline Downloader:** Pulls verified Producer, Composer, Lyricist, Arranger, Engineer, Label, Release Date, Key, BPM, and ISRC data, and saves offline tracks with embedded artwork and synced lyrics.

---

### 5. Global Live Radio & Free Live TV Studio

- **100% Live Radio Directories:** Pulls streams directly from live Radio-Browser mirrors (`fi1`, `nl1`, `fr1`, `at1`, `de2`, `us1`, and global clusters), SomaFM, Nightride FM, and Icecast directories with continuous pagination.
- **Multi-Provider Free Live TV:** Aggregates open global FAST, public broadcast, music TV, news, sports, movies, and regional channels across IPTV-Org, Free-TV, Pluto, Plex, Samsung TV Plus, Stirr, DistroTV, and country mirrors with unrestricted playback.
- **On-Air Song Recognition:** Detects songs playing on live Radio or TV streams and opens live synced lyrics on the spot.

---

### 6. Cross-Network BOUNZE! Party & BOUNZE! It

- **BOUNZE! Party (Same Wi-Fi or Any Network):** Start a synchronized listening session with a clean 6-character Room Code and shareable `https://bounze.app/party/XXXXXX` link. Friends can join from nearby Wi-Fi or remotely over 4G, 5G, or another Wi-Fi network without exposing local IP addresses. Includes shared queue control, synchronized playback state, live lyrics, and animated mascot reactions.
- **BOUNZE! It (Local & Internet File Transfer):** Send complete local audio files bundled with metadata tags, cover art, and `.lrc` lyrics either over local Wi-Fi or across any internet connection using a 6-character transfer code.

---

### 7. Bounzy Companion (76 Reactive Moods & Choreography Routines)

**Bounzy** reads live bass energy, beat pulses, vocal loudness, BPM, and lyric sentiment to switch choreography and stage props automatically across **76 animated moods** and **10 stage dance routines**:

- **Stage & Performance:** `EUROVISION_STAGE_DIVA`, `KPOP_LIGHTSTICK_WAVE`, `KARAOKE_MIC_DROP`, `FESTIVAL_CONFETTI_CANNON`, `FIREWORKS_FINALE`, `SINGING_KARAOKE`, `KARAOKE_STAR`, `CONDUCTOR_MAESTRO`, `ORCHESTRA_GRAND_FINALE`, `UPBEAT_PARTY_JUMP`, `DISCO_FEVER`, `CHAMPION_TROPHY_HOIST`.
- **Instruments & DJ:** `DJ_SCRATCH`, `VINYL_SCRATCH_DUEL`, `BEATBOX_BOOMBOX`, `GUITAR_SHRED`, `AIR_GUITAR_SOLO`, `DRUMMER_BEAT`, `SYNTH_KEYTAR`, `PIANO_VIRTUOSO`, `SAX_JAZZ_GROOVE`, `VIOLIN_EMOTE`, `ACOUSTIC_CAMPFIRE_STRUM`, `VINYL_RECORD_COLLECTOR`.
- **Aesthetic & Chill:** `MIDNIGHT_CITY_POP`, `SYNTHWAVE_CRUISE`, `CHERRY_BLOSSOM_SWAY`, `LOFI_CAT_NAP`, `RAINY_LOFI`, `CHILL_LOFI_SIP`, `COFFEE_MORNING_VIBE`, `SUNSET_BEACH_SWAY`, `SLEEPY_CLOUD_DRIFT`, `STAR_GAZER`, `FLOATING_ZEN`, `ASTRONAUT_ZERO_G`.
- **High Energy & Emotions:** `RAVE_BASS_DROP`, `HEADBANG_METAL`, `BREAKDANCE_SPIN`, `NEON_SKATER_FLIP`, `CYBER_HOLOGRAM_DANCE`, `CYBER_GLITCH_PULSE`, `SPEED_DEMON_HYPER`, `MOONWALK_SLIDE`, `HEART_EYES_LOVE`, `ROMANTIC_SWAY`, `HEARTBROKEN_RAIN`, `EMOTIONAL_TEARS`, `SAD_CRYING`, `ANGRY_STOMP`.

---

### 8. Dynamic Wrapped / Replay Studio & Auto-Playlists

- **Scheduled Launch Popups:** Automatically presents themed **Monthly Recap**, **Spring Mixtape**, **Mid-Year Rewind**, **Autumn Tape**, and **Year in Review** editions during milestone calendar windows.
- **Full-Bleed Interactive Story Deck:** Features distinct color themes, Neo-Brutalist marquee banners, adaptive listener archetype titles, background preview audio, and animated mascot commentary tailored to real listening stats.
- **Automatic Savable Playlists:** Turns listening records into permanent playlists (`Top 25`, `After Hours`, and `On Repeat`) with one tap.
- **High-Resolution Exports:** Saves crisp static PNG summary posters and smooth `1080x1920` 30fps MP4 story reels directly to the gallery.

---

### 9. Creative Export Lab, Visualizers, Zen Desk & Stage Cast

- **Creative Export Lab:** Generates printable Neo-Brutalist receipts, vinyl sleeve posters, cassette J-cards, magazine covers, and gallery prints from any Artist, Album, Track, or full library selection.
- **Beat-Reactive Visualizers & Stage Skins:** Pairs Neo-Brutalist geometric art overlays (halftone dots, starburst badges, lightning bolts, corner crop marks) with Liquid Glass, Retro 3D, Vinyl, Cassette, CD Jewel, iPod, VU Meter, and Poster Now Playing stages plus smooth marquee scrolling for long track titles.
- **Zen Focus Desk:** Drift-free Pomodoro focus timer (`5m`, `15m`, `25m`, `50m`, `90m`) paired with procedural ambient soundscapes (rain, cafe, brown noise, ocean, fireplace, wind).
- **TV Cast Stage Mode:** Projects active Now Playing skins, live spectrum bars, high-resolution artwork, and synced lyrics to external displays.
- **Phone & Tablet Landscape Layouts:** Full-width Library, Explore, and DSP panes on tablets with a compact left dock rail, full-screen landscape Settings and Modals, and contextual guide arrows across primary and utility screens.

---

### 10. 36 Live Home Screen Widgets

All 36 Glance home-screen widgets sync live artwork, track titles, lyrics, and playback controls in real time and can be customized inside **Widget Studio**:

| Deck Family | Included Widgets |
| :--- | :--- |
| **Vinyl & Hardware** | Vinyl Record, Compact Vinyl, Turntable Studio Deck Pro, Dual DJ Deck, Cassette Tape, Reel-to-Reel, Walkman, CD Jewel Case, MiniDisc Deck, Boombox 80s, MPC Drum Pad, Retro FM Radio, VU Console |
| **Handheld & Retro OS** | iPod Classic, iPod Medium, Handheld DMG, CRT Monitor, Y2K Window, Neon Jukebox, Tech Telemetry |
| **Editorial & Print** | Swiss Poster, Bauhaus Grid, Riso Print, Polaroid Card, Holographic Photocard, Candy Bento, Bookshelf, 3D CoverFlow, Frosted Pill, Now Playing |
| **Lyrics, Mascot & Focus** | Live Lyrics, Lyric Poster, Karaoke Stage, Spectrum Bars, Bounzy Mascot Deck, Companion Focus Timer |

---

### 11. 16 Built-In App Icons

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

| Icon | Style | Icon | Style |
| :--- | :--- | :--- | :--- |
| **Acid Wink** | Headphone winking Bounzy mascot | **Vinyl** | LP record grooves & tonearm |
| **Pink Pop** | Heart-eyes pop star & stage mic | **Cyber** | Glitch visor & circuit grid |
| **Cyan Wave** | Live spectrum wave display | **Chrome** | Liquid chrome star orb |
| **Obsidian** | Dark neon-outline visor | **Cherry** | Twin musical-note cherries |
| **Poster Gold** | Crowned poster stamp | **Studio** | 3-channel tactile mixer console |
| **Matcha** | Zen leaf sprout & warm lo-fi cup | **Radio** | Pocket FM tuner & antenna |
| **Lavender** | Crescent moon & dream cloud | **Volt** | Acid lightning bolt |
| **Coral** | Retro stereo cassette deck | **Note** | Chunky double beamed note |

---

## Architecture Highlights

- **UI & Graphics:** Jetpack Compose, Material 3, custom Canvas renderers, Jetpack Glance widgets, and adaptive phone/tablet window layouts.
- **Audio & Video Engine:** AndroidX Media3 ExoPlayer, custom `BaseAudioProcessor` STFT karaoke and DSP pipeline, real-time PCM analysis bus, and `VideoContinuityRegistry` state persistence.
- **Local Storage:** Room SQLite database (`OrngDatabase`) for tracks, albums, playlists, 3D shelf placements, custom EQ curves, and listening history.
- **Networking & Lyrics:** OkHttp + coroutines with multi-mirror Radio-Browser/IPTV aggregation, in-app OAuth cookie capture, multi-provider synced lyrics, `JapaneseKanjiGuard`, and `BounzeCloudRelayBridge`.

---

## Download

Get the latest signed Android APK (`Android 8.0+` phones, foldables, and tablets) from the [**Latest Release**](https://github.com/minjeuuu/Bounze/releases/latest) page.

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

## Copyright & All Rights Reserved

© 2026 **Matthew Corpuz**. All Rights Reserved.

**BOUNZE!**, the **Bounzy** mascot, custom launcher icons, widget designs, artwork, branding, source code, and release builds are the exclusive intellectual property of **Matthew Corpuz**. Unauthorized copying, cloning, redistribution, rebranding, or commercial use is strictly prohibited without prior written permission.
