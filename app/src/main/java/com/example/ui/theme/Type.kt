package com.example.ui.theme

import android.content.Context
import android.graphics.Typeface
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import java.io.File

enum class FontPairing(val id: String, val label: String, val subtitle: String) {
    AUTO_THEME("auto_theme", "Auto Theme Font", "Pairs Neo-Brutalist display type to active theme"),
    BRODISH_GROTESQUE("brodish_grotesque", "Brodish Grotesque", "High-contrast neo-brutal display + Space Grotesk"),
    BRUTALISME_TECH("brutalisme_tech", "Brutalisme Tech", "Square-cut geometric headline + Space Mono"),
    LEXEND_PUBLIC("lexend_public", "Lexend Mega + Public Sans", "Ultra-wide neo-brutalist headline & crisp UI"),
    ARCHIVO_INTER("archivo_inter", "Archivo Black + Public Sans", "Heavy poster impact & clean brutal body"),
    UNBOUNDED_PUBLIC("unbounded_public", "Unbounded + Public Sans", "Wide neo-brutal festival headline & sharp body"),
    BEBAS_PUBLIC("bebas_public", "Bebas Neue + Public Sans", "Tall condensed brutalist poster type"),
    SYNE_SPACE_MONO("syne_space_mono", "Syne + Space Mono", "Sculptural editorial & technical label mono"),
    RUBIK_MONO_SPACE("rubik_mono_space", "Rubik Mono + Space Mono", "Chunky comic-brutal display & tech mono"),
    BRICOLAGE_DM("bricolage_dm", "Bricolage + Space Grotesk", "Quirky modern grotesque for candy cards"),
    FREDOKA_INTER("fredoka_inter", "Fredoka Bold + Inter", "Legacy fallback"),
    OUTFIT_INTER("outfit_inter", "Outfit Bold + Inter", "Legacy fallback"),
    SYNE_INTER("syne_inter", "Syne + Inter", "Legacy fallback"),
    PLUS_JAKARTA_MONO("plus_jakarta_mono", "Plus Jakarta + Mono", "Legacy fallback"),
    PIXELIFY_PLAYFUL("pixelify_playful", "Pixelify Sans + DM", "Legacy fallback"),
    SILKSCREEN_RETRO("silkscreen_retro", "Silkscreen Pixel", "Legacy fallback"),
    PRESS_START_ARCADE("press_start_arcade", "Press Start 2P", "Legacy fallback"),
    VT323_CRT("vt323_crt", "VT323 Retro LCD", "Legacy fallback"),
    DM_SANS_MONO("dm_sans_mono", "DM Sans + JetBrains", "Legacy fallback"),
    TT_BLUESCREENS_INTER("tt_bluescreens_inter", "Imported TTF + Public Sans", "Custom user-imported display font");

    companion object {
        /** Curated Neo-Brutalist font pairings strictly matching the photo references (no clutter). */
        val neoBrutalCurated: List<FontPairing> = listOf(
            AUTO_THEME,
            BRODISH_GROTESQUE,
            BRUTALISME_TECH,
            LEXEND_PUBLIC,
            ARCHIVO_INTER,
            UNBOUNDED_PUBLIC,
            BEBAS_PUBLIC,
            SYNE_SPACE_MONO
        )
    }
}

object OrngFonts {
    val LexendMegaFamily: FontFamily = FontFamily(
        Font(R.font.lexend_mega, FontWeight.Normal),
        Font(R.font.lexend_mega, FontWeight.Bold),
        Font(R.font.lexend_mega, FontWeight.ExtraBold)
    )

    val UnboundedFamily: FontFamily = FontFamily(
        Font(R.font.unbounded, FontWeight.Normal),
        Font(R.font.unbounded, FontWeight.Bold),
        Font(R.font.unbounded, FontWeight.ExtraBold)
    )

    val BebasNeueFamily: FontFamily = FontFamily(
        Font(R.font.bebas_neue, FontWeight.Normal),
        Font(R.font.bebas_neue, FontWeight.Bold),
        Font(R.font.bebas_neue, FontWeight.ExtraBold)
    )

    val RubikMonoOneFamily: FontFamily = FontFamily(
        Font(R.font.rubik_mono_one, FontWeight.Normal),
        Font(R.font.rubik_mono_one, FontWeight.Bold),
        Font(R.font.rubik_mono_one, FontWeight.ExtraBold),
        Font(R.font.rubik_mono_one, FontWeight.Black)
    )

