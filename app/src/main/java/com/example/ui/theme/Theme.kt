package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Centralized Theme Manager tokens distributed via CompositionLocalProvider.
 * Drives every surface, border, offset ink shadow, chrome style, font family, and icon weight
 * consistently across the entire application.
 */
data class OrngThemeTokens(
    val palette: OrngThemePalette,
    val chromeStyle: ChromeStyle,
    val gridPaperEnabled: Boolean,
    val paperBackdropStyle: String,
    val stickersEnabled: Boolean,
    val fontPairing: FontPairing,
    val fontScale: Float,
    val displayFont: FontFamily,
    val bodyFont: FontFamily,
    val monoFont: FontFamily,
    val arcadeFont: FontFamily,
    val pixelDisplayFont: FontFamily,
    val retroLcdFont: FontFamily,
    val cardRadius: Dp,
    val borderWidth: Dp,
    val shadowOffset: Dp,
    val showMarqueeRibbon: Boolean,
    val showCurvedHeader: Boolean,
    val isEditorialBento: Boolean,
    val isIosGlass: Boolean,
    val isPowerampPro: Boolean,
    val isRetroWindow: Boolean,
    val folderPastels: List<Color>
)

private val lightFolderPastels = listOf(
    Color(0xFFD6F76D), // Acid Lime Pop
    Color(0xFFFF9BD2), // Candy Bubblegum Pink
    Color(0xFF9BF6FF), // Arcade Sky Cyan
    Color(0xFFFFD166), // Sunny Block Yellow
    Color(0xFFD6CCFF), // SNES Lavender
    Color(0xFFFF9F76)  // Candy Tangerine
)

private val darkFolderPastels = listOf(
    Color(0xFF5CF28B), // Poweramp Neon Mint
    Color(0xFFFF9482), // Pastel Window Coral
    Color(0xFFC5B4FF), // Retro Window Lavender
    Color(0xFF4DD0E1), // Cyan Pro
    Color(0xFFFFD166), // Gold Retro
    Color(0xFFFF6BA9)  // Neon Berry
)

val LocalOrngTokens = staticCompositionLocalOf {
    OrngThemeTokens(
        palette = OrngThemes.LavenderLimeBrutal,
        chromeStyle = ChromeStyle.NEOBRUTAL_CANDY,
        gridPaperEnabled = true,
        paperBackdropStyle = "SQUARES_CHECKER",
        stickersEnabled = true,
        fontPairing = FontPairing.ARCHIVO_INTER,
        fontScale = 1.0f,
        displayFont = OrngFonts.ArchivoBlackFamily,
        bodyFont = OrngFonts.InterFamily,
        monoFont = OrngFonts.JetBrainsMonoFamily,
        arcadeFont = OrngFonts.PressStart2PFamily,
        pixelDisplayFont = OrngFonts.PixelifySansFamily,
        retroLcdFont = OrngFonts.Vt323Family,
        cardRadius = 16.dp,
        borderWidth = 2.6.dp,
        shadowOffset = 5.dp,
        showMarqueeRibbon = true,
        showCurvedHeader = false,
        isEditorialBento = false,
        isIosGlass = false,
        isPowerampPro = false,
        isRetroWindow = false,
        folderPastels = lightFolderPastels
    )
}

