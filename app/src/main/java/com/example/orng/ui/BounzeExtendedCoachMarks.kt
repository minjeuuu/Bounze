package com.example.orng.ui

data class BounzeScreenGuideTip(
    val screenKey: String,
    val title: String,
    val subtitle: String,
    val arrowDirection: String = "UP"
)

object BounzeExtendedGuideRegistry {
    val allScreenTips: List<BounzeScreenGuideTip> = listOf(
        BounzeScreenGuideTip("library_album_sort", "TAP # TO SORT TRACKS", "Switch Track #, A-Z, Duration, Most Played or Reverse instantly."),
        BounzeScreenGuideTip("bounze_party_relay", "ANY-NETWORK PARTY", "Share the clean Room Code — friends join from 4G, 5G, or any Wi-Fi."),
        BounzeScreenGuideTip("bounze_it_relay", "SEND FILES ANYWHERE", "Drop tracks globally via 6-char Relay Code — no same Wi-Fi required."),
        BounzeScreenGuideTip("karaoke_studio", "3-BAND STUDIO INSTRUMENTALS", "Preserves kick & bass while stripping center vocals cleanly."),
        BounzeScreenGuideTip("visualizer_studio", "NEO-BRUTAL ART LAYERS", "Toggle beat-reactive stickers, halftone stamps, and stage skins."),
        BounzeScreenGuideTip("widget_studio", "LIVE GLANCE WIDGET STUDIO", "Customize colors, frames, and preview every home-screen deck."),
        BounzeScreenGuideTip("yt_music_hub", "IN-APP SYNC SIGN-IN", "Connect YouTube Music directly inside Bounze with zero browser jumps."),
        BounzeScreenGuideTip("lyric_story_share", "IG STORY LYRIC CARDS", "Select favorite lines and export 1080x1920 aesthetic cards."),
        BounzeScreenGuideTip("replay_studio", "DYNAMIC REPLAYS & PLAYLISTS", "Auto-save your Replay top rotation into a permanent playlist.")
    )

    fun tipFor(screenKey: String): BounzeScreenGuideTip? =
        allScreenTips.firstOrNull { it.screenKey == screenKey }
}
