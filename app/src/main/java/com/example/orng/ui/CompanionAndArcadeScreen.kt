package com.example.orng.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
    val accent: Color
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
    var section by remember { mutableStateOf("ARCADE") } // ARCADE, SCORES
    var activeGame by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = activeGame != null) {
        onPauseAudio()
        activeGame = null
    }

    val games = remember {
        listOf(
            CartridgeMeta("block_blast", "BLOCK BLAST", "Drag & clear 8×8 grid", Icons.Rounded.Apps, "PUZZLE", Color(0xFFCCFF00)),
            CartridgeMeta("brick_breaker", "BRICK BREAKER", "60FPS paddle & smash", Icons.Rounded.Casino, "ACTION", Color(0xFFFF9DE2)),
            CartridgeMeta("rhythm_tap", "RHYTHM TAP", "4-lane BPM beat chart", Icons.Rounded.MusicNote, "RHYTHM", Color(0xFF7CD4FF)),
            CartridgeMeta("beat_2048", "BEAT 2048", "Swipe neon tile merge", Icons.Rounded.Grid4x4, "PUZZLE", Color(0xFFFFD84D)),
            CartridgeMeta("pastel_tetris", "TETRIS DECK", "10×18 falling blocks", Icons.Rounded.Extension, "RETRO", Color(0xFFC7B8FF)),
            CartridgeMeta("beat_catcher", "BEAT CATCHER", "60FPS beat drop arena", Icons.Rounded.CatchingPokemon, "ARCADE", Color(0xFF8CFF9B)),
            CartridgeMeta("simon_beats", "SIMON BEATS", "4-pad BPM memory", Icons.Rounded.Memory, "RHYTHM", Color(0xFFFFB58A)),
            CartridgeMeta("synth_snake", "SYNTH SNAKE", "Swipe 14×14 arcade", Icons.Rounded.Timeline, "RETRO", Color(0xFF7AE7DF)),
            CartridgeMeta("guess_track", "GUESS TRACK", "Spoiler-free clip quiz", Icons.Rounded.Quiz, "QUIZ", Color(0xFFFF85B3)),
            CartridgeMeta("lyric_blank", "LYRIC BLANK", "Synced lyric fill-in", Icons.Rounded.TextFields, "LYRICS", Color(0xFFA7C7FF)),
            CartridgeMeta("memory_match", "COVER MATCH", "Album memory flip", Icons.Rounded.GridView, "PUZZLE", Color(0xFFFFE14D)),
            CartridgeMeta("tempo_tapper", "TEMPO TAPPER", "Precision BPM reflex", Icons.Rounded.Speed, "RHYTHM", Color(0xFFD2F56F))
        )
    }

    val topOverallScore = remember(arcadeScores) { arcadeScores.maxOfOrNull { it.score } ?: 0 }

    AnimatedContent(
        targetState = activeGame,
        transitionSpec = {
            (fadeIn(tween(180)) + scaleIn(spring(dampingRatio = Spring.DampingRatioLowBouncy), initialScale = 0.94f)) togetherWith
                (fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.96f))
        },
        label = "bounze_arcade_transition"
    ) { runningGameId ->
        if (runningGameId != null) {
            val meta = games.firstOrNull { it.id == runningGameId }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = false,
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = statusBarTop + 8.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 4.dp, y = 4.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(tokens.palette.ink)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(tokens.palette.surface)
                                .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(meta?.accent ?: Color(0xFFCCFF00))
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
                                        Icon(meta.icon, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                                    }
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
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Color(0xFF111111))
                                        .bouncyClick {
                                            onPauseAudio()
                                            activeGame = null
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Exit Game", tint = Color(0xFFCCFF00), modifier = Modifier.size(18.dp))
                                }
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(2.4.dp).background(Color(0xFF111111)))
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                        onFinish = { s, acc, g, _ -> onRecordArcadeScore("Memory Match", null, s, acc, g, 0) },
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
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .brutalElasticOverscroll(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = statusBarTop + 10.dp, bottom = 168.dp),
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
                                text = "12 built-in music games · synced to your library",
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
                    val rows = games.chunked(2)
                    items(rows.size) { rowIdx ->
                        val pair = rows[rowIdx]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { game ->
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
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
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
                                    NeoBrutalWinkingMascot(size = 64.dp, isWinking = true, beatPulse = 0.25f)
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
    }
}
