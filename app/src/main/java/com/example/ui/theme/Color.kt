package com.example.ui.theme

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import kotlin.math.max
import kotlin.math.min

enum class DecorativeOverlay {
    NONE,
    GRID_PAPER,
    DOT_MATRIX,
    SPARKLES,
    STICKERS
}

enum class BorderStyle {
    SOFT_ELEVATED,
    CRISP_INK,
    GLASS_HAIRLINE
}

enum class ChromeStyle(val id: String, val label: String) {
    NEOBRUTAL_CANDY("neobrutal_candy", "Structure Brutal"),
    NEOBRUTAL_WINDOW("neobrutal_window", "Y2K Pop-Up Window"),
    IOS_LIQUID_GLASS("ios_liquid_glass", "iOS Liquid Glass"),
    POWERAMP_PRO("poweramp_pro", "Obsidian Hi-Fi"),
    EDITORIAL_BENTO("editorial_bento", "Editorial Bento");

    companion object {
        fun byId(id: String): ChromeStyle? = entries.firstOrNull { it.id == id }
    }
}

data class OrngThemePalette(
    val id: String,
    val name: String,
    val subtitle: String,
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val ink: Color,
    val inkMuted: Color,
    val accent: Color,
    val accent2: Color,
    val onAccent: Color,
    val success: Color = Color(0xFF4CAF7D),
    val warning: Color = Color(0xFFE8A44F),
    val danger: Color = Color(0xFFD96B78),
    val borderColor: Color = ink.copy(alpha = 0.14f),
    val cornerRadiusDp: Float = 18f,
    val borderStyle: BorderStyle = BorderStyle.SOFT_ELEVATED,
    val overlay: DecorativeOverlay = DecorativeOverlay.NONE,
    val unlockCost: Int = 0,
    val shadowOffsetDp: Float = 0f,
    val cardHighlight: Color = accent2,
    val showMarqueeRibbon: Boolean = false,
    val showCurvedHeader: Boolean = false,
    val isEditorialBento: Boolean = false,
    val chromeStyle: ChromeStyle = if (borderStyle == BorderStyle.CRISP_INK) ChromeStyle.NEOBRUTAL_CANDY else if (borderStyle == BorderStyle.GLASS_HAIRLINE) ChromeStyle.IOS_LIQUID_GLASS else ChromeStyle.EDITORIAL_BENTO,
    val borderWidthDp: Float = -1f,
    val fontWeightBoost: Boolean = false,
    val defaultBackdropStyle: String? = null
)