    val SpaceMonoFamily: FontFamily = FontFamily(
        Font(R.font.space_mono, FontWeight.Normal),
        Font(R.font.space_mono, FontWeight.Medium),
        Font(R.font.space_mono, FontWeight.SemiBold),
        Font(R.font.space_mono, FontWeight.Bold),
        Font(R.font.space_mono, FontWeight.ExtraBold),
        Font(R.font.space_mono, FontWeight.Black)
    )

    val ChakraPetchFamily: FontFamily = FontFamily(
        Font(R.font.chakra_petch, FontWeight.Normal),
        Font(R.font.chakra_petch, FontWeight.Medium),
        Font(R.font.chakra_petch, FontWeight.SemiBold),
        Font(R.font.chakra_petch, FontWeight.Bold),
        Font(R.font.chakra_petch, FontWeight.ExtraBold),
        Font(R.font.chakra_petch, FontWeight.Black)
    )

    val SpaceGroteskFamily: FontFamily = FontFamily(
        Font(R.font.space_grotesk, FontWeight.Normal),
        Font(R.font.space_grotesk, FontWeight.Medium),
        Font(R.font.space_grotesk, FontWeight.SemiBold),
        Font(R.font.space_grotesk, FontWeight.Bold),
        Font(R.font.space_grotesk, FontWeight.ExtraBold),
        Font(R.font.space_grotesk, FontWeight.Black)
    )

    val PublicSansFamily: FontFamily = FontFamily(
        Font(R.font.public_sans, FontWeight.Normal),
        Font(R.font.public_sans, FontWeight.Medium),
        Font(R.font.public_sans, FontWeight.SemiBold),
        Font(R.font.public_sans, FontWeight.Bold),
        Font(R.font.public_sans, FontWeight.ExtraBold),
        Font(R.font.public_sans, FontWeight.Black)
    )

    val ArchivoBlackFamily: FontFamily = FontFamily(
        Font(R.font.archivo_black, FontWeight.Normal),
        Font(R.font.archivo_black, FontWeight.Bold),
        Font(R.font.archivo_black, FontWeight.ExtraBold),
        Font(R.font.archivo_black, FontWeight.Black)
    )

    val FredokaFamily: FontFamily = FontFamily(
        Font(R.font.fredoka, FontWeight.Normal),
        Font(R.font.fredoka, FontWeight.Medium),
        Font(R.font.fredoka, FontWeight.SemiBold),
        Font(R.font.fredoka, FontWeight.Bold),
        Font(R.font.fredoka, FontWeight.ExtraBold)
    )

    val OutfitFamily: FontFamily = FontFamily(
        Font(R.font.outfit, FontWeight.Normal),
        Font(R.font.outfit, FontWeight.Medium),
        Font(R.font.outfit, FontWeight.SemiBold),
        Font(R.font.outfit, FontWeight.Bold),
        Font(R.font.outfit, FontWeight.ExtraBold)
    )

    val BricolageFamily: FontFamily = FontFamily(
        Font(R.font.bricolage_grotesque, FontWeight.Normal),
        Font(R.font.bricolage_grotesque, FontWeight.Medium),
        Font(R.font.bricolage_grotesque, FontWeight.SemiBold),
        Font(R.font.bricolage_grotesque, FontWeight.Bold),
        Font(R.font.bricolage_grotesque, FontWeight.ExtraBold)
    )

    val SyneFamily: FontFamily = FontFamily(
        Font(R.font.syne, FontWeight.Normal),
        Font(R.font.syne, FontWeight.Medium),
        Font(R.font.syne, FontWeight.SemiBold),
        Font(R.font.syne, FontWeight.Bold),
        Font(R.font.syne, FontWeight.ExtraBold)
    )

    val InterFamily: FontFamily = FontFamily(
        Font(R.font.inter, FontWeight.Normal),
        Font(R.font.inter, FontWeight.Medium),
        Font(R.font.inter, FontWeight.SemiBold),
        Font(R.font.inter, FontWeight.Bold),
        Font(R.font.inter, FontWeight.ExtraBold),
        Font(R.font.inter, FontWeight.Black)
    )

