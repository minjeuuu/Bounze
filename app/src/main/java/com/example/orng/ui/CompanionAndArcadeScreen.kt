package com.example.orng.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CatchingPokemon
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Grid4x4
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.FilterChip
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
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.LocalOrngTokens

private data class CartridgeMeta(
    val id: String,
    val title: String,
    val desc: String,
    val icon: ImageVector,
    val tag: String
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
    var section by remember { mutableStateOf("ARCADE") } // ARCADE, SCORES
    var activeGame by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = activeGame != null) {
        onPauseAudio()
        activeGame = null
    }

    val games = remember {
        listOf(
            CartridgeMeta("rhythm_tap", "RHYTHM TAP", "4-lane BPM beat chart", Icons.Rounded.MusicNote, "RHYTHM"),
            CartridgeMeta("guess_track", "GUESS TRACK", "Snippet quiz & streaks", Icons.Rounded.Quiz, "QUIZ"),
            CartridgeMeta("lyric_blank", "LYRIC BLANK", "Synced lyrics fill-in", Icons.Rounded.TextFields, "LYRICS"),
            CartridgeMeta("beat_catcher", "BEAT CATCHER", "Catch notes, dodge red", Icons.Rounded.CatchingPokemon, "ARCADE"),
            CartridgeMeta("memory_match", "COVER MATCH", "Album memory puzzle", Icons.Rounded.GridView, "PUZZLE"),
            CartridgeMeta("block_blast", "BLOCK BLAST", "8×8 polyomino clear", Icons.Rounded.Apps, "PUZZLE"),
            CartridgeMeta("pastel_tetris", "TETRIS DECK", "10×18 falling blocks", Icons.Rounded.Extension, "RETRO"),
            CartridgeMeta("brick_breaker", "BRICK BREAKER", "BPM paddle & drops", Icons.Rounded.Casino, "ACTION"),
            CartridgeMeta("simon_beats", "SIMON BEATS", "4-pad BPM memory", Icons.Rounded.Memory, "RHYTHM"),
            CartridgeMeta("beat_2048", "BEAT 2048", "4×4 neon tile merger", Icons.Rounded.Grid4x4, "PUZZLE"),
            CartridgeMeta("synth_snake", "SYNTH SNAKE", "14×14 retro arcade", Icons.Rounded.Timeline, "RETRO"),
            CartridgeMeta("tempo_tapper", "TEMPO TAPPER", "Precision BPM reflex", Icons.Rounded.Speed, "RHYTHM")
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = activeGame == null,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 168.dp),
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
                        text = "Music Arcade",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = tokens.pixelDisplayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                    Text(
                        text = "12 free built-in retro music games · synced to your library",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.palette.inkMuted
                    )
                }
                OrngPillBadge(
                    text = "${arcadeScores.size} RUNS",
                    useMono = true,
                    bgColor = tokens.palette.cardHighlight
                )
            }
        }

        if (activeGame == null) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = section == "ARCADE",
                        onClick = { section = "ARCADE" },
                        label = { Text("All 12 Games") }
                    )
                    FilterChip(
                        selected = section == "SCORES",
                        onClick = { section = "SCORES" },
                        label = { Text("High Scores (${arcadeScores.size})") }
                    )
                }
            }
        }

        if (activeGame != null) {
            item {
                OrngCard(windowTitle = "ARCADE DECK") {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (activeGame) {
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
        } else if (section == "ARCADE") {
            val rows = games.chunked(2)
            items(rows.size) { rowIdx ->
                val pair = rows[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEachIndexed { colIdx, game ->
                        val idx = rowIdx * 2 + colIdx
                        val best = arcadeScores.filter { it.gameId.contains(game.title.split(" ").first(), true) }.maxOfOrNull { it.score }
                        val pastelBg = tokens.folderPastels[idx % tokens.folderPastels.size]
                        val cardInk = AlbumArtPastelExtractor.ensureReadableInk(tokens.palette.ink, pastelBg)
                        OrngCard(
                            containerColor = pastelBg,
                            windowTitle = if (tokens.isRetroWindow) game.tag else null,
                            onClick = { activeGame = game.id },
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tokens.palette.surface)
                                            .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(game.icon, contentDescription = null, tint = tokens.palette.accent, modifier = Modifier.size(20.dp))
                                    }
                                    OrngPillBadge(text = game.tag, bgColor = tokens.palette.surface, contentColor = tokens.palette.ink, useMono = true)
                                }
                                Text(
                                    text = game.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = tokens.pixelDisplayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = cardInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = game.desc,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cardInk.copy(alpha = 0.80f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (best != null) "BEST $best" else "FREE PLAY",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.arcadeFont,
                                            fontSize = 8.sp
                                        ),
                                        color = cardInk
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(tokens.palette.ink)
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "PLAY",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.arcadeFont,
                                                fontSize = 8.sp
                                            ),
                                            color = tokens.palette.surface
                                        )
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
                    OrngCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("No high scores yet", style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink)
                            Text(
                                "Play any of the 12 built-in games to record your personal bests here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.palette.inkMuted
                            )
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
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont),
                                    color = tokens.palette.ink
                                )
                                Text(
                                    text = "Accuracy ${(sc.accuracy * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.palette.inkMuted
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OrngPillBadge(text = "GRADE ${sc.grade}", useMono = true, bgColor = tokens.palette.cardHighlight)
                                Text(
                                    text = "${sc.score}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = tokens.arcadeFont,
                                        fontSize = 11.sp
                                    ),
                                    color = tokens.palette.accent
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