object OrngThemes {
    val PaperGrid = OrngThemePalette(
        id = "paper_grid",
        name = "Paper Grid",
        subtitle = "Architectural graph-paper cream, electric cobalt, acid lime & crisp ink",
        isDark = false,
        bg = Color(0xFFFAF7F0),
        surface = Color(0xFFFFFFFF),
        surface2 = Color(0xFFF1EDE2),
        ink = Color(0xFF111111),
        inkMuted = Color(0xFF474452),
        accent = Color(0xFF2B3BFF),
        accent2 = Color(0xFFFF6B57),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF111111),
        cornerRadiusDp = 20f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.GRID_PAPER,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFFD2F56F),
        chromeStyle = ChromeStyle.NEOBRUTAL_CANDY,
        borderWidthDp = 2.6f,
        fontWeightBoost = false,
        defaultBackdropStyle = "GRAPH_GRID"
    )

    val IndustrialConcrete = OrngThemePalette(
        id = "industrial_concrete",
        name = "Industrial Concrete",
        subtitle = "Raw concrete slate, heavy 3.2dp ink frames, safety orange & hazard yellow",
        isDark = false,
        bg = Color(0xFFDCDAD2),
        surface = Color(0xFFF3F1EA),
        surface2 = Color(0xFFC9C6BC),
        ink = Color(0xFF0E0E10),
        inkMuted = Color(0xFF3A3936),
        accent = Color(0xFFFF5500),
        accent2 = Color(0xFFFFD600),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF0E0E10),
        cornerRadiusDp = 12f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.DOT_MATRIX,
        shadowOffsetDp = 5.5f,
        cardHighlight = Color(0xFFFFD600),
        chromeStyle = ChromeStyle.NEOBRUTAL_CANDY,
        borderWidthDp = 3.2f,
        fontWeightBoost = true,
        defaultBackdropStyle = "DOT_MATRIX"
    )

    val ElectricNeon = OrngThemePalette(
        id = "electric_neon",
        name = "Electric Neon",
        subtitle = "Obsidian dark canvas, acid lime glow frames, hot magenta & wireframe grid",
        isDark = true,
        bg = Color(0xFF0B0B10),
        surface = Color(0xFF151520),
        surface2 = Color(0xFF212132),
        ink = Color(0xFFF7F8FF),
        inkMuted = Color(0xFFBDC0D6),
        accent = Color(0xFFCCFF00),
        accent2 = Color(0xFFFF2E93),
        onAccent = Color(0xFF0B0B10),
        borderColor = Color(0xFFCCFF00),
        cornerRadiusDp = 18f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.GRID_PAPER,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFFCCFF00),
        chromeStyle = ChromeStyle.NEOBRUTAL_CANDY,
        borderWidthDp = 2.8f,
        fontWeightBoost = true,
        defaultBackdropStyle = "TECH_WIREFRAME"
    )

    val AcidLimeBrutal = OrngThemePalette(
        id = "acid_lime_brutal",
        name = "Acid Lime Studio",
        subtitle = "Electric acid lime, crisp white cards, hot coral & hard black ink",
        isDark = false,
        bg = Color(0xFFCCFF00),
        surface = Color(0xFFFFFFFF),
        surface2 = Color(0xFFD6B8FF),
        ink = Color(0xFF111111),
        inkMuted = Color(0xFF3E3B47),
        accent = Color(0xFFFF6B57),
        accent2 = Color(0xFF9E6BFF),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF111111),
        cornerRadiusDp = 16f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.NONE,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFFFFE14D),
        chromeStyle = ChromeStyle.NEOBRUTAL_CANDY
    )

    val Y2kPopupWindow = OrngThemePalette(
        id = "y2k_popup_window",
        name = "Y2K Pop-Up Pastel",
        subtitle = "Retro desktop window headers, butter cream panels & bubblegum pink",
        isDark = false,
        bg = Color(0xFFF3ECFF),
        surface = Color(0xFFFFFDF0),
        surface2 = Color(0xFFE3D0FF),
        ink = Color(0xFF28193D),
        inkMuted = Color(0xFF5D4B75),
        accent = Color(0xFFFF5BA8),
        accent2 = Color(0xFFC9A7EB),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF28193D),
        cornerRadiusDp = 14f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.GRID_PAPER,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFFC9A7EB),
        chromeStyle = ChromeStyle.NEOBRUTAL_WINDOW
    )

    val SectorTechBrutal = OrngThemePalette(
        id = "sector_tech_brutal",
        name = "Sector Tech Mono",
        subtitle = "Stark obsidian & paper white technical brutalism with signal lime",
        isDark = true,
        bg = Color(0xFF0C0C0E),
        surface = Color(0xFF17171B),
        surface2 = Color(0xFF232329),
        ink = Color(0xFFFFFFFF),
        inkMuted = Color(0xFFB4B6C2),
        accent = Color(0xFFD6FF38),
        accent2 = Color(0xFFFFFFFF),
        onAccent = Color(0xFF0C0C0E),
        borderColor = Color(0xFFFFFFFF),
        cornerRadiusDp = 12f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.NONE,
        shadowOffsetDp = 4f,
        cardHighlight = Color(0xFFD6FF38),
        chromeStyle = ChromeStyle.NEOBRUTAL_CANDY
    )

    val BubblegumComicZine = OrngThemePalette(
        id = "bubblegum_comic_zine",
        name = "Bubblegum Zine",
        subtitle = "Hot bubblegum pink, sunny yellow buttons, mint pop & heavy ink",
        isDark = false,
        bg = Color(0xFFFF9DE2),
        surface = Color(0xFFFFFBF2),
        surface2 = Color(0xFFFFE55C),
        ink = Color(0xFF141218),
        inkMuted = Color(0xFF473E4E),
        accent = Color(0xFF3300FF),
        accent2 = Color(0xFF7AE7DF),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF141218),
        cornerRadiusDp = 16f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.NONE,
        shadowOffsetDp = 5f,
        cardHighlight = Color(0xFFFFE55C),
        chromeStyle = ChromeStyle.NEOBRUTAL_CANDY
    )

    val StudentGridDesk = OrngThemePalette(
        id = "student_grid_desk",
        name = "Cream Desk Grid",
        subtitle = "Clean graph-paper notebook cream with sunny yellow & coral blocks",
        isDark = false,
        bg = Color(0xFFFFFBF0),
        surface = Color(0xFFFFFFFF),
        surface2 = Color(0xFFFFF1C7),
        ink = Color(0xFF18161C),
        inkMuted = Color(0xFF5A5563),
        accent = Color(0xFFFF6447),
        accent2 = Color(0xFFCBB8FF),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF18161C),
        cornerRadiusDp = 18f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.GRID_PAPER,
        shadowOffsetDp = 4f,
        cardHighlight = Color(0xFFFFD95A),
        chromeStyle = ChromeStyle.NEOBRUTAL_CANDY
    )

    val BrutalismFest = OrngThemePalette(
        id = "brutalism_fest",
        name = "Brutalism Fest Neon",
        subtitle = "Electric cobalt, neon magenta, mint pop & crisp black grid",
        isDark = false,
        bg = Color(0xFFFFE0FF),
        surface = Color(0xFFFFFFFF),
        surface2 = Color(0xFF3DFF9E),
        ink = Color(0xFF0A0A0A),
        inkMuted = Color(0xFF2E2A3B),
        accent = Color(0xFF2B2BFF),
        accent2 = Color(0xFFFF1AFF),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF0A0A0A),
        cornerRadiusDp = 10f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.GRID_PAPER,
        shadowOffsetDp = 5f,
        cardHighlight = Color(0xFF3DFF9E),
        chromeStyle = ChromeStyle.NEOBRUTAL_CANDY
    )

    val ApricotAnalyticsBrutal = OrngThemePalette(
        id = "apricot_analytics_brutal",
        name = "Apricot & Lime Deck",
        subtitle = "Warm apricot canvas, acid lime cards, lilac modules & coral pill",
        isDark = false,
        bg = Color(0xFFFFD289),
        surface = Color(0xFFFFFDF7),
        surface2 = Color(0xFFD2F56F),
        ink = Color(0xFF141218),
        inkMuted = Color(0xFF473F4E),
        accent = Color(0xFFFF7559),
        accent2 = Color(0xFFB39CFF),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF141218),
        cornerRadiusDp = 22f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.NONE,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFFD2F56F),
        chromeStyle = ChromeStyle.NEOBRUTAL_CANDY
    )

    val MoonDropCreamBrutal = OrngThemePalette(
        id = "moon_drop_cream_brutal",
        name = "Moon Drop Ivory",
        subtitle = "Warm ivory canvas, sunny yellow CTAs, lilac frames & coral timers",
        isDark = false,
        bg = Color(0xFFFFF8EE),
        surface = Color(0xFFFFFFFF),
        surface2 = Color(0xFFC9B5FF),
        ink = Color(0xFF16131E),
        inkMuted = Color(0xFF534C61),
        accent = Color(0xFFFFD84D),
        accent2 = Color(0xFFFF8EE2),
        onAccent = Color(0xFF16131E),
        borderColor = Color(0xFF16131E),
        cornerRadiusDp = 20f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.NONE,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFFFF5C3E),
        chromeStyle = ChromeStyle.NEOBRUTAL_CANDY
    )

    val NewsprintZineBrutal = OrngThemePalette(
        id = "newsprint_zine_brutal",
        name = "Newsprint Comic Zine",
        subtitle = "Vintage cream newsprint, bubblegum rose, teal & fiery tangerine",
        isDark = false,
        bg = Color(0xFFF5E9D3),
        surface = Color(0xFFFFF9EC),
        surface2 = Color(0xFFFF85B3),
        ink = Color(0xFF141210),
        inkMuted = Color(0xFF4B433B),
        accent = Color(0xFFFF6B1A),
        accent2 = Color(0xFF5FB3A2),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF141210),
        cornerRadiusDp = 16f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.NONE,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFFFFC93C),
        chromeStyle = ChromeStyle.NEOBRUTAL_CANDY
    )

    val StructureCobaltBrutal = OrngThemePalette(
        id = "structure_cobalt_brutal",
        name = "Structure Cobalt",
        subtitle = "Pure architectural white, bold cobalt blue, canary yellow & ink",
        isDark = false,
        bg = Color(0xFFFFFFFF),
        surface = Color(0xFFFFFFFF),
        surface2 = Color(0xFFFFE600),
        ink = Color(0xFF0A0A0A),
        inkMuted = Color(0xFF3A3A3A),
        accent = Color(0xFF0038FF),
        accent2 = Color(0xFFFFE600),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF0A0A0A),
        cornerRadiusDp = 6f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.NONE,
        shadowOffsetDp = 5.5f,
        cardHighlight = Color(0xFFFFE600),
        chromeStyle = ChromeStyle.NEOBRUTAL_CANDY
    )

    val DarkElementsBrutal = OrngThemePalette(
        id = "dark_elements_brutal",
        name = "Dark Candy UI Kit",
        subtitle = "Charcoal grain studio with pastel coral, mint, sky & pink panels",
        isDark = true,
        bg = Color(0xFF141414),
        surface = Color(0xFF1E1E22),
        surface2 = Color(0xFF2A2A32),
        ink = Color(0xFFF7F7FA),
        inkMuted = Color(0xFFB4B4C2),
        accent = Color(0xFFFF785A),
        accent2 = Color(0xFF7CD4FF),
        onAccent = Color(0xFF111111),
        borderColor = Color(0xFFE5E7EB),
        cornerRadiusDp = 16f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.NONE,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFF8CFF9B),
        chromeStyle = ChromeStyle.NEOBRUTAL_WINDOW
    )

    val LavenderLimeBrutal = OrngThemePalette(
        id = "lavender_lime_brutal",
        name = "Lavender & Lime Brutal",
        subtitle = "Neobrutal lavender, acid lime & crisp ink borders",
        isDark = false,
        bg = Color(0xFFD9C7FF),
        surface = Color(0xFFFFFDF7),
        surface2 = Color(0xFFDCF874),
        ink = Color(0xFF181523),
        inkMuted = Color(0xFF473E63),
        accent = Color(0xFF6B4FE0),
        accent2 = Color(0xFFDCF874),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF181523),
        cornerRadiusDp = 16f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.NONE,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFFDCF874),
        chromeStyle = ChromeStyle.NEOBRUTAL_CANDY
    )

    val HandDrawnBrutalWindows = OrngThemePalette(
        id = "handdrawn_brutal_windows",
        name = "Hand-Drawn Windows",
        subtitle = "Dark charcoal studio with pastel coral, lilac & mint retro windows",
        isDark = true,
        bg = Color(0xFF1A1820),
        surface = Color(0xFF282532),
        surface2 = Color(0xFF343042),
        ink = Color(0xFFFFFBF2),
        inkMuted = Color(0xFFCBBEE6),
        accent = Color(0xFFFF9482),
        accent2 = Color(0xFFA6F0C6),
        onAccent = Color(0xFF17141D),
        borderColor = Color(0xFFFFFBF2),
        cornerRadiusDp = 16f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.DOT_MATRIX,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFFC5B4FF),
        chromeStyle = ChromeStyle.NEOBRUTAL_WINDOW
    )

    val DinerAlienFries = OrngThemePalette(
        id = "diner_alien_fries",
        name = "Weird Diner Pop",
        subtitle = "Acid lime, hot cherry red, cream posters & heavy comic ink",
        isDark = false,
        bg = Color(0xFFC8F947),
        surface = Color(0xFFFFF8EB),
        surface2 = Color(0xFFFFD166),
        ink = Color(0xFF121016),
        inkMuted = Color(0xFF453D34),
        accent = Color(0xFFFF3B5C),
        accent2 = Color(0xFF6B4FE0),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF121016),
        cornerRadiusDp = 14f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.NONE,
        shadowOffsetDp = 5f,
        cardHighlight = Color(0xFFFFE548),
        chromeStyle = ChromeStyle.NEOBRUTAL_CANDY
    )

    val PowerampDarkPro = OrngThemePalette(
        id = "poweramp_dark_pro",
        name = "Obsidian Hi-Fi",
        subtitle = "Pitch obsidian studio deck with glowing neon mint EQ rails",
        isDark = true,
        bg = Color(0xFF0A0B0F),
        surface = Color(0xFF161820),
        surface2 = Color(0xFF212430),
        ink = Color(0xFFF5F7FA),
        inkMuted = Color(0xFF9EA5B5),
        accent = Color(0xFF5CF28B),
        accent2 = Color(0xFF4DD0E1),
        onAccent = Color(0xFF09130D),
        borderColor = Color(0xFFFFFFFF).copy(alpha = 0.14f),
        cornerRadiusDp = 18f,
        borderStyle = BorderStyle.GLASS_HAIRLINE,
        overlay = DecorativeOverlay.NONE,
        shadowOffsetDp = 0f,
        cardHighlight = Color(0xFF5CF28B),
        chromeStyle = ChromeStyle.POWERAMP_PRO
    )

    val AppleIosLightFrost = OrngThemePalette(
        id = "apple_ios_light_frost",
        name = "iOS Frost Light",
        subtitle = "Authentic iOS frosted pearl white, vibrant crimson & hairline glass",
        isDark = false,
        bg = Color(0xFFF4F5F9),
        surface = Color(0xFFFFFFFF),
        surface2 = Color(0xFFECEEF5),
        ink = Color(0xFF111216),
        inkMuted = Color(0xFF6B7080),
        accent = Color(0xFFFA243C),
        accent2 = Color(0xFFFF6B81),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF111216).copy(alpha = 0.08f),
        cornerRadiusDp = 24f,
        borderStyle = BorderStyle.GLASS_HAIRLINE,
        overlay = DecorativeOverlay.NONE,
        shadowOffsetDp = 0f,
        cardHighlight = Color(0xFFFFD8DF),
        chromeStyle = ChromeStyle.IOS_LIQUID_GLASS
    )

    val WorlyMascotViolet = OrngThemePalette(
        id = "worly_mascot_violet",
        name = "Violet Wave Cream",
        subtitle = "Curved electric violet wave & warm cream bento cards",
        isDark = false,
        bg = Color(0xFFFAF8FF),
        surface = Color(0xFFFFFFFF),
        surface2 = Color(0xFFECE7FF),
        ink = Color(0xFF1D1A2B),
        inkMuted = Color(0xFF5F587A),
        accent = Color(0xFF6E5BE6),
        accent2 = Color(0xFFBFAFFF),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF1D1A2B),
        cornerRadiusDp = 20f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.NONE,
        shadowOffsetDp = 4f,
        cardHighlight = Color(0xFF6E5BE6),
        showCurvedHeader = true
    )

    val EditorialSoftBento = OrngThemePalette(
        id = "editorial_soft_bento",
        name = "Editorial Soft Bento",
        subtitle = "Clean studio white & pastel bento tiles",
        isDark = false,
        bg = Color(0xFFFCFCFE),
        surface = Color(0xFFF4F3F8),
        surface2 = Color(0xFFEBE8F5),
        ink = Color(0xFF111111),
        inkMuted = Color(0xFF5A5866),
        accent = Color(0xFF111111),
        accent2 = Color(0xFFC3A6FF),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF111111).copy(alpha = 0.14f),
        cornerRadiusDp = 22f,
        borderStyle = BorderStyle.SOFT_ELEVATED,
        overlay = DecorativeOverlay.NONE,
        cardHighlight = Color(0xFFC5F2DA),
        isEditorialBento = true
    )

    val LilacCreamNeobrutal = OrngThemePalette(
        id = "lilac_cream_neobrutal",
        name = "Lilac Cream Cards",
        subtitle = "Pastel lilac deck & crisp cream retro control cards",
        isDark = false,
        bg = Color(0xFFE6B8FF),
        surface = Color(0xFFF6F2DF),
        surface2 = Color(0xFFFFFAEB),
        ink = Color(0xFF14121B),
        inkMuted = Color(0xFF4A425A),
        accent = Color(0xFF6C47DB),
        accent2 = Color(0xFFDCF874),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF14121B),
        cornerRadiusDp = 18f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.SPARKLES,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFFF6F2DF)
    )

    val GameDmgLime = OrngThemePalette(
        id = "game_dmg_lime",
        name = "Game Boy Acid Lime",
        subtitle = "Retro DMG handheld olive screen, pixel ink & acid pop",
        isDark = false,
        bg = Color(0xFFD6F76D),
        surface = Color(0xFFFAFBE8),
        surface2 = Color(0xFFB5E34B),
        ink = Color(0xFF132215),
        inkMuted = Color(0xFF39523B),
        accent = Color(0xFF7B2CBF),
        accent2 = Color(0xFFFF66B3),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF132215),
        cornerRadiusDp = 12f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.DOT_MATRIX,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFFFFE042)
    )

    val CandyBlockBlast = OrngThemePalette(
        id = "game_block_blast",
        name = "Candy Block Blast",
        subtitle = "Electric cobalt, bubblegum pink & sunny yellow puzzle blocks",
        isDark = false,
        bg = Color(0xFF8BE8FF),
        surface = Color(0xFFFFFCF2),
        surface2 = Color(0xFFFFD166),
        ink = Color(0xFF14182B),
        inkMuted = Color(0xFF3C446B),
        accent = Color(0xFFFF3E8A),
        accent2 = Color(0xFF3A86FF),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF14182B),
        cornerRadiusDp = 16f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.SPARKLES,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFFFFE259)
    )

    val FamicomPopCream = OrngThemePalette(
        id = "game_famicom_pop",
        name = "Famicom Cream & Red",
        subtitle = "Classic cream console deck, crimson buttons & gold trim",
        isDark = false,
        bg = Color(0xFFFFF1D0),
        surface = Color(0xFFFFFFFF),
        surface2 = Color(0xFFFFC857),
        ink = Color(0xFF211114),
        inkMuted = Color(0xFF6B3A40),
        accent = Color(0xFFE63946),
        accent2 = Color(0xFF2EC4B6),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF211114),
        cornerRadiusDp = 14f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.GRID_PAPER,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFFFFD166)
    )

    val SnesBerryLavender = OrngThemePalette(
        id = "game_snes_lavender",
        name = "SNES Lavender Console",
        subtitle = "90s lavender controller deck with lilac & violet action pills",
        isDark = false,
        bg = Color(0xFFD6CCFF),
        surface = Color(0xFFF7F4FF),
        surface2 = Color(0xFF9BF6FF),
        ink = Color(0xFF1B1530),
        inkMuted = Color(0xFF4F4572),
        accent = Color(0xFF6A38FF),
        accent2 = Color(0xFFB388FF),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF1B1530),
        cornerRadiusDp = 16f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.DOT_MATRIX,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFFA0FF8C)
    )

    val CyberArcadeNeon = OrngThemePalette(
        id = "game_cyber_arcade",
        name = "Cyber Arcade Neon",
        subtitle = "Midnight arcade cabinet with hot magenta, cyan & acid glow",
        isDark = true,
        bg = Color(0xFF140E29),
        surface = Color(0xFF211842),
        surface2 = Color(0xFF2E225B),
        ink = Color(0xFFFDF8FF),
        inkMuted = Color(0xFFCBB9EE),
        accent = Color(0xFFFF2E93),
        accent2 = Color(0xFF00F5D4),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF00F5D4),
        cornerRadiusDp = 14f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.DOT_MATRIX,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFFFFE600)
    )

    val BurgerFriesBrutal = OrngThemePalette(
        id = "game_burger_brutal",
        name = "Candy Diner Pop",
        subtitle = "Tangerine pop, hot pink shake & crispy ink neobrutalism",
        isDark = false,
        bg = Color(0xFFFFB5E8),
        surface = Color(0xFFFFFBE6),
        surface2 = Color(0xFFFF9F1C),
        ink = Color(0xFF1B1410),
        inkMuted = Color(0xFF5D463A),
        accent = Color(0xFFFF4D6D),
        accent2 = Color(0xFF4CC9F0),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF1B1410),
        cornerRadiusDp = 18f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.SPARKLES,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFFCCFF33)
    )

    val PlushieBowCoverflow = OrngThemePalette(
        id = "plushie_bow_coverflow",
        name = "Cozy Bow Coverflow",
        subtitle = "Blush cream paper, ribbon pink & tilted sleeves",
        isDark = false,
        bg = Color(0xFFFCF5F2),
        surface = Color(0xFFFFFFFF),
        surface2 = Color(0xFFFBE9EF),
        ink = Color(0xFF35262B),
        inkMuted = Color(0xFF7B626B),
        accent = Color(0xFFD96B93),
        accent2 = Color(0xFFF4A7C3),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF35262B).copy(alpha = 0.20f),
        cornerRadiusDp = 24f,
        borderStyle = BorderStyle.SOFT_ELEVATED,
        overlay = DecorativeOverlay.SPARKLES,
        cardHighlight = Color(0xFFFFD6E6),
        isEditorialBento = true
    )

    val VinylEspressoDesk = OrngThemePalette(
        id = "vinyl_espresso_desk",
        name = "Vinyl Espresso Desk",
        subtitle = "Warm walnut wood, parchment label & glass pills",
        isDark = true,
        bg = Color(0xFF2B231D),
        surface = Color(0xFF3A3028),
        surface2 = Color(0xFF493C32),
        ink = Color(0xFFFAF3EA),
        inkMuted = Color(0xFFD0C0B0),
        accent = Color(0xFFE8C99B),
        accent2 = Color(0xFFBFA074),
        onAccent = Color(0xFF241C16),
        borderColor = Color(0xFFE8C99B).copy(alpha = 0.28f),
        cornerRadiusDp = 22f,
        borderStyle = BorderStyle.GLASS_HAIRLINE,
        overlay = DecorativeOverlay.NONE,
        cardHighlight = Color(0xFFE8C99B)
    )

    val MidnightEditorialLime = OrngThemePalette(
        id = "midnight_editorial_lime",
        name = "Midnight Lime Studio",
        subtitle = "Obsidian dark with neon lime & coral bento cards",
        isDark = true,
        bg = Color(0xFF141416),
        surface = Color(0xFF202024),
        surface2 = Color(0xFF2B2B32),
        ink = Color(0xFFF7F7FA),
        inkMuted = Color(0xFFAFAFB8),
        accent = Color(0xFFCCFF33),
        accent2 = Color(0xFFD2B8FF),
        onAccent = Color(0xFF141416),
        borderColor = Color(0xFFCCFF33).copy(alpha = 0.35f),
        cornerRadiusDp = 22f,
        borderStyle = BorderStyle.GLASS_HAIRLINE,
        overlay = DecorativeOverlay.NONE,
        cardHighlight = Color(0xFFCCFF33),
        isEditorialBento = true
    )

    val AppleLiquidGlass = OrngThemePalette(
        id = "apple_liquid_glass",
        name = "Apple Liquid Glass",
        subtitle = "iOS crimson-berry aurora, frosted pill glass & Hi-Res shimmer",
        isDark = true,
        bg = Color(0xFF3A102B),
        surface = Color(0xFF561D42),
        surface2 = Color(0xFF6B2854),
        ink = Color(0xFFFFF7FB),
        inkMuted = Color(0xFFE7C7DA),
        accent = Color(0xFFFF4D8D),
        accent2 = Color(0xFFFFC2E2),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFFFFFFFF).copy(alpha = 0.28f),
        cornerRadiusDp = 24f,
        borderStyle = BorderStyle.GLASS_HAIRLINE,
        overlay = DecorativeOverlay.SPARKLES,
        cardHighlight = Color(0xFFFF4D8D),
        isEditorialBento = true
    )

    val LavenderStationery = OrngThemePalette(
        id = "lavender_stationery",
        name = "Lavender Stationery",
        subtitle = "Default stationery grid & lavender milk",
        isDark = false,
        bg = Color(0xFFF9F6FF),
        surface = Color(0xFFF2ECFE),
        surface2 = Color(0xFFE9E0FB),
        ink = Color(0xFF211A33),
        inkMuted = Color(0xFF61547A),
        accent = Color(0xFF8368C7),
        accent2 = Color(0xFFCBB2F6),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF211A33).copy(alpha = 0.72f),
        cornerRadiusDp = 18f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.GRID_PAPER
    )

    val LavenderMilk = OrngThemePalette(
        id = "lavender_milk",
        name = "Lavender Milk",
        subtitle = "Soft dreamy lavender cream",
        isDark = false,
        bg = Color(0xFFF6F2FF),
        surface = Color(0xFFEEE7FC),
        surface2 = Color(0xFFE5DBF9),
        ink = Color(0xFF28203B),
        inkMuted = Color(0xFF665A80),
        accent = Color(0xFF8C72CB),
        accent2 = Color(0xFFD0B8F6),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF8C72CB).copy(alpha = 0.24f)
    )

    val StationeryGrid = OrngThemePalette(
        id = "stationery_grid",
        name = "Study Grid Paper",
        subtitle = "Graph paper & crisp sticker cards",
        isDark = false,
        bg = Color(0xFFFCFBF7),
        surface = Color(0xFFF7F5EC),
        surface2 = Color(0xFFEFECE0),
        ink = Color(0xFF1E1E1C),
        inkMuted = Color(0xFF5D5C55),
        accent = Color(0xFF8BBCE3),
        accent2 = Color(0xFFB5D69D),
        onAccent = Color(0xFF1E1E1C),
        borderColor = Color(0xFF1E1E1C),
        cornerRadiusDp = 16f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.GRID_PAPER
    )

    val CloudWhitePeriwinkle = OrngThemePalette(
        id = "cloud_periwinkle",
        name = "Cloud & Periwinkle",
        subtitle = "Airy cloud white & periwinkle blue",
        isDark = false,
        bg = Color(0xFFF8FAFF),
        surface = Color(0xFFEEF2FE),
        surface2 = Color(0xFFE2E8FC),
        ink = Color(0xFF1E2440),
        inkMuted = Color(0xFF596388),
        accent = Color(0xFF6D7CE0),
        accent2 = Color(0xFFBFC8FB),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF6D7CE0).copy(alpha = 0.24f),
        overlay = DecorativeOverlay.DOT_MATRIX
    )

    val MatchaCream = OrngThemePalette(
        id = "matcha_cream",
        name = "Matcha Cream",
        subtitle = "Soft whipped green tea",
        isDark = false,
        bg = Color(0xFFF3F8F1),
        surface = Color(0xFFE7F0E3),
        surface2 = Color(0xFFDBE8D4),
        ink = Color(0xFF1F2D21),
        inkMuted = Color(0xFF556A57),
        accent = Color(0xFF6D9E72),
        accent2 = Color(0xFFBBD9B9),
        onAccent = Color(0xFFFFFFFF)
    )

    val SageNotebook = OrngThemePalette(
        id = "sage_notebook",
        name = "Sage Notebook",
        subtitle = "Botanical stationery & crisp lines",
        isDark = false,
        bg = Color(0xFFF6FAF3),
        surface = Color(0xFFECF3E6),
        surface2 = Color(0xFFE0EBDA),
        ink = Color(0xFF1E281F),
        inkMuted = Color(0xFF536655),
        accent = Color(0xFF669469),
        accent2 = Color(0xFFC3DFB9),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF1E281F).copy(alpha = 0.72f),
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.GRID_PAPER
    )

    val SakuraCloud = OrngThemePalette(
        id = "sakura_cloud",
        name = "Sakura Cloud",
        subtitle = "Blossom milk & rose mist",
        isDark = false,
        bg = Color(0xFFFFF4F7),
        surface = Color(0xFFFCE8EE),
        surface2 = Color(0xFFF7DAE3),
        ink = Color(0xFF38202A),
        inkMuted = Color(0xFF7A5665),
        accent = Color(0xFFD47696),
        accent2 = Color(0xFFF4BACD),
        onAccent = Color(0xFFFFFFFF),
        overlay = DecorativeOverlay.SPARKLES
    )

    val BlueberryFrost = OrngThemePalette(
        id = "blueberry_frost",
        name = "Blueberry Frost",
        subtitle = "Cool berry sorbet",
        isDark = false,
        bg = Color(0xFFF1F5FF),
        surface = Color(0xFFE4ECFC),
        surface2 = Color(0xFFD6E2FA),
        ink = Color(0xFF1D2742),
        inkMuted = Color(0xFF546388),
        accent = Color(0xFF5F83D4),
        accent2 = Color(0xFFB5CAF7),
        onAccent = Color(0xFFFFFFFF)
    )

    val ButtercreamVanilla = OrngThemePalette(
        id = "buttercream_vanilla",
        name = "Buttercream Vanilla",
        subtitle = "Warm ivory & custard",
        isDark = false,
        bg = Color(0xFFFFFBF0),
        surface = Color(0xFFFAF2DC),
        surface2 = Color(0xFFF3E8C8),
        ink = Color(0xFF352C1B),
        inkMuted = Color(0xFF73654B),
        accent = Color(0xFFC59B43),
        accent2 = Color(0xFFEDD699),
        onAccent = Color(0xFFFFFFFF)
    )

    val MintMilk = OrngThemePalette(
        id = "mint_milk",
        name = "Mint Milk",
        subtitle = "Chilled mint gelato",
        isDark = false,
        bg = Color(0xFFF0FAF7),
        surface = Color(0xFFE1F4EE),
        surface2 = Color(0xFFD0ECE4),
        ink = Color(0xFF1B302B),
        inkMuted = Color(0xFF506E67),
        accent = Color(0xFF4CA893),
        accent2 = Color(0xFFA7DFD2),
        onAccent = Color(0xFFFFFFFF)
    )

    val PeriwinkleMist = OrngThemePalette(
        id = "periwinkle_mist",
        name = "Periwinkle Mist",
        subtitle = "Dreamy dusk violet-blue",
        isDark = false,
        bg = Color(0xFFF2F3FF),
        surface = Color(0xFFE6E8FC),
        surface2 = Color(0xFFD8DCF9),
        ink = Color(0xFF212445),
        inkMuted = Color(0xFF5D6188),
        accent = Color(0xFF727BD8),
        accent2 = Color(0xFFC0C5F8),
        onAccent = Color(0xFFFFFFFF)
    )

    val CottonCandySky = OrngThemePalette(
        id = "cotton_candy_sky",
        name = "Cotton Candy Sky",
        subtitle = "Pastel blue & pink horizon",
        isDark = false,
        bg = Color(0xFFF3F8FF),
        surface = Color(0xFFEAF2FE),
        surface2 = Color(0xFFFBEAF3),
        ink = Color(0xFF232B3E),
        inkMuted = Color(0xFF5F6880),
        accent = Color(0xFF6DA6E6),
        accent2 = Color(0xFFF1A9CD),
        onAccent = Color(0xFFFFFFFF)
    )

    val RoseQuartz = OrngThemePalette(
        id = "rose_quartz",
        name = "Rose Quartz",
        subtitle = "Crystal blush mineral",
        isDark = false,
        bg = Color(0xFFFDF4F5),
        surface = Color(0xFFF6E7EA),
        surface2 = Color(0xFFEDD8DC),
        ink = Color(0xFF362226),
        inkMuted = Color(0xFF75575D),
        accent = Color(0xFFC47989),
        accent2 = Color(0xFFE8BBC5),
        onAccent = Color(0xFFFFFFFF)
    )

    val TaroMilk = OrngThemePalette(
        id = "taro_milk",
        name = "Taro Milk Tea",
        subtitle = "Creamy taro & pearl boba",
        isDark = false,
        bg = Color(0xFFF7F2FA),
        surface = Color(0xFFEDE2F5),
        surface2 = Color(0xFFE2D3EE),
        ink = Color(0xFF2E2238),
        inkMuted = Color(0xFF6A5879),
        accent = Color(0xFF9874BD),
        accent2 = Color(0xFFD8BFEE),
        onAccent = Color(0xFFFFFFFF)
    )

    val BerryYogurt = OrngThemePalette(
        id = "berry_yogurt",
        name = "Berry Yogurt",
        subtitle = "Whipped strawberry cream",
        isDark = false,
        bg = Color(0xFFFFF3F7),
        surface = Color(0xFFFCE5EE),
        surface2 = Color(0xFFF7D5E2),
        ink = Color(0xFF391F2B),
        inkMuted = Color(0xFF7B5467),
        accent = Color(0xFFD66A94),
        accent2 = Color(0xFFF6B5CE),
        onAccent = Color(0xFFFFFFFF)
    )

    val MilkTeaCream = OrngThemePalette(
        id = "milk_tea_cream",
        name = "Milk Tea Cream",
        subtitle = "Roasted oolong & oat foam",
        isDark = false,
        bg = Color(0xFFFBF7F1),
        surface = Color(0xFFF3EBE0),
        surface2 = Color(0xFFE9DDCE),
        ink = Color(0xFF312820),
        inkMuted = Color(0xFF6F6154),
        accent = Color(0xFFA78260),
        accent2 = Color(0xFFDDC5AE),
        onAccent = Color(0xFFFFFFFF)
    )

    val PastelPeach = OrngThemePalette(
        id = "pastel_peach",
        name = "Pastel Peach",
        subtitle = "Soft peach sorbet (optional)",
        isDark = false,
        bg = Color(0xFFFFF5EE),
        surface = Color(0xFFFDEAE0),
        surface2 = Color(0xFFFADCCF),
        ink = Color(0xFF3A241A),
        inkMuted = Color(0xFF7B5A4C),
        accent = Color(0xFFE4845C),
        accent2 = Color(0xFFF7C0A8),
        onAccent = Color(0xFFFFFFFF)
    )

    val ApricotCream = OrngThemePalette(
        id = "apricot_cream",
        name = "Apricot Cream",
        subtitle = "Silky apricot yogurt (optional)",
        isDark = false,
        bg = Color(0xFFFFF7EF),
        surface = Color(0xFFFCEDE0),
        surface2 = Color(0xFFF8E0CC),
        ink = Color(0xFF3A2818),
        inkMuted = Color(0xFF7A614A),
        accent = Color(0xFFDF924D),
        accent2 = Color(0xFFF4C99F),
        onAccent = Color(0xFFFFFFFF),
        unlockCost = 0
    )

    val WarmTangerine = OrngThemePalette(
        id = "warm_tangerine",
        name = "Warm Tangerine",
        subtitle = "Sunlit citrus edition",
        isDark = false,
        bg = Color(0xFFFFF4EC),
        surface = Color(0xFFFEE5D4),
        surface2 = Color(0xFFFCD6BC),
        ink = Color(0xFF3D2112),
        inkMuted = Color(0xFF7D533E),
        accent = Color(0xFFE87338),
        accent2 = Color(0xFFFBB38E),
        onAccent = Color(0xFFFFFFFF),
        unlockCost = 0
    )

    val LilacDusk = OrngThemePalette(
        id = "lilac_dusk",
        name = "Lilac Dusk",
        subtitle = "Evening violet haze",
        isDark = false,
        bg = Color(0xFFF5F1FA),
        surface = Color(0xFFEBE2F5),
        surface2 = Color(0xFFDFD1EE),
        ink = Color(0xFF2B1F3A),
        inkMuted = Color(0xFF69577D),
        accent = Color(0xFF9B6EC6),
        accent2 = Color(0xFFD6B9F0),
        onAccent = Color(0xFFFFFFFF),
        unlockCost = 0
    )

    val SeafoamLatte = OrngThemePalette(
        id = "seafoam_latte",
        name = "Seafoam Latte",
        subtitle = "Coastal oat milk",
        isDark = false,
        bg = Color(0xFFF2F8F6),
        surface = Color(0xFFE5EFEA),
        surface2 = Color(0xFFD7E5DF),
        ink = Color(0xFF202D2A),
        inkMuted = Color(0xFF566B66),
        accent = Color(0xFF59988C),
        accent2 = Color(0xFFB3D6CE),
        onAccent = Color(0xFFFFFFFF)
    )

    val MonochromeEditorial = OrngThemePalette(
        id = "monochrome_editorial",
        name = "Monochrome Editorial",
        subtitle = "Gallery white & charcoal ink",
        isDark = false,
        bg = Color(0xFFFAFAFA),
        surface = Color(0xFFF1F1F1),
        surface2 = Color(0xFFE5E5E5),
        ink = Color(0xFF161616),
        inkMuted = Color(0xFF5A5A5A),
        accent = Color(0xFF262626),
        accent2 = Color(0xFFB8B8B8),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF161616).copy(alpha = 0.25f),
        cornerRadiusDp = 8f,
        borderStyle = BorderStyle.GLASS_HAIRLINE
    )

    val PastelDark = OrngThemePalette(
        id = "pastel_dark",
        name = "Pastel Dark",
        subtitle = "Deep plum-slate with lavender glow",
        isDark = true,
        bg = Color(0xFF171422),
        surface = Color(0xFF211C31),
        surface2 = Color(0xFF2C2540),
        ink = Color(0xFFF3EEFF),
        inkMuted = Color(0xFFB5A9D1),
        accent = Color(0xFFC3A8F9),
        accent2 = Color(0xFFF4B6D3),
        onAccent = Color(0xFF1C162B),
        borderColor = Color(0xFFC3A8F9).copy(alpha = 0.24f)
    )

    val MochaLatteDark = OrngThemePalette(
        id = "mocha_latte_dark",
        name = "Midnight Cocoa",
        subtitle = "Warm dark espresso & buttercream",
        isDark = true,
        bg = Color(0xFF1A1514),
        surface = Color(0xFF251E1C),
        surface2 = Color(0xFF322926),
        ink = Color(0xFFF9EFE8),
        inkMuted = Color(0xFFC6B3A7),
        accent = Color(0xFFE9BA96),
        accent2 = Color(0xFFB5D69D),
        onAccent = Color(0xFF211915),
        borderColor = Color(0xFFE9BA96).copy(alpha = 0.25f)
    )

    val BrodishCreamPoster = OrngThemePalette(
        id = "brodish_cream_poster",
        name = "Brodish Cream Poster",
        subtitle = "Warm editorial cream paper, fiery tangerine & cobalt pill accents",
        isDark = false,
        bg = Color(0xFFFFF2DF),
        surface = Color(0xFFFFFFFF),
        surface2 = Color(0xFFFFE5C2),
        ink = Color(0xFF131F1A),
        inkMuted = Color(0xFF47534E),
        accent = Color(0xFFFF5E3A),
        accent2 = Color(0xFFFFA733),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF131F1A),
        cornerRadiusDp = 18f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.GRID_PAPER,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFFFFD84D),
        chromeStyle = ChromeStyle.NEOBRUTAL_CANDY
    )

    val BrainOrelyGrid = OrngThemePalette(
        id = "brain_orely_grid",
        name = "Notebook Lime Grid",
        subtitle = "Graph-paper studio cream, acid lime highlighter & electric violet",
        isDark = false,
        bg = Color(0xFFFAF7F0),
        surface = Color(0xFFFFFFFF),
        surface2 = Color(0xFFF0EBFF),
        ink = Color(0xFF111111),
        inkMuted = Color(0xFF4A4754),
        accent = Color(0xFF5E35FF),
        accent2 = Color(0xFFD9F73B),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF111111),
        cornerRadiusDp = 18f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.GRID_PAPER,
        shadowOffsetDp = 4.5f,
        cardHighlight = Color(0xFFD9F73B),
        chromeStyle = ChromeStyle.NEOBRUTAL_CANDY
    )

    val SplitPinkBrutal = OrngThemePalette(
        id = "split_pink_brutal",
        name = "Hot Pink Editorial",
        subtitle = "Electric bubblegum pink, stark white, canary yellow & cobalt",
        isDark = false,
        bg = Color(0xFFFF85E3),
        surface = Color(0xFFFFFFFF),
        surface2 = Color(0xFFFFF066),
        ink = Color(0xFF0E0E0E),
        inkMuted = Color(0xFF3E3544),
        accent = Color(0xFF2B2BFF),
        accent2 = Color(0xFFFFF066),
        onAccent = Color(0xFFFFFFFF),
        borderColor = Color(0xFF0E0E0E),
        cornerRadiusDp = 18f,
        borderStyle = BorderStyle.CRISP_INK,
        overlay = DecorativeOverlay.DOT_MATRIX,
        shadowOffsetDp = 5f,
        cardHighlight = Color(0xFFFFF066),
        chromeStyle = ChromeStyle.NEOBRUTAL_CANDY
    )

    val allBuiltIn: List<OrngThemePalette> = listOf(
        PaperGrid,
        IndustrialConcrete,
        ElectricNeon,
        BrainOrelyGrid,
        BrodishCreamPoster,
        AcidLimeBrutal,
        BrutalismFest,
        SplitPinkBrutal,
        ApricotAnalyticsBrutal,
        MoonDropCreamBrutal,
        NewsprintZineBrutal,
        StructureCobaltBrutal,
        DarkElementsBrutal,
        Y2kPopupWindow,
        SectorTechBrutal,
        BubblegumComicZine,
        StudentGridDesk,
        LavenderLimeBrutal,
        DinerAlienFries,
        HandDrawnBrutalWindows,
        PowerampDarkPro,
        AppleLiquidGlass,
        AppleIosLightFrost,
        CandyBlockBlast,
        GameDmgLime,
        FamicomPopCream,
        SnesBerryLavender,
        CyberArcadeNeon,
        BurgerFriesBrutal,
        LilacCreamNeobrutal,
        WorlyMascotViolet,
        PlushieBowCoverflow,
        EditorialSoftBento,
        MidnightEditorialLime,
        VinylEspressoDesk,
        LavenderStationery,
        LavenderMilk,
        StationeryGrid,
        CloudWhitePeriwinkle,
        MatchaCream,
        SageNotebook,
        SakuraCloud,
        BlueberryFrost,
        ButtercreamVanilla,
        MintMilk,
        PeriwinkleMist,
        CottonCandySky,
        RoseQuartz,
        TaroMilk,
        BerryYogurt,
        MilkTeaCream,
        PastelPeach,
        ApricotCream,
        WarmTangerine,
        LilacDusk,
        SeafoamLatte,
        MonochromeEditorial,
        PastelDark,
        MochaLatteDark
    )

    fun byId(id: String): OrngThemePalette = allBuiltIn.firstOrNull { it.id == id } ?: PaperGrid
}

