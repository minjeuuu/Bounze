package com.example

import com.example.orng.audio.AudioTelemetry
import com.example.orng.companion.CompanionMoodState
import com.example.orng.companion.CompanionStateManager
import com.example.orng.companion.DuolingoCartoonScene
import com.example.orng.data.NowPlayingSkin
import com.example.orng.data.OrngSettingsState
import com.example.orng.data.SeekbarStyle
import com.example.orng.lyrics.LrcParser
import com.example.orng.ui.applyBlockBlastPlacement
import com.example.orng.ui.blockBlastCatalog
import com.example.orng.ui.canPlaceBlockBlast
import com.example.orng.ui.clearTetrisFullRows
import com.example.orng.ui.rotateTetrisCells
import com.example.orng.visualizer.VisualizerConfig
import com.example.orng.visualizer.VisualizerRegistry
import com.example.ui.theme.FontPairing
import com.example.ui.theme.OrngFonts
import com.example.ui.theme.OrngThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun defaultThemeAutoFontAndAvailableThemesAreValid() {
        val defaults = OrngSettingsState()
        assertEquals("brain_orely_grid", defaults.activeThemeId)
        assertEquals("GRAPH_GRID", defaults.paperBackdropStyle)
        assertEquals("auto_theme", defaults.fontPairingId)
        assertTrue(defaults.autoThemeFont)
        assertFalse(defaults.autoScanOnLaunch)
        assertEquals(SeekbarStyle.POWERAMP_WAVE.id, defaults.seekbarStyleId)

        assertTrue(FontPairing.neoBrutalCurated.size >= 7)
        assertTrue(FontPairing.neoBrutalCurated.contains(FontPairing.BRODISH_GROTESQUE))
        assertTrue(FontPairing.neoBrutalCurated.contains(FontPairing.BRUTALISME_TECH))
        assertEquals(FontPairing.BRODISH_GROTESQUE, OrngFonts.resolveAutoPairingForTheme("brain_orely_grid"))
        assertEquals(FontPairing.BRODISH_GROTESQUE, OrngFonts.resolveAutoPairingForTheme("brodish_cream_poster"))
        assertEquals(FontPairing.BRUTALISME_TECH, OrngFonts.resolveAutoPairingForTheme("sector_tech_brutal"))
        assertEquals(FontPairing.LEXEND_PUBLIC, OrngFonts.resolveAutoPairingForTheme("acid_lime_brutal"))
        assertEquals(FontPairing.UNBOUNDED_PUBLIC, OrngFonts.resolveAutoPairingForTheme("brutalism_fest"))
        assertEquals(FontPairing.BEBAS_PUBLIC, OrngFonts.resolveAutoPairingForTheme("structure_cobalt_brutal"))
        assertEquals(FontPairing.ARCHIVO_INTER, OrngFonts.resolveAutoPairingForTheme("lavender_lime_brutal"))

        assertFalse(defaults.walkthroughCompleted)
        assertEquals("brain_orely_grid", OrngThemes.byId("unknown_fallback").id)
        assertEquals("Apple Liquid Glass", OrngThemes.byId("apple_liquid_glass").name)
        assertTrue(OrngThemes.allBuiltIn.size >= 42)
        listOf(
            "brain_orely_grid",
            "brodish_cream_poster",
            "split_pink_brutal",
            "handdrawn_brutal_windows",
            "diner_alien_fries",
            "poweramp_dark_pro",
            "apple_ios_light_frost",
            "game_dmg_lime",
            "game_block_blast",
            "game_famicom_pop",
            "game_snes_lavender",
            "game_cyber_arcade",
            "game_burger_brutal"
        ).forEach { themeId ->
            assertTrue("Missing theme: $themeId", OrngThemes.allBuiltIn.any { it.id == themeId })
        }
        assertEquals(4, DuolingoCartoonScene.entries.size)
        assertTrue(NowPlayingSkin.entries.any { it == NowPlayingSkin.APPLE_GLASS })
        assertTrue(NowPlayingSkin.entries.any { it == NowPlayingSkin.POWERAMP_PRO })
        assertEquals(3, SeekbarStyle.entries.size)
        assertEquals(7, com.example.orng.lyrics.LyricsProvider.entries.size)
    }

    @Test
    fun companionStateManagerReactsToPlaybackScrubbingAndCheer() {
        val manager = CompanionStateManager()
        assertEquals(CompanionMoodState.SLEEPING, manager.snapshot.value.moodState)

        manager.onContextChanged(
            isPlaying = true,
            telemetry = AudioTelemetry(overallEnergy = 0.7f, beatPulse = 0.72f),
            bpm = 128,
            moodBadge = "Hype",
            isLyricsMode = false,
            isStudying = false,
            nowMs = 1000L
        )
        assertEquals(CompanionMoodState.VIBE_BOUNCE, manager.snapshot.value.moodState)

        manager.onScrubbingChanged(true, nowMs = 1200L)
        assertEquals(CompanionMoodState.SCRUBBING, manager.snapshot.value.moodState)

        manager.onScrubbingChanged(false, nowMs = 1300L)
        manager.onCheer(caption = "Combo!", durationMs = 2000L, nowMs = 1400L)
        assertEquals(CompanionMoodState.CHEERING, manager.snapshot.value.moodState)
    }

    @Test
    fun blockBlastAndTetrisHelpersBehaveCorrectly() {
        val emptyBoard = List(8) { List(8) { 0 } }
        val line4 = blockBlastCatalog.first { it.id == "line_4h" }
        assertTrue(canPlaceBlockBlast(emptyBoard, line4, 0, 0))
        assertFalse(canPlaceBlockBlast(emptyBoard, line4, 0, 6))

        // Fill row 0 with two 4-wide bars to trigger 1 row clear
        val (afterFirst, clearedFirst) = applyBlockBlastPlacement(emptyBoard, line4, 0, 0)
        assertEquals(0, clearedFirst)
        val (afterSecond, clearedSecond) = applyBlockBlastPlacement(afterFirst, line4, 0, 4)
        assertEquals(1, clearedSecond)
        assertTrue(afterSecond[0].all { it == 0 })

        // Rotate a vertical 3-piece to horizontal
        val rotated = rotateTetrisCells(listOf(0 to 0, 1 to 0, 2 to 0))
        assertEquals(1, rotated.maxOf { it.first } - rotated.minOf { it.first } + 1)
        assertEquals(3, rotated.maxOf { it.second } - rotated.minOf { it.second } + 1)

        val tetrisBoard = listOf(
            listOf(0, 0, 0, 0),
            listOf(1, 2, 3, 4)
        )
        val (clearedBoard, rowsCleared) = clearTetrisFullRows(tetrisBoard)
        assertEquals(1, rowsCleared)
        assertTrue(clearedBoard[0].all { it == 0 })
        assertTrue(clearedBoard[1].all { it == 0 })
    }

    @Test
    fun visualizerRegistryAndEnhancedLrcParserWork() {
        assertEquals(36960, VisualizerRegistry.totalCombinations)
        val cfg = VisualizerConfig(geometryId = VisualizerRegistry.geometries.first().id)
        val roundtrip = VisualizerConfig.fromShareCode(cfg.toShareCode())
        assertNotNull(roundtrip)
        assertEquals(cfg.geometryId, roundtrip?.geometryId)

        val parsed = LrcParser.parse("[offset:-100]\n[00:01.00]<00:01.00>Soft <00:01.50>lavender")
        assertTrue(parsed.isSynced)
        assertTrue(parsed.isEnhanced)
        assertEquals(-100L, parsed.embeddedOffsetMs)
        assertEquals(2, parsed.lines.first().words.size)
    }
}