@Composable
fun OrngTheme(
    palette: OrngThemePalette = OrngThemes.LavenderLimeBrutal,
    gridPaperOverride: Boolean? = null,
    stickersOverride: Boolean? = null,
    fontPairing: FontPairing = FontPairing.AUTO_THEME,
    autoThemeFont: Boolean = true,
    fontScale: Float = 1.0f,
    borderThicknessOverrideDp: Float? = null,
    shadowOffsetOverrideDp: Float? = null,
    customAccentHex: String? = null,
    chromeStyleOverrideId: String? = null,
    paperBackdropStyle: String = "SQUARES_CHECKER",
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val importedFontVersion by OrngFonts.importedFontVersion.collectAsState()
    val effectivePairing = remember(autoThemeFont, fontPairing, palette.id, palette.isDark) {
        if (autoThemeFont || fontPairing == FontPairing.AUTO_THEME) {
            OrngFonts.resolveAutoPairingForTheme(palette.id)
        } else {
            fontPairing
        }
    }
    val displayFont = remember(effectivePairing, importedFontVersion) { OrngFonts.loadDisplayFont(context, effectivePairing) }
    val bodyFont = remember(effectivePairing) { OrngFonts.bodyFontFor(effectivePairing) }
    val monoFont = remember(effectivePairing) { OrngFonts.monoFontFor(effectivePairing) }

    val effectiveChrome = remember(chromeStyleOverrideId, palette.chromeStyle) {
        chromeStyleOverrideId?.takeIf { it.isNotBlank() && it != "auto" }?.let { ChromeStyle.byId(it) }
            ?: palette.chromeStyle
    }

    val safePalette = remember(palette, customAccentHex, effectiveChrome) {
        val customAcc = customAccentHex?.takeIf { it.isNotBlank() }?.let {
            AlbumArtPastelExtractor.hexToColor(it, palette.accent)
        }
        val baseWithAcc = if (customAcc != null) {
            palette.copy(
                accent = customAcc,
                onAccent = AlbumArtPastelExtractor.ensureReadableInk(palette.onAccent, customAcc)
            )
        } else {
            val safeOnAcc = AlbumArtPastelExtractor.ensureReadableInk(palette.onAccent, palette.accent)
            palette.copy(onAccent = safeOnAcc)
        }
        val readableInkOnBg = AlbumArtPastelExtractor.ensureReadableInk(baseWithAcc.ink, baseWithAcc.bg)
        val readableInkOnSurf = AlbumArtPastelExtractor.ensureReadableInk(readableInkOnBg, baseWithAcc.surface)
        val readableInk = AlbumArtPastelExtractor.ensureReadableInk(readableInkOnSurf, baseWithAcc.surface2)
        // Guarantee muted secondary copy still clears >= 4.3:1 against bg, surface, AND surface2 (zero squinting!)
        val safeMuted = AlbumArtPastelExtractor.ensureReadableMutedInk(
            muted = baseWithAcc.inkMuted,
            backgrounds = listOf(baseWithAcc.bg, baseWithAcc.surface, baseWithAcc.surface2),
            fallbackInk = readableInk
        )
        val borderCol = when (effectiveChrome) {
            ChromeStyle.NEOBRUTAL_CANDY, ChromeStyle.NEOBRUTAL_WINDOW -> {
                if (baseWithAcc.id == "electric_neon" || baseWithAcc.id == "game_cyber_arcade") {
                    baseWithAcc.borderColor
                } else {
                    readableInk
                }
            }
            ChromeStyle.IOS_LIQUID_GLASS -> if (baseWithAcc.isDark) Color.White.copy(alpha = 0.24f) else readableInk.copy(alpha = 0.14f)
            ChromeStyle.POWERAMP_PRO -> Color.White.copy(alpha = 0.18f)
            ChromeStyle.EDITORIAL_BENTO -> readableInk.copy(alpha = 0.22f)
        }
        baseWithAcc.copy(
            ink = readableInk,
            inkMuted = safeMuted,
            borderColor = borderCol,
            chromeStyle = effectiveChrome
        )
    }

    val colorScheme = remember(safePalette) {
        if (safePalette.isDark) {
            darkColorScheme(
                primary = safePalette.accent,
                onPrimary = safePalette.onAccent,
                primaryContainer = safePalette.surface2,
                onPrimaryContainer = safePalette.ink,
                secondary = safePalette.accent2,
                onSecondary = safePalette.ink,
                secondaryContainer = safePalette.surface,
                onSecondaryContainer = safePalette.ink,
                background = safePalette.bg,
                onBackground = safePalette.ink,
                surface = safePalette.surface,
                onSurface = safePalette.ink,
                surfaceVariant = safePalette.surface2,
                onSurfaceVariant = safePalette.inkMuted,
                outline = safePalette.borderColor,
                error = safePalette.danger
            )
        } else {
            lightColorScheme(
                primary = safePalette.accent,
                onPrimary = safePalette.onAccent,
                primaryContainer = safePalette.surface2,
                onPrimaryContainer = safePalette.ink,
                secondary = safePalette.accent2,
                onSecondary = safePalette.ink,
                secondaryContainer = safePalette.surface,
                onSecondaryContainer = safePalette.ink,
                background = safePalette.bg,
                onBackground = safePalette.ink,
                surface = safePalette.surface,
                onSurface = safePalette.ink,
                surfaceVariant = safePalette.surface2,
                onSurfaceVariant = safePalette.inkMuted,
                outline = safePalette.borderColor,
                error = safePalette.danger
            )
        }
    }

    val effectiveGrid = gridPaperOverride ?: (safePalette.overlay == DecorativeOverlay.GRID_PAPER)
    val effectiveStickers = stickersOverride ?: (
        safePalette.overlay == DecorativeOverlay.STICKERS ||
            safePalette.overlay == DecorativeOverlay.GRID_PAPER ||
            safePalette.overlay == DecorativeOverlay.SPARKLES
        )

    val defaultBorderDp = if (safePalette.borderWidthDp > 0f && effectiveChrome != ChromeStyle.IOS_LIQUID_GLASS) {
        safePalette.borderWidthDp
    } else {
        when (effectiveChrome) {
            ChromeStyle.NEOBRUTAL_CANDY -> 2.6f
            ChromeStyle.NEOBRUTAL_WINDOW -> 2.4f
            ChromeStyle.IOS_LIQUID_GLASS -> 1.0f
            ChromeStyle.POWERAMP_PRO -> 1.0f
            ChromeStyle.EDITORIAL_BENTO -> 1.3f
        }
    }
    val defaultShadowDp = when (effectiveChrome) {
        ChromeStyle.NEOBRUTAL_CANDY -> safePalette.shadowOffsetDp.coerceAtLeast(4.5f)
        ChromeStyle.NEOBRUTAL_WINDOW -> safePalette.shadowOffsetDp.coerceAtLeast(4f)
        ChromeStyle.IOS_LIQUID_GLASS, ChromeStyle.POWERAMP_PRO -> 0f
        ChromeStyle.EDITORIAL_BENTO -> 0f
    }

    val resolvedBorder = (borderThicknessOverrideDp?.takeIf { it >= 0f } ?: defaultBorderDp).dp
    val resolvedShadow = (shadowOffsetOverrideDp?.takeIf { it >= 0f } ?: defaultShadowDp).dp
    val effectiveBackdropStyle = safePalette.defaultBackdropStyle ?: paperBackdropStyle

    val typography = remember(displayFont, bodyFont, fontScale, safePalette.fontWeightBoost) {
        buildOrngTypography(displayFont, bodyFont, fontScale, safePalette.fontWeightBoost)
    }

    val tokens = remember(
        safePalette,
        effectiveChrome,
        effectiveGrid,
        effectiveStickers,
        effectivePairing,
        displayFont,
        bodyFont,
        monoFont,
        fontScale,
        resolvedBorder,
        resolvedShadow,
        effectiveBackdropStyle
    ) {
        OrngThemeTokens(
            palette = safePalette,
            chromeStyle = effectiveChrome,
            gridPaperEnabled = effectiveGrid,
            paperBackdropStyle = effectiveBackdropStyle,
            stickersEnabled = effectiveStickers,
            fontPairing = effectivePairing,
            fontScale = fontScale,
            displayFont = displayFont,
            bodyFont = bodyFont,
            monoFont = monoFont,
            arcadeFont = OrngFonts.PressStart2PFamily,
            pixelDisplayFont = OrngFonts.PixelifySansFamily,
            retroLcdFont = OrngFonts.Vt323Family,
            cardRadius = if (effectiveChrome == ChromeStyle.IOS_LIQUID_GLASS) 24.dp else safePalette.cornerRadiusDp.dp,
            borderWidth = resolvedBorder,
            shadowOffset = resolvedShadow,
            showMarqueeRibbon = safePalette.showMarqueeRibbon,
            showCurvedHeader = safePalette.showCurvedHeader,
            isEditorialBento = effectiveChrome == ChromeStyle.EDITORIAL_BENTO,
            isIosGlass = effectiveChrome == ChromeStyle.IOS_LIQUID_GLASS,
            isPowerampPro = effectiveChrome == ChromeStyle.POWERAMP_PRO,
            isRetroWindow = effectiveChrome == ChromeStyle.NEOBRUTAL_WINDOW,
            folderPastels = if (safePalette.isDark) darkFolderPastels else lightFolderPastels
        )
    }

    CompositionLocalProvider(LocalOrngTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
    OrngTheme(content = content)
}
