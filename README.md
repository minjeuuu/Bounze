# BOUNZE!

BOUNZE! is a native Android music player, studio DSP workstation, synced lyrics engine, and offline-first listening companion built with Kotlin, Jetpack Compose, Media3 ExoPlayer, Room, and Glance.

Live showcase: https://minjeuuu.github.io/Bounze/
Latest APK releases: https://github.com/minjeuuu/Bounze/releases

## Core Capabilities

- **Playback and Streaming**: Local lossless and compressed playback (FLAC, WAV, ALAC, MP3, AAC, M4A, OGG, OPUS) alongside native YouTube Music audio and video playback with version-aware metadata preservation for covers, live sessions, remixes, and unofficial uploads.
- **Studio DSP and Karaoke Engine**: Real-time 10-band parametric EQ, stereo width, bass/treble controls, studio reverb profiles, stereo ping-pong echo, tempo and key/pitch transposition (+/-12 semitones), and an STFT vocal isolation engine with Full Instrumental, Vocal Reduce, Guide Vocal, and Acapella modes.
- **Monotonic Synced Lyrics and MV Alignment**: Support for local `.lrc`, `.srt`, and embedded `USLT`/Vorbis synced lyrics with strict monotonic timing lock for user-timed files, word-level sweep, multilingual translation/romanization, and SponsorBlock + timed-caption music video alignment.
- **BOUNZE! Party and BOUNZE! It**: Zero-IP local network listening rooms and fast track-plus-lyrics package transfers (`.bounzepack` with embedded tags, artwork, and `.lrc`) powered by Android NSD (`_bounzeparty._tcp.` / `_bounzedrop._tcp.`), Wi-Fi multicast discovery, and 4-character room codes.
- **Multi-Source Credits and Tagging**: Automatic credit extraction from local ID3v2/Vorbis/MP4/WAV headers plus YouTube Music descriptions, MusicBrainz (including ISRC lookup), Deezer, and iTunes for producer, composer, lyricist, arranger, engineer, label, release date, BPM, and musical key.
- **Adaptive Phone and Tablet UI**: Dedicated phone and tablet rail/workspace layouts, 42+ visual themes, custom icon packs, fullscreen reactive visualizers, animated Bounzy companion choreography, and 36 real-time Glance home screen widgets driven by live audio telemetry.

## Building from Source

### Requirements
- JDK 17
- Android SDK Platform 35 (compileSdk 35, targetSdk 35, minSdk 24)
- Gradle 8.x (via `./gradlew`)

### Commands

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

Release signing uses environment variables (`KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) when configured, falling back to the local debug keystore for local development builds.

## Project Structure

- `app/src/main/java/com/example/orng/audio/` - ExoPlayer service, real-time PCM analysis bus, parametric DSP, and STFT karaoke processor
- `app/src/main/java/com/example/orng/data/` - Room database, migrations, audio/LRC importer, and DataStore preferences
- `app/src/main/java/com/example/orng/lyrics/` - LRC/SRT parser, vocal-sync aligner, YouTube MV aligner, and translation engine
- `app/src/main/java/com/example/orng/online/` - YouTube Music streaming, version guard, and multi-source credits resolution
- `app/src/main/java/com/example/orng/party/` - Local network NSD discovery, Party sync room host/guest, and BOUNZE! It transfer engine
- `app/src/main/java/com/example/orng/ui/` - Compose screens, adaptive tablet workspaces, themes, visualizers, and mascot choreography
- `app/src/main/java/com/example/orng/widgets/` - Glance home screen widgets and live telemetry renderer
- `docs/` - GitHub Pages showcase site