    val PlusJakartaFamily: FontFamily = FontFamily(
        Font(R.font.plus_jakarta_sans, FontWeight.Normal),
        Font(R.font.plus_jakarta_sans, FontWeight.Medium),
        Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
        Font(R.font.plus_jakarta_sans, FontWeight.Bold),
        Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold),
        Font(R.font.plus_jakarta_sans, FontWeight.Black)
    )

    val DmSansFamily: FontFamily = FontFamily(
        Font(R.font.dm_sans, FontWeight.Normal),
        Font(R.font.dm_sans, FontWeight.Medium),
        Font(R.font.dm_sans, FontWeight.SemiBold),
        Font(R.font.dm_sans, FontWeight.Bold),
        Font(R.font.dm_sans, FontWeight.ExtraBold),
        Font(R.font.dm_sans, FontWeight.Black)
    )

    val JetBrainsMonoFamily: FontFamily = FontFamily(
        Font(R.font.jetbrains_mono, FontWeight.Normal),
        Font(R.font.jetbrains_mono, FontWeight.Medium),
        Font(R.font.jetbrains_mono, FontWeight.SemiBold),
        Font(R.font.jetbrains_mono, FontWeight.Bold),
        Font(R.font.jetbrains_mono, FontWeight.ExtraBold),
        Font(R.font.jetbrains_mono, FontWeight.Black)
    )

    val SilkscreenFamily: FontFamily = FontFamily(
        Font(R.font.silkscreen, FontWeight.Normal),
        Font(R.font.silkscreen, FontWeight.Bold)
    )

    val PressStart2PFamily: FontFamily = FontFamily(
        Font(R.font.press_start_2p, FontWeight.Normal),
        Font(R.font.press_start_2p, FontWeight.Bold)
    )

    val PixelifySansFamily: FontFamily = FontFamily(
        Font(R.font.pixelify_sans, FontWeight.Normal),
        Font(R.font.pixelify_sans, FontWeight.Medium),
        Font(R.font.pixelify_sans, FontWeight.Bold)
    )

    val Vt323Family: FontFamily = FontFamily(
        Font(R.font.vt323, FontWeight.Normal)
    )

    val PaytoneOneFamily: FontFamily = FontFamily(
        Font(R.font.paytone_one, FontWeight.Normal),
        Font(R.font.paytone_one, FontWeight.Bold),
        Font(R.font.paytone_one, FontWeight.ExtraBold),
        Font(R.font.paytone_one, FontWeight.Black)
    )

    val DelaGothicOneFamily: FontFamily = FontFamily(
        Font(R.font.dela_gothic_one, FontWeight.Normal),
        Font(R.font.dela_gothic_one, FontWeight.Bold),
        Font(R.font.dela_gothic_one, FontWeight.ExtraBold),
        Font(R.font.dela_gothic_one, FontWeight.Black)
    )

    val BungeeFamily: FontFamily = FontFamily(
        Font(R.font.bungee, FontWeight.Normal),
        Font(R.font.bungee, FontWeight.Bold),
        Font(R.font.bungee, FontWeight.ExtraBold),
        Font(R.font.bungee, FontWeight.Black)
    )

    val BowlbyOneScFamily: FontFamily = FontFamily(
        Font(R.font.bowlby_one_sc, FontWeight.Normal),
        Font(R.font.bowlby_one_sc, FontWeight.Bold),
        Font(R.font.bowlby_one_sc, FontWeight.ExtraBold),
        Font(R.font.bowlby_one_sc, FontWeight.Black)
    )

    val AntonFamily: FontFamily = FontFamily(
        Font(R.font.anton, FontWeight.Normal),
        Font(R.font.anton, FontWeight.Bold),
        Font(R.font.anton, FontWeight.ExtraBold),
        Font(R.font.anton, FontWeight.Black)
    )

    val RighteousFamily: FontFamily = FontFamily(
        Font(R.font.righteous, FontWeight.Normal),
        Font(R.font.righteous, FontWeight.Bold),
        Font(R.font.righteous, FontWeight.ExtraBold),
        Font(R.font.righteous, FontWeight.Black)
    )

    val TitanOneFamily: FontFamily = FontFamily(
        Font(R.font.titan_one, FontWeight.Normal),
        Font(R.font.titan_one, FontWeight.Bold),
        Font(R.font.titan_one, FontWeight.ExtraBold),
        Font(R.font.titan_one, FontWeight.Black)
    )

    @Volatile
    private var cachedImportedTt: FontFamily? = null

    private val _importedFontVersion = kotlinx.coroutines.flow.MutableStateFlow(0)
    val importedFontVersion: kotlinx.coroutines.flow.StateFlow<Int> = _importedFontVersion

    fun pairingById(id: String): FontPairing =
        FontPairing.entries.firstOrNull { it.id == id } ?: FontPairing.AUTO_THEME

    fun resolveAutoPairingForTheme(themeId: String): FontPairing = when (themeId) {
        "paper_grid", "brodish_cream_poster", "brain_orely_grid", "student_grid_desk",
        "lilac_cream_neobrutal", "moon_drop_cream_brutal" ->
            FontPairing.BRODISH_GROTESQUE
        "industrial_concrete", "structure_cobalt_brutal", "diner_alien_fries",
        "poweramp_dark_pro", "apple_liquid_glass" ->
            FontPairing.ARCHIVO_INTER
        "electric_neon", "sector_tech_brutal", "dark_elements_brutal", "handdrawn_brutal_windows",
        "game_cyber_arcade" ->
            FontPairing.BRUTALISME_TECH
        "acid_lime_brutal", "bubblegum_comic_zine", "apricot_analytics_brutal", "split_pink_brutal",
        "midnight_editorial_lime" ->
            FontPairing.UNBOUNDED_PUBLIC
        "brutalism_fest", "newsprint_zine_brutal", "vinyl_espresso_desk", "mocha_latte_dark" ->
            FontPairing.BEBAS_PUBLIC
        "lavender_lime_brutal", "y2k_popup_window", "pastel_dark" ->
            FontPairing.SYNE_SPACE_MONO
        else -> FontPairing.BRODISH_GROTESQUE
    }

    fun invalidateImportedFontCache() {
        cachedImportedTt = null
        _importedFontVersion.value = _importedFontVersion.value + 1
    }

    fun hasImportedTtFont(context: Context): Boolean {
        val f = File(context.filesDir, "fonts/tt_bluescreens.ttf")
        return f.exists() && f.length() > 1024L
    }

    fun loadDisplayFont(context: Context, pairing: FontPairing): FontFamily {
        val effective = if (pairing == FontPairing.AUTO_THEME) FontPairing.BRODISH_GROTESQUE else pairing
        if (effective == FontPairing.TT_BLUESCREENS_INTER) {
            cachedImportedTt?.let { return it }
            val importedFile = File(context.filesDir, "fonts/tt_bluescreens.ttf")
            if (importedFile.exists() && importedFile.length() > 1024L) {
                val tf = runCatching { Typeface.createFromFile(importedFile) }.getOrNull()
                if (tf != null) {
                    val fam = FontFamily(tf)
                    cachedImportedTt = fam
                    return fam
                }
            }
            return PaytoneOneFamily
        }
        return when (effective) {
            FontPairing.AUTO_THEME -> PaytoneOneFamily
            FontPairing.BRODISH_GROTESQUE -> PaytoneOneFamily
            FontPairing.BRUTALISME_TECH -> BungeeFamily
            FontPairing.LEXEND_PUBLIC -> DelaGothicOneFamily
            FontPairing.UNBOUNDED_PUBLIC -> BowlbyOneScFamily
            FontPairing.BEBAS_PUBLIC -> AntonFamily
            FontPairing.RUBIK_MONO_SPACE -> RubikMonoOneFamily
            FontPairing.SYNE_SPACE_MONO -> RighteousFamily
            FontPairing.ARCHIVO_INTER -> ArchivoBlackFamily
            FontPairing.FREDOKA_INTER -> TitanOneFamily
            FontPairing.OUTFIT_INTER -> PaytoneOneFamily
            FontPairing.BRICOLAGE_DM -> PaytoneOneFamily
            FontPairing.SYNE_INTER -> RighteousFamily
            FontPairing.PLUS_JAKARTA_MONO -> ArchivoBlackFamily
            FontPairing.SILKSCREEN_RETRO -> SilkscreenFamily
            FontPairing.PRESS_START_ARCADE -> PressStart2PFamily
            FontPairing.PIXELIFY_PLAYFUL -> PixelifySansFamily
            FontPairing.VT323_CRT -> Vt323Family
            FontPairing.DM_SANS_MONO -> ArchivoBlackFamily
            FontPairing.TT_BLUESCREENS_INTER -> PaytoneOneFamily
        }
    }

    fun bodyFontFor(pairing: FontPairing): FontFamily = when (pairing) {
        FontPairing.BRODISH_GROTESQUE -> SpaceGroteskFamily
        FontPairing.BRUTALISME_TECH -> ChakraPetchFamily
        FontPairing.LEXEND_PUBLIC -> OutfitFamily
        FontPairing.UNBOUNDED_PUBLIC -> PlusJakartaFamily
        FontPairing.BEBAS_PUBLIC -> DmSansFamily
        FontPairing.ARCHIVO_INTER, FontPairing.TT_BLUESCREENS_INTER -> InterFamily
        FontPairing.SYNE_SPACE_MONO -> SyneFamily
        FontPairing.RUBIK_MONO_SPACE -> SpaceMonoFamily
        FontPairing.BRICOLAGE_DM -> BricolageFamily
        FontPairing.PLUS_JAKARTA_MONO -> PlusJakartaFamily
        else -> PublicSansFamily
    }

    fun monoFontFor(pairing: FontPairing): FontFamily = when (pairing) {
        FontPairing.VT323_CRT -> Vt323Family
        FontPairing.PRESS_START_ARCADE, FontPairing.SILKSCREEN_RETRO -> SilkscreenFamily
        FontPairing.BRUTALISME_TECH -> ChakraPetchFamily
        FontPairing.ARCHIVO_INTER, FontPairing.BEBAS_PUBLIC, FontPairing.TT_BLUESCREENS_INTER -> JetBrainsMonoFamily
        FontPairing.LEXEND_PUBLIC, FontPairing.UNBOUNDED_PUBLIC -> SpaceGroteskFamily
        FontPairing.SYNE_SPACE_MONO -> SpaceMonoFamily
        FontPairing.BRODISH_GROTESQUE -> JetBrainsMonoFamily
        else -> SpaceMonoFamily
    }
}

