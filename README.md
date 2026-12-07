<div align="center">

<img src="docs/assets/bounze-icon.svg" alt="BOUNZE! App Icon" width="124" height="124" />

# BOUNZE!

**A Neo-Brutalist Android music, video, karaoke, live radio & TV studio deck with 3-band mastering karaoke DSP, word-intact vocal-locked lyrics, Japanese Kanji protection, background video audio, cross-network BOUNZE! Party & BOUNZE! It rooms, 3D physical book shelves, dynamic Replay stories, 36 live home widgets, and 16 one-of-one launcher icons.**

Designed, engineered, and created by **Matthew Corpuz**

[![Latest Release](https://img.shields.io/github/v/release/minjeuuu/Bounze?style=for-the-badge&color=CCFF00&labelColor=0B0B0F&logo=android&logoColor=CCFF00)](https://github.com/minjeuuu/Bounze/releases/latest)
[![APK Status](https://img.shields.io/github/actions/workflow/status/minjeuuu/Bounze/android.yml?style=for-the-badge&label=RELEASE%20BUILD&color=7CD4FF&labelColor=0B0B0F&logo=githubactions&logoColor=7CD4FF)](https://github.com/minjeuuu/Bounze/actions/workflows/android.yml)
[![Android](https://img.shields.io/badge/ANDROID-8.0%2B%20PHONES%20%26%20TABLETS-FF5C93?style=for-the-badge&labelColor=0B0B0F&logo=android&logoColor=FF5C93)](https://github.com/minjeuuu/Bounze/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/minjeuuu/Bounze/total?style=for-the-badge&color=FFD447&labelColor=0B0B0F)](https://github.com/minjeuuu/Bounze/releases)

[Live Interactive Showcase](https://minjeuuu.github.io/Bounze/) · [Download Latest Signed APK](https://github.com/minjeuuu/Bounze/releases/latest) · [All Releases](https://github.com/minjeuuu/Bounze/releases) · [Report an Issue](https://github.com/minjeuuu/Bounze/issues)

</div>

---

## Why BOUNZE!

Most Android music players force you to trade personality for audio power, or trade local library ownership for modern streaming features. **BOUNZE!** brings everything into one hyper-tactile Neo-Brutalist studio deck built for phones, foldables, and tablets:

- **Zero-compromise local playback** for FLAC, WAV, ALAC, MP3, AAC, M4A, OGG, and OPUS with native full-resolution embedded album art, interactive `#` album track sorting, and global Liked/Unliked top feedback across every screen.
- **Verified Official Studio Audio & Exact-Match Streaming** so clicking any track inside an album plays pure official studio audio while preserving your exact chosen edition's album metadata and cover art, and keeping live performances, covers, and unofficial uploads intact without hijacking them.
- **Uninterrupted Background Video Audio & PiP Persistence** so switching tabs, minimizing to Picture-in-Picture, closing Now Playing, or locking your screen continues from the exact millisecond without restarting from the beginning.
- **Studio-Grade 2048-Point STFT & 3-Band Crossover Karaoke DSP** engineered to preserve punchy kick and bass while nulling center vocals cleanly with zero robotic warble, static, muffled drums, or volume pumping.
- **Monotonic Word-Intact Vocal-Locked Lyrics & Japanese Kanji Guard** that bolds the exact active syllable without cutting words mid-word, auto-aligns local `.lrc` files, syncs to music videos and live broadcasts, translates into 800+ languages with pronunciation guides, and locks Japanese tracks so Kanji is never misdetected as Chinese Hanzi.
- **Cross-Network & Zero-IP BOUNZE! Party & BOUNZE! It** allowing friends on the same Wi-Fi OR across different Wi-Fi, 4G, and 5G networks to join synced listening rooms and receive full track bundles using clean room codes and shareable invite links—never raw IP addresses.
- **Global Live Radio & Free Live TV Studio** powered entirely by live broadcast directories and multi-provider streams with real-time on-air song detection and live lyrics.
- **Expressive Bounzy Companion** that reacts to your track's energy, beat, and mood in real time—dancing to hype drops, crying during emotional ballads, drumming to rock anthems, and scratching vinyl in club sets.

---

## Feature Deep Dive

### 1. Studio Karaoke & 32-Bit Mastering DSP

Turn any local song or online stream into a clean, loud, studio-wide backing track in real time:

| Capability | Details |
| :--- | :--- |
| **Vocal Isolation Engine** | 2048-point STFT Mid/Side spectral Wiener vocal nulling paired with 3-band Linkwitz-Riley crossover processing (`< 195 Hz` kick & bass 100% preserved, `195 Hz–4.6 kHz` adaptive vocal suppression, `> 4.6 kHz` crisp stereo air) and automatic RMS loudness leveling so instrumentals stay punchy, clear, and wide. |
| **4 Vocal Modes** | Switch instantly between **Full Instrumental**, **Guide Vocal**, **Duet**, and **Acapella**. |
| **14 Genre Presets (Zero Horizontal Scroll)** | Tactile Neo-Brutalist wrapped preset grid tuned for Studio Pop, Ballad, Rock & Metal, Acoustic, K-Pop, Hip-Hop, EDM, Jazz, Lo-Fi, Choir, Live Concert, Podcast, Retro Vinyl, and Custom. |
| **Key & Tempo Control** | Real-time **+/-12 semitone** key transpose, playback speed control, 3-2-1 vocal lead-in countdown cues, backing harmony boost, and early-reflection hall fill. |
| **10-Band Parametric EQ & FX** | Full 10-band equalizer with custom saveable presets, bass boost, virtualizer, 8 acoustic reverb rooms, and stereo ping-pong echo. |

---

### 2. Precision Vocal-Locked Lyrics, Kanji Guard & Story Sharing

Lyrics in **BOUNZE!** are engineered to stay locked to the singer's real voice from first beat to fade-out:

- **Word-Intact Syllable Bolding & Monotonic Lock:** Words stay completely intact while the currently sung syllable bolds and illuminates smoothly in real time—never splitting words apart or jumping backward to finished lines.
- **Japanese Kanji vs. Hanzi Guard:** Song-level Kana detection automatically locks Japanese tracks to Japanese Kanji readings and translations so Kanji-only lines in J-Pop, J-Rock, and Anime tracks are never misclassified as Chinese Hanzi.
- **Local Vocal-Envelope Auto-Alignment:** Automatically detects and corrects timing offsets on badly timed local `.lrc` sidecar files, plus a dedicated 1-tap **Auto-Align to Real Vocals** trigger and fine +/-100ms / +/-500ms offset controls.
- **Live Music Video & Radio Sync:** View synced lyrics directly over a live mini-video preview without pausing playback, with SponsorBlock + duration-delta intro/outro alignment for cinematic music videos and push-driven ICY metadata sync for live radio stations.
- **3-Line Translation & Pronunciation:** Display original lyrics, natural multi-language translations across 800+ languages, and romanized pronunciation lines side by side with instant script detection.
- **Instagram Story Lyric Cards:** Pick your favorite lyric lines and export high-resolution aesthetic Neo-Brutalist cards ready for Instagram Stories and social sharing.

---

### 3. Official Studio Audio, Artist Catalog & In-App YouTube Music Sync

- **Pure Studio Audio Routing:** Clicking a song inside an Album automatically routes to verified official studio audio (`- Topic` / Art Track) instead of music video audio or unofficial reuploads, while strictly preserving your chosen single, EP, or album cover art and metadata.
- **Official Album Video Suite:** Every album automatically surfaces its verified **Official Music Videos**, fallback **Official Performance Videos**, and **Official Visualizers** per track while strictly filtering out podcasts, vlogs, fan lyric videos, and non-music clips.
- **Editorial Neo-Brutalist Artist & Album Views:** Full-screen Artist Profiles and Album Catalog views with deduplicated hero artwork, persistent one-tap **Now Playing mini-bar** (no pressing Back to open the player), and clean artist headers.
- **Direct In-App YouTube Music Sign-In:** Link and sync your YouTube Music account directly inside **BOUNZE!** without bouncing out to an external browser, paired with wrapped Neo-Brutalist hub controls and zero left-right button scrolling.
- **Seamless Background Video Audio & PiP Lock:** Minimize to PiP, switch tabs, or lock your screen and video playback stays locked at your exact timestamp without ever restarting from zero.
- **Strict Multi-Source Credits & Offline Downloader:** Enforced artist+title scoring across multiple metadata sources keeps Producer, Composer, Lyricist, Arranger, Mix/Master Engineer, Record Label, Release Date, Musical Key, BPM, Genre, and ISRC accurate—and downloads embed official high-res artwork and clean tags automatically.

---

### 4. Global Live Radio & Free Live TV Studio

- **100% Live Provider-Driven Radio:** Zero stale hardcoded station prefills—streams directly from live global directories including Radio-Browser mirrors, SomaFM, Nightride FM, and open public M3U radio feeds with seamless infinite station loading.
- **Expanded Free Live TV Providers:** Aggregates 50+ open global FAST, public broadcast, regional, and specialty live TV feeds (Samsung TV+, Pluto TV, Plex, Roku, Tubi, Xumo, Rakuten, DistroTV, LG Channels, Sling Free, Vizio WatchFree+, TiVo+, LocalNow, Stirr, PBS, TDT Europe, Asia/Japan/Korea/UK/US/Global feeds) with unrestricted stream playback.
- **Real-Time Broadcast Song Detector:** Identify songs playing on live Radio or TV channels on the spot and pull live synced lyrics automatically.

---

### 5. Cross-Network BOUNZE! Party & BOUNZE! It

Share live music sessions and audio files with friends on the **same Wi-Fi OR anywhere in the world** over mobile data or separate networks:

- **BOUNZE! Party (Global & Local Synced Rooms):** Host a synchronized room with a clean room code or scannable QR invite. Friends join from the same Wi-Fi radar or remotely across any network using clean shareable invite links (never raw IP addresses), control a collaborative queue, react with animated Bounzy stamps, and follow synced lyrics together.
- **BOUNZE! It (Anywhere Track & Bundle Throw):** Send complete local audio tracks—complete with embedded metadata tags, full-resolution cover art, and synced `.lrc` lyrics—locally over Wi-Fi or remotely via relay transfer codes without needing Quick Share.

---

### 6. 3D Physical Book Shelves, Creative Export Lab & Zen Focus Desk

- **Tactile 3D Book Shelves & Neo-Brutalist Library:** Browse your collection as real physical hardcover books resting on wood or Neo-Brutalist ledges with individual track HD covers, ribbed cream page edges, embossed cloth spines, silk ribbons, and spring pull-out physics—upgraded with tactile Neo-Brutalist Spine View & Auto Sort controls and clickable `#` album sort menus.
- **Creative Export Lab:** Design and export Neo-Brutalist receipts, vinyl sleeve posters, cassette J-cards, magazine covers, and gallery prints using a unified **All / Artist / Album / Track** source picker with instant search and cover thumbnails across 8 print templates.
- **Zen Focus Desk:** Drift-free Pomodoro focus timer (`5m Break`, `15m`, `25m`, `50m`, `90m`) paired with click-free procedural ambient soundscapes (rain, cafe, brown noise, ocean, fireplace, wind) and a distraction-free Fullscreen Zen mode.

---

### 7. Dynamic Wrapped / Replay Studio & Auto-Playlists

- **Scheduled Automatic Popups:** Automatically surfaces themed **Monthly Drops**, **Mid-Year Rewinds**, and **Yearly Wrapped** experiences on milestone dates instead of hiding behind a fixed button.
- **Dynamic Mascot Commentary, Marquees & Audio:** Every Replay adapts its theme colors, Neo-Brutalist marquee banners, animated typography, synced background track audio, and custom Bounzy commentary to your personal listening records.
- **1-Tap Auto-Generated Playlists:** Automatically turn your Replay rotation into permanent savable playlists inside your library.
- **1080p 30fps Story MP4 & PNG Export:** Export smooth animated 9:16 Replay videos at 1080x1920 resolution or crisp static poster cards ready to share anywhere.

---

### 8. 36 Live Home Widgets, Stage Skins, Visualizers & Adaptive Workspaces

- **36 Real-Time Home Screen Widgets:** Audio-reactive Glance widgets across vinyl decks, Bauhaus grids, frosted pills, cassette players, iPod classics, Walkmans, CRT monitors, dual DJ decks, holographic photocards, karaoke stages, lyric tickers, and Bounzy mascot decks with instant play/pause state sync.
- **Neo-Brutalist Visualizers & Stage Skins:** Beat-reactive Neo-Brutalist geometric art overlays, Retro 3D and Liquid Glass visualizers, upgraded stage styles, smooth marquee titles for long song names, and clean native Android MediaStyle playback notifications.
- **TV Cast Stage Projection:** Cast your active Now Playing skin (Vinyl, Cassette, CD, iPod, VU Meter, or Poster Card) with live spectrum bars, high-resolution artwork, and synced lyrics directly to external displays and TVs.
- **Adaptive Phone & Tablet Landscape Workspaces:** Full-width Library, Explore, and DSP studio layouts on tablets with an icon-only left dock rail, full-screen landscape Settings & Modals, contextual coach-mark guide arrows across the whole app, and a 1-tap Split or Full Now Playing toggle.
- **Instant Theme & Typography Switching:** Curated display, body, and mono font pairings plus dark and light Neo-Brutalist themes that switch instantaneously with crisp contrast across every surface and mascot outline.

---

### 9. 16 One-of-One Built-In App Icons

Every built-in launcher icon in **BOUNZE!** is individually crafted and switchable anytime inside **Settings -> App Icon**:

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
| **Acid Wink** | Authentic headphone winking Bounzy | **Vinyl** | LP vinyl grooves & tonearm |
| **Pink Pop** | Heart-eyes pop star & stage mic | **Cyber** | Glitch visor & circuit nodes |
| **Cyan Wave** | Live spectrum wave monitor | **Chrome** | Y2K liquid chrome star orb |
| **Obsidian** | Stealth neon-outline visor | **Cherry** | Twin musical-note cherries |
| **Poster Gold** | Crowned brutalist poster stamp | **Studio** | 3-channel tactile mixer console |
| **Matcha** | Zen leaf sprout & warm lo-fi cup | **Radio** | Pocket FM radio & antenna |
| **Lavender** | Crescent moon & dream cloud | **Volt** | High-voltage acid lightning bolt |
| **Coral** | Retro stereo cassette deck | **Note** | Chunky double beamed note stamp |

---

## Installing BOUNZE! on Android

1. Open the [**Latest Release**](https://github.com/minjeuuu/Bounze/releases/latest) page on your Android phone or tablet.
2. Download the latest signed **`BOUNZE-*-release.apk`** asset.
3. Tap the downloaded APK and allow installation from your browser or file manager if prompted.
4. Launch **BOUNZE!**, scan your local music folders or explore online streams, and customize your deck skin, mascot, theme, widgets, and launcher icon.

**Supported Platforms:** Android 8.0+ (phones, foldables, and tablets).

---

## Creator & Links

**BOUNZE!** is designed, engineered, and maintained by **Matthew Corpuz**.

- **Showcase Website:** https://minjeuuu.github.io/Bounze/
- **GitHub:** https://github.com/minjeuuu
- **Facebook:** https://www.facebook.com/anmnso
- **Instagram:** https://www.instagram.com/an_mnso
- **Releases:** https://github.com/minjeuuu/Bounze/releases
- **Issues & Feedback:** https://github.com/minjeuuu/Bounze/issues

---

## Copyright & All Rights Reserved

© 2026 **Matthew Corpuz**. All Rights Reserved.

**BOUNZE!**, the **Bounzy** mascot, custom app icons, widget designs, artwork, branding, and application builds are the exclusive intellectual property of **Matthew Corpuz**. Unauthorized copying, cloning, rebranding, redistribution, or commercial reuse is strictly prohibited without prior written permission.