object AlbumArtPastelExtractor {
    fun extractPastelTheme(bitmap: Bitmap?, baseTheme: OrngThemePalette): OrngThemePalette {
        if (bitmap == null) return baseTheme
        val stepX = max(1, bitmap.width / 16)
        val stepY = max(1, bitmap.height / 16)
        val buckets = mutableMapOf<Int, MutableList<Int>>()
        for (x in 0 until bitmap.width step stepX) {
            for (y in 0 until bitmap.height step stepY) {
                val pixel = bitmap.getPixel(x, y)
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                val key = ((r / 32) shl 10) or ((g / 32) shl 5) or (b / 32)
                buckets.getOrPut(key) { mutableListOf() }.add(pixel)
            }
        }
        val topBuckets = buckets.values.sortedByDescending { it.size }.take(2)
        if (topBuckets.isEmpty()) return baseTheme

        val dominant1 = averageColor(topBuckets[0])
        val dominant2 = if (topBuckets.size > 1) averageColor(topBuckets[1]) else dominant1

        return if (baseTheme.isDark) {
            val accent = pastelizeForDark(dominant1)
            val accent2 = pastelizeForDark(dominant2)
            baseTheme.copy(
                id = "art_tint_dark",
                name = "Album Art Tint",
                accent = accent,
                accent2 = accent2,
                borderColor = accent.copy(alpha = 0.28f)
            )
        } else {
            val bg = pastelizeBackground(dominant1)
            val surface = lerpColor(bg, Color.White, 0.24f)
            val surface2 = lerpColor(bg, dominant1.toComposeColor(), 0.14f)
            val accent = clampForAaOnLight(dominant1)
            val accent2 = pastelizeAccent2(dominant2)
            baseTheme.copy(
                id = "art_tint_light",
                name = "Album Art Tint",
                bg = bg,
                surface = surface,
                surface2 = surface2,
                accent = accent,
                accent2 = accent2,
                onAccent = if (accent.luminance() > 0.55f) Color(0xFF1E1B26) else Color.White,
                borderColor = if (baseTheme.borderStyle == BorderStyle.CRISP_INK) baseTheme.ink.copy(alpha = 0.72f) else accent.copy(alpha = 0.24f)
            )
        }
    }

