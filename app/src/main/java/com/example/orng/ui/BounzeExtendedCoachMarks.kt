package com.example.orng.ui

data class BounzeScreenGuideTip(
    val screenKey: String,
    val title: String,
    val subtitle: String,
    val arrowDirection: String = "UP"
)

object BounzeExtendedGuideRegistry {
    val allScreenTips: List<BounzeScreenGuideTip> = listOf(
        BounzeScreenGuideTip("library_album_sort", "SORT BY TRACK #", "Tap the # header to switch Track #, A-Z, Duration, Most Played, or Reverse.", "UP"),
        BounzeScreenGuideTip("library_spine_toggle", "SHELF SPINE VIEW", "Switch between cover grid and vertical hardcover spines.", "UP"),
        BounzeScreenGuideTip("bounze_party_relay", "JOIN FROM ANY NETWORK", "Share your 6-character code or link so friends join on 4G, 5G, or any Wi-Fi.", "DOWN"),
        BounzeScreenGuideTip("bounze_it_relay", "INTERNET FILE DROP", "Send tracks and synced lyrics over any network with a 6-character code.", "DOWN"),
        BounzeScreenGuideTip("karaoke_studio", "STUDIO INSTRUMENTALS", "Strips center vocals while preserving bass punch and stereo width.", "UP"),
        BounzeScreenGuideTip("visualizer_studio", "NEO-BRUTAL VISUAL LAYERS", "Toggle geometric badges, halftone grids, and beat-reactive frames.", "UP"),
        BounzeScreenGuideTip("widget_studio", "HOME WIDGET STUDIO", "Customize colors, frames, and live previews before pinning.", "UP"),
        BounzeScreenGuideTip("yt_music_hub", "IN-APP ACCOUNT SYNC", "Sign in to YouTube Music right here without switching to a browser.", "UP"),
        BounzeScreenGuideTip("lyric_story_share", "INSTAGRAM STORY CARD", "Pick lines to export a 1080x1920 lyric card directly to Stories.", "DOWN"),
        BounzeScreenGuideTip("replay_studio", "AUTO REPLAY PLAYLISTS", "Save your top recap rotation as a permanent playlist in one tap.", "DOWN"),
        BounzeScreenGuideTip("artist_catalog_videos", "OFFICIAL RELEASES ONLY", "Shows official music videos, performance videos, and visualizers per track.", "UP"),
        BounzeScreenGuideTip("radio_live_sources", "LIVE DIRECTORY STREAMS", "Stations stream directly from live global radio providers.", "UP"),
        BounzeScreenGuideTip("tv_live_sources", "MULTI-SOURCE LIVE TV", "Browse global channels by country, category, or provider.", "UP"),
        BounzeScreenGuideTip("dsp_eq_presets", "STUDIO EQ PROFILES", "Load built-in studio curves or save custom headphone profiles.", "UP"),
        BounzeScreenGuideTip("downloader_vault", "OFFLINE VAULT", "Download official audio with embedded album cover and synced lyrics.", "UP"),
        BounzeScreenGuideTip("song_detector", "AUDIO RECOGNITION", "Identify nearby songs and open the official track directly.", "DOWN"),
        BounzeScreenGuideTip("arcade_companion", "COMPANION STAGE", "Cycle mascot moods, routines, and stage styles in real time.", "UP"),
        BounzeScreenGuideTip("creative_lab", "POSTER & RECEIPT LAB", "Turn your library into vinyl sleeves, cassette J-cards, and receipts.", "UP"),
        BounzeScreenGuideTip("zen_focus", "ZEN FOCUS DESK", "Pair Pomodoro intervals with continuous ambient soundscapes.", "UP")
    )

    fun tipFor(screenKey: String): BounzeScreenGuideTip? =
        allScreenTips.firstOrNull { it.screenKey == screenKey }
}
