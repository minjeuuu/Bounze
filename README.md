# BOUNZE!

BOUNZE! is a native Android music player, studio DSP workstation, synced lyrics engine, and zero-IP Wi-Fi listening companion built with Kotlin, Jetpack Compose, Media3 ExoPlayer, Room, and Glance.

- Live showcase: https://minjeuuu.github.io/Bounze/
- Latest signed APK: https://github.com/minjeuuu/Bounze/releases/latest

## Feature Overview

| Area | Capabilities |
| :--- | :--- |
| **Audio Playback & Streaming** | Local lossless and compressed audio (FLAC, WAV, ALAC, MP3, AAC, M4A, OGG, OPUS) with native full-resolution embedded album art, plus YouTube Music audio/video streaming with exact-title matching, cover-safe unofficial upload preservation, and non-compilation album artwork matching. |
| **Studio Karaoke & 32-Bit DSP** | 2048-point STFT center-vocal isolation with 14 genre presets, Full Instrumental / Guide Vocal / Duet / Acapella modes, backing harmony boost, early-reflection hall fill, +/-12 semitone key transpose, 10-band parametric EQ, 8 reverb rooms, stereo ping-pong echo, and 3-2-1 vocal lead-in cues. |
| **Synced Lyrics & Translation** | Local `.lrc`, `.srt`, and embedded `USLT`/Vorbis lyrics with monotonic timing lock, automatic vocal-envelope offset alignment for badly timed local `.lrc` files, SponsorBlock + timed-caption alignment for YouTube Music Videos, 3-line translation and pronunciation, and smart spacing for enhanced word tags. |
| **Background Video Audio** | Keep listening to the exact audio of official music videos, covers, and local videos seamlessly while browsing other tabs or after leaving the app. |
| **BOUNZE! Party & BOUNZE! It** | Zero-IP local Wi-Fi listening rooms and fast track transfers (audio + embedded tags + HD cover art + synced `.lrc`) via Android NSD discovery, Wi-Fi multicast beacons, 4-character room codes, QR invites, and HTTP range streaming. |
| **Multi-Source Credits** | Automatic credit aggregation from local binary tags, YouTube Topic DDEX descriptions, Genius, MusicBrainz (with ISRC lookup), Deezer, Apple/iTunes, and Wikipedia covering Producer, Composer, Lyricist, Arranger, Engineer, Label, Release Date, BPM, Musical Key, and ISRC. |
| **Replay, Mascots & 36 Widgets** | Weekly, monthly, quarterly, yearly, and all-time Replay stories with track-matched themes and 9:16 PNG / animated MP4 export, audio-reactive Bounzy companion choreography, full-screen edge-to-edge Artist Profiles, adaptive phone and tablet layouts, and 36 real-time Glance home screen widgets. |

## Building from Source

### Requirements
- JDK 17 or JDK 21
- Android SDK Platform 35 (`compileSdk = 35`, `targetSdk = 35`, `minSdk = 24`)
- Gradle Wrapper (`./gradlew`)

### Build Commands

```bash
# Debug build
./gradlew assembleDebug

# Unit tests
./gradlew testDebugUnitTest

# Release build
./gradlew assembleRelease
```

Release builds sign with `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` when provided in the environment, falling back to `debug.keystore` for local development builds.

## Architecture

```text
app/src/main/java/com/example/orng/
  audio/      ExoPlayer playback service, pre-DSP PCM analysis bus, 10-band DSP, STFT karaoke processor
  data/       Room database & migrations, binary ID3/Vorbis/MP4/WAV audio & LRC importer, DataStore prefs
  lyrics/     Enhanced LRC/SRT parser, vocal-envelope aligner, YouTube MV aligner, translation engine
  online/     YouTube Music streaming, exact-title & version guard, multi-source credit & catalog resolvers
  party/      Zero-IP NSD/UDP discovery, Party LAN HTTP sync server, BOUNZE! It TCP bundle engine
  system/     Tag writer, Cast presentation bridge, local track + LRC packager
  ui/         Compose screens, full-screen artist/album views, Replay Studio, adaptive phone/tablet layouts
  wearable/   Bluetooth wearable live lyrics & media display bridge
  widgets/    36 real-time Glance home screen widget providers and telemetry renderers
docs/         Mobile-first GitHub Pages showcase site and official SVG/PNG assets
```

## License & Credits

Created and maintained by Anmnso.