fun buildOrngTypography(
    displayFont: FontFamily,
    bodyFont: FontFamily,
    scale: Float = 1.0f,
    heavyWeightBoost: Boolean = false
): Typography {
    val s = scale.coerceIn(0.85f, 1.35f)
    val bodyW = if (heavyWeightBoost) FontWeight.Bold else FontWeight.SemiBold
    val bodyMedW = if (heavyWeightBoost) FontWeight.SemiBold else FontWeight.Medium
    val labelW = if (heavyWeightBoost) FontWeight.ExtraBold else FontWeight.Bold
    return Typography(
        displayLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Black,
            fontSize = (32 * s).sp,
            lineHeight = (36 * s).sp,
            letterSpacing = (-0.4).sp
        ),
        displayMedium = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Black,
            fontSize = (28 * s).sp,
            lineHeight = (32 * s).sp,
            letterSpacing = (-0.3).sp
        ),
        displaySmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Black,
            fontSize = (24 * s).sp,
            lineHeight = (28 * s).sp,
            letterSpacing = (-0.2).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Black,
            fontSize = (26 * s).sp,
            lineHeight = (30 * s).sp,
            letterSpacing = (-0.25).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Black,
            fontSize = (23 * s).sp,
            lineHeight = (27 * s).sp,
            letterSpacing = (-0.2).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (20 * s).sp,
            lineHeight = (24 * s).sp
        ),
        titleLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Black,
            fontSize = (19 * s).sp,
            lineHeight = (24 * s).sp
        ),
        titleMedium = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (16 * s).sp,
            lineHeight = (21 * s).sp
        ),
        titleSmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = (14.5f * s).sp,
            lineHeight = (19 * s).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = bodyW,
            fontSize = (15 * s).sp,
            lineHeight = (21 * s).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = bodyMedW,
            fontSize = (14 * s).sp,
            lineHeight = (19.5f * s).sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = bodyMedW,
            fontSize = (12.5f * s).sp,
            lineHeight = (17 * s).sp
        ),
        labelLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Black,
            fontSize = (13.5f * s).sp,
            lineHeight = (17.5f * s).sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = labelW,
            fontSize = (12f * s).sp,
            lineHeight = (15.5f * s).sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = labelW,
            fontSize = (11f * s).sp,
            lineHeight = (14.5f * s).sp
        )
    )
}
