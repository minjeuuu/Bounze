package com.example.orng.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CatchingPokemon
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Grid4x4
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioTelemetry
import com.example.orng.companion.CompanionUiSnapshot
import com.example.orng.data.ArcadeScoreEntity
import com.example.orng.data.CoinLedgerEntity
import com.example.orng.data.CompanionEntity
import com.example.orng.data.LyricsEntity
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens

private data class CartridgeMeta(
    val id: String,
    val title: String,
    val desc: String,
    val icon: ImageVector,
    val tag: String,
    val accent: Color,
    val needsVerticalScroll: Boolean = false
)

@Composable
fun CompanionAndArcadeScreen(
    companion: CompanionEntity,
    coinLedger: List<CoinLedgerEntity>,
    arcadeScores: List<ArcadeScoreEntity>,
    tracks: List<TrackEntity>,
    lyrics: List<LyricsEntity>,
    currentTrack: TrackEntity?,
    positionMs: Long,
    isPlaying: Boolean,
    telemetry: AudioTelemetry,
    latencyMs: Int,
    reducedMotion: Boolean,
    onSelectBuddy: (String) -> Unit,
    onSetPlacement: (String) -> Unit,
    onToggleChatter: () -> Unit,
    onPetCompanion: () -> Unit,
    onBuyOrEquipWardrobe: (String, Int, String) -> Unit,
    onLatencyChange: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onSeekStart: () -> Unit,
    onPlaySnippetTrack: (TrackEntity) -> Unit,
    onPauseAudio: () -> Unit,
    onRecordArcadeScore: (String, String?, Int, Float, String, Int) -> Unit,
    companionSnapshot: CompanionUiSnapshot = CompanionUiSnapshot(),
    dailyQuestClaimedToday: Boolean = false,
    onClaimDailyQuest: () -> Unit = {},
    initialSection: String = "ARCADE"
) {
    val tokens = LocalOrngTokens.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var section by remember { mutableStateOf("ARCADE") }
    var activeGame by remember { mutableStateOf<String?>(null) }

    val games = remember {
        listOf(
            CartridgeMeta("block_blast", "BLOCK BLAST", "Nonstop 8x8 line blast", Icons.Rounded.Apps, "PUZZLE", Color(0xFFCCFF00), needsVerticalScroll = false),
            CartridgeMeta("brick_breaker", "BRICK BREAKER", "60FPS paddle & smash", Icons.Rounded.Casino, "ACTION", Color(0xFFFF9DE2), needsVerticalScroll = false),
            CartridgeMeta("rhythm_tap", "RHYTHM TAP", "Full-song chords & holds", Icons.Rounded.MusicNote, "RHYTHM", Color(0xFF7CD4FF), needsVerticalScroll = false),
            CartridgeMeta("beat_2048", "BEAT 2048", "Swipe neon tile merge", Icons.Rounded.Grid4x4, "PUZZLE", Color(0xFFFFD84D), needsVerticalScroll = false),
            CartridgeMeta("pastel_tetris", "TETRIS DECK", "10x18 falling blocks + Hold", Icons.Rounded.Extension, "RETRO", Color(0xFFC7B8FF), needsVerticalScroll = false),
            CartridgeMeta("beat_catcher", "BEAT CATCHER", "60FPS beat drop arena", Icons.Rounded.CatchingPokemon, "ARCADE", Color(0xFF8CFF9B), needsVerticalScroll = false),
            CartridgeMeta("simon_beats", "SIMON BEATS", "4-pad BPM memory", Icons.Rounded.Memory, "RHYTHM", Color(0xFFFFB58A), needsVerticalScroll = false),
            CartridgeMeta("synth_snake", "SYNTH SNAKE", "14x14 Wall-Wrap & D-Pad", Icons.Rounded.Timeline, "RETRO", Color(0xFF7AE7DF), needsVerticalScroll = false),
            CartridgeMeta("guess_track", "GUESS TRACK", "Spoiler-free clip quiz", Icons.Rounded.Quiz, "QUIZ", Color(0xFFFF85B3), needsVerticalScroll = true),
            CartridgeMeta("lyric_blank", "LYRIC BLANK", "Synced lyric fill-in", Icons.Rounded.TextFields, "LYRICS", Color(0xFFA7C7FF), needsVerticalScroll = true),
            CartridgeMeta("memory_match", "COVER MATCH", "Pure cover art flip", Icons.Rounded.GridView, "PUZZLE", Color(0xFFFFE14D), needsVerticalScroll = true),
            CartridgeMeta("tempo_tapper", "TEMPO TAPPER", "Precision BPM reflex", Icons.Rounded.Speed, "RHYTHM", Color(0xFFD2F56F), needsVerticalScroll = false)
        )
    }

    val topOverallScore = remember(arcadeScores) { arcadeScores.maxOfOrNull { it.score } ?: 0 }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 680.dp
        val gridCols = if (isTablet) 3 else 2
        val horizPad = if (isTablet) 22.dp else 14.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .displayCutoutPadding()
                .brutalElasticOverscroll(),
            contentPadding = PaddingValues(start = horizPad, end = horizPad, top = statusBarTop + 10.dp, bottom = 168.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ARCADE",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = tokens.palette.ink,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "12 music games synced to your library",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BrutalMechanicalButton(
                        onClick = { activeGame = games.random().id },
                        containerColor = Color(0xFFFFD84D),
                        shadowOffset = 3.dp,
                        cornerRadius = 10.dp,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Casino, contentDescription = "Random Game", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                            Text(
                                text = "RANDOM",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            item {
                NeoBrutalTickerBar(
                    items = listOf(
                        "12 CARTRIDGES READY",
                        "${arcadeScores.size} RUNS LOGGED",
                        "TOP SCORE: $topOverallScore",
                        "60/120 FPS PHYSICS"
                    )
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeoBrutalOptionPill(
                        label = "ALL 12 GAMES",
                        selected = section == "ARCADE",
                        selectedColor = Color(0xFFCCFF00),
                        onClick = { section = "ARCADE" },
                        modifier = Modifier.weight(1f)
                    )
                    NeoBrutalOptionPill(
                        label = "HIGH SCORES (${arcadeScores.size})",
                        selected = section == "SCORES",
                        selectedColor = Color(0xFFFFD84D),
                        onClick = { section = "SCORES" },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (section == "ARCADE") {
                val rows = games.chunked(gridCols)
                items(rows.size) { rowIdx ->
                    val rowGames = rows[rowIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowGames.forEach { game ->
                            val best = arcadeScores
                                .filter { it.gameId.contains(game.title.split(" ").first(), ignoreCase = true) }
                                .maxOfOrNull { it.score }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 4.dp, bottom = 4.dp)
                                    .bouncyClick { activeGame = game.id }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(x = 4.dp, y = 4.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(tokens.palette.ink)
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(tokens.palette.surface)
                                        .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(game.accent)
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFF111111)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(game.icon, contentDescription = null, tint = game.accent, modifier = Modifier.size(18.dp))
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xFF111111))
                                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = game.tag,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 8.5.sp
                                                ),
                                                color = Color.White,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                    Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(tokens.palette.ink))

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = game.title,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = tokens.palette.ink,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = game.desc,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.palette.inkMuted,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (best != null) "BEST $best" else "READY",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 9.5.sp
                                                ),
                                                color = tokens.palette.ink,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(game.accent)
                                                    .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = "PLAY",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 9.sp
                                                    ),
                                                    color = Color(0xFF111111),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        repeat(gridCols - rowGames.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            } else {
                if (arcadeScores.isEmpty()) {
                    item {
                        OrngCard(containerColor = tokens.palette.surface) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        "NO HIGH SCORES YET",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                        color = tokens.palette.ink
                                    )
                                    Text(
                                        "Play any of the 12 games to record your personal bests here.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.palette.inkMuted
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(arcadeScores.take(40), key = { it.id }) { sc ->
                        OrngCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sc.gameId,
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                        color = tokens.palette.ink,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Accuracy ${(sc.accuracy * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                        color = tokens.palette.inkMuted,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OrngPillBadge(text = "GRADE ${sc.grade}", useMono = true, bgColor = tokens.palette.cardHighlight)
                                    Text(
                                        text = "${sc.score}",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = tokens.palette.accent,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(10.dp)) }
        }
    }

    // TRUE EDGE-TO-EDGE FULL-BLEED ARCADE CABINET
    // Accent color extends all the way behind the status bar & display cutout with zero top crop!
    activeGame?.let { runningGameId ->
        val meta = games.firstOrNull { it.id == runningGameId }
        val useScrollContainer = meta?.needsVerticalScroll ?: true

        BounzeFullBleedDialog(
            onDismissRequest = {
                onPauseAudio()
                activeGame = null
            }
        ) {
            BackHandler(enabled = true) {
                onPauseAudio()
                activeGame = null
            }
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Full-Bleed Solid Top Banner extending into Status Bar & Display Cutout
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(meta?.accent ?: Color(0xFFCCFF00))
                            .statusBarsPadding()
                            .displayCutoutPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (meta != null) {
                                    Icon(meta.icon, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(22.dp))
                                }
                                Column {
                                    Text(
                                        text = meta?.title ?: "ARCADE DECK",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = Color(0xFF111111),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (runningGameId == "guess_track") "SPOILER-FREE MODE ACTIVE" else (meta?.desc ?: ""),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold),
                                        color = Color(0xFF282433),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF111111))
                                    .bouncyClick {
                                        onPauseAudio()
                                        activeGame = null
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Exit Game", tint = Color(0xFFCCFF00), modifier = Modifier.size(20.dp))
                            }
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(2.6.dp).background(Color(0xFF111111)))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val contentModifier = if (useScrollContainer) {
                            Modifier
                                .fillMaxSize()
                                .widthIn(max = 680.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .padding(bottom = navBottomInset + 18.dp)
                        } else {
                            // Uncontested touch surface for drag/swipe games (Snake, Tetris, Block Blast, 2048)
                            Modifier
                                .fillMaxSize()
                                .widthIn(max = 680.dp)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .padding(bottom = navBottomInset + 8.dp)
                        }

                        Column(
                            modifier = contentModifier,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when (runningGameId) {
                                "rhythm_tap" -> RhythmTapGame(
                                    track = currentTrack,
                                    positionMs = positionMs,
                                    isPlaying = isPlaying,
                                    latencyMs = latencyMs,
                                    onLatencyChange = onLatencyChange,
                                    onTogglePlay = onTogglePlay,
                                    onSeekStart = onSeekStart,
                                    onFinish = { s, acc, g, _ -> onRecordArcadeScore("Rhythm Tap", currentTrack?.id, s, acc, g, 0) },
                                    onExit = { activeGame = null }
                                )
                                "guess_track" -> GuessTheTrackGame(
                                    tracks = tracks,
                                    onPlaySnippet = onPlaySnippetTrack,
                                    onPauseAudio = onPauseAudio,
                                    onFinish = { s, acc, g, _ -> onRecordArcadeScore("Guess the Track", null, s, acc, g, 0) },
                                    onExit = { activeGame = null }
                                )
                                "lyric_blank" -> LyricFillBlankGame(
                                    tracks = tracks,
                                    lyrics = lyrics,
                                    onFinish = { s, acc, g, _ -> onRecordArcadeScore("Lyric Blank", null, s, acc, g, 0) },
                                    onExit = { activeGame = null }
                                )
                                "beat_catcher" -> BeatCatcherGame(
                                    bpm = currentTrack?.bpm ?: 92,
                                    onFinish = { s, acc, g, _ -> onRecordArcadeScore("Beat Catcher", currentTrack?.id, s, acc, g, 0) },
                                    onExit = { activeGame = null }
                                )
                                "memory_match" -> AlbumMemoryMatchGame(
                                    tracks = tracks,
                                    onFinish = { s, acc, g, _ -> onRecordArcadeScore("Cover Match", null, s, acc, g, 0) },
                                    onExit = { activeGame = null }
                                )
                                "block_blast" -> BlockBlastGame(
                                    onFinish = { s, acc, g, _ -> onRecordArcadeScore("Block Blast", null, s, acc, g, 0) },
                                    onExit = { activeGame = null }
                                )
                                "pastel_tetris" -> PastelTetrisGame(
                                    onFinish = { s, acc, g, _ -> onRecordArcadeScore("Pastel Tetris", null, s, acc, g, 0) },
                                    onExit = { activeGame = null }
                                )
                                "brick_breaker" -> BeatBrickBreakerGame(
                                    bpm = currentTrack?.bpm ?: 104,
                                    onFinish = { s, acc, g, _ -> onRecordArcadeScore("Beat Brick Breaker", currentTrack?.id, s, acc, g, 0) },
                                    onExit = { activeGame = null }
                                )
                                "simon_beats" -> SimonBeatsGame(
                                    bpm = currentTrack?.bpm ?: 108,
                                    onFinish = { s, acc, g, _ -> onRecordArcadeScore("Simon Beats", currentTrack?.id, s, acc, g, 0) },
                                    onExit = { activeGame = null }
                                )
                                "beat_2048" -> Beat2048Game(
                                    onFinish = { s, acc, g, _ -> onRecordArcadeScore("Beat 2048", null, s, acc, g, 0) },
                                    onExit = { activeGame = null }
                                )
                                "synth_snake" -> SynthSnakeGame(
                                    onFinish = { s, acc, g, _ -> onRecordArcadeScore("Synth Snake", null, s, acc, g, 0) },
                                    onExit = { activeGame = null }
                                )
                                "tempo_tapper" -> TempoTapperGame(
                                    targetBpm = currentTrack?.bpm ?: 110,
                                    onFinish = { s, acc, g, _ -> onRecordArcadeScore("Tempo Tapper", currentTrack?.id, s, acc, g, 0) },
                                    onExit = { activeGame = null }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