    private fun averageColor(pixels: List<Int>): Int {
        var r = 0L
        var g = 0L
        var b = 0L
        pixels.forEach {
            r += (it shr 16) and 0xFF
            g += (it shr 8) and 0xFF
            b += it and 0xFF
        }
        val n = pixels.size.coerceAtLeast(1)
        return android.graphics.Color.rgb((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
    }

    private fun Int.toComposeColor() = Color(this)

    private fun pastelizeBackground(argb: Int): Color {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(argb, hsv)
        hsv[1] = min(hsv[1], 0.14f)
        hsv[2] = max(hsv[2], 0.96f)
        return Color(android.graphics.Color.HSVToColor(hsv))
    }

    private fun pastelizeAccent2(argb: Int): Color {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(argb, hsv)
        hsv[1] = hsv[1].coerceIn(0.22f, 0.42f)
        hsv[2] = hsv[2].coerceIn(0.84f, 0.95f)
        return Color(android.graphics.Color.HSVToColor(hsv))
    }

    private fun clampForAaOnLight(argb: Int): Color {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(argb, hsv)
        hsv[1] = hsv[1].coerceIn(0.35f, 0.65f)
        hsv[2] = hsv[2].coerceIn(0.42f, 0.66f)
        return Color(android.graphics.Color.HSVToColor(hsv))
    }

    private fun pastelizeForDark(argb: Int): Color {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(argb, hsv)
        hsv[1] = hsv[1].coerceIn(0.28f, 0.52f)
        hsv[2] = hsv[2].coerceIn(0.80f, 0.94f)
        return Color(android.graphics.Color.HSVToColor(hsv))
    }

    private fun lerpColor(a: Color, b: Color, t: Float): Color {
        val clamped = t.coerceIn(0f, 1f)
        return Color(
            red = a.red + (b.red - a.red) * clamped,
            green = a.green + (b.green - a.green) * clamped,
            blue = a.blue + (b.blue - a.blue) * clamped,
            alpha = 1f
        )
    }

    fun contrastRatio(fg: Color, bg: Color): Float {
        val l1 = fg.luminance() + 0.05f
        val l2 = bg.luminance() + 0.05f
        return max(l1, l2) / min(l1, l2)
    }

    fun ensureReadableInk(ink: Color, bg: Color): Color {
        if (contrastRatio(ink, bg) >= 4.5f) return ink
        val darkInk = Color(0xFF111118)
        val lightInk = Color(0xFFFDFBFF)
        return if (contrastRatio(darkInk, bg) >= contrastRatio(lightInk, bg)) darkInk else lightInk
    }

    fun ensureReadableMutedInk(muted: Color, vararg backgrounds: Color, fallbackInk: Color): Color {
        if (backgrounds.all { contrastRatio(muted, it) >= 4.3f }) return muted
        val softened = fallbackInk.copy(alpha = 0.80f)
        if (backgrounds.all { contrastRatio(fallbackInk, it) >= 4.5f }) return softened
        val darkMuted = Color(0xFF2B2938)
        val lightMuted = Color(0xFFD6DAE8)
        val darkMin = backgrounds.minOfOrNull { contrastRatio(darkMuted, it) } ?: 0f
        val lightMin = backgrounds.minOfOrNull { contrastRatio(lightMuted, it) } ?: 0f
        return if (darkMin >= lightMin) darkMuted else lightMuted
    }

    fun colorToHex(color: Color): String {
        val argb = color.toArgb()
        return String.format("#%06X", 0xFFFFFF and argb)
    }

    fun hexToColor(hex: String, fallback: Color): Color = runCatching {
        Color(android.graphics.Color.parseColor(if (hex.startsWith("#")) hex else "#$hex"))
    }.getOrDefault(fallback)
}
