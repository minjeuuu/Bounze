package com.example.orng.companion

import androidx.compose.ui.graphics.Color

data class CompanionBuddySpec(
    val id: String,
    val name: String,
    val tagline: String,
    val primaryColor: Color,
    val cheekColor: Color
)

data class WardrobeItemSpec(
    val id: String,
    val name: String,
    val category: String, // "hat", "face", "neck", "room"
    val cost: Int
)

enum class CompanionPlacement(val id: String, val label: String) {
    CORNER_BUDDY("CORNER_BUDDY", "Corner Buddy"),
    MINI_PLAYER("MINI_PLAYER", "Mini-Player"),
    SHELF_PERCH("SHELF_PERCH", "Shelf Perch"),
    STAGE("STAGE", "Now Playing Stage"),
    HIDDEN("HIDDEN", "Hidden")
}

object CompanionCatalog {
    val buddies: List<CompanionBuddySpec> = listOf(
        CompanionBuddySpec("rubber_cloud", "Puffy Doodle Cloud", "Rubber-hose studio cloud", Color(0xFFFFFDF7), Color(0xFFDCF874)),
        CompanionBuddySpec("worly_blob", "Wave Pulse Buddy", "Big expressive studio eyes", Color(0xFF6E5BE6), Color(0xFFBFAFFF)),
        CompanionBuddySpec("star_spirit", "Starburst Doodle", "Spiky star with retro boots", Color(0xFFFFFDF7), Color(0xFFDCF874)),
        CompanionBuddySpec("mochi_cat", "Sleepy Mochi Cat", "Purrs at 92 BPM", Color(0xFFFFF8F2), Color(0xFFF6B8C8)),
        CompanionBuddySpec("cloud_bunny", "Fluffy Cloud Bunny", "Soft ears, loves ballads", Color(0xFFF4F7FF), Color(0xFFF4B6D3)),
        CompanionBuddySpec("pastel_ghost", "Tiny Pastel Ghost", "Floats to synth waves", Color(0xFFEDE7FA), Color(0xFFD0B8F6)),
        CompanionBuddySpec("mini_shiba", "Mini Shiba", "Tail wags on beat drops", Color(0xFFF9DFB8), Color(0xFFEFA593)),
        CompanionBuddySpec("vinyl_bear", "Tiny Vinyl Bear", "Collector of Hi-Res wax", Color(0xFFDCC4B0), Color(0xFFEFA8B8))
    )

    val wardrobe: List<WardrobeItemSpec> = listOf(
        WardrobeItemSpec("headphones_pastel", "Pastel Headphones", "hat", 0),
        WardrobeItemSpec("beret", "Artist Beret", "hat", 0),
        WardrobeItemSpec("tiny_sprout", "Leaf Sprout", "hat", 0),
        WardrobeItemSpec("sunglasses", "Retro Shades", "face", 0),
        WardrobeItemSpec("scarf", "Cozy Scarf", "neck", 0),
        WardrobeItemSpec("bow", "Ribbon Bow", "neck", 0),
        WardrobeItemSpec("cozy_rug", "Woven Desk Rug", "room", 0)
    )

    val chatterLines = listOf(
        "This chord progression feels like warm tea.",
        "24-bit clarity! My tiny ears approve.",
        "Don't forget a water break during study timer.",
        "Tap me anytime for good luck sparkles!",
        "Ooh, let's check the vinyl shelf next."
    )

    fun buddyById(id: String): CompanionBuddySpec =
        buddies.firstOrNull { it.id == id } ?: buddies.first()
}
