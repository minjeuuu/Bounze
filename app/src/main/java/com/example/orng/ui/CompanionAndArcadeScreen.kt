package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CatchingPokemon
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Grid4x4
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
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
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private data class CartridgeMeta(
    val id: String,
    val title: String,
    val desc: String,
    val icon: ImageVector,
    val tag: String,
    val accent: Color,
    val scoreMatchKey: String,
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
    val view = LocalView.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var section by remember { mutableStateOf(if (initialSection == "SCORES") "SCORES" else "ARCADE") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var selectedScoreFilter by remember { mutableStateOf("ALL") }
    var activeGame by remember { mutableStateOf<String?>(null) }

    val games = remember {
        listOf(
            CartridgeMeta("block_blast", "BLOCK BLAST", "18-shape 8x8 nonstop blast", Icons.Rounded.Apps, "PUZZLE", Color(0xFFCCFF00), "Block Blast", needsVerticalScroll = false),
            CartridgeMeta("brick_breaker", "BRICK BREAKER", "Multi-wave fireball & smash", Icons.Rounded.Casino, "ACTION", Color(0xFFFF9DE2), "Brick", needsVerticalScroll = false),
            CartridgeMeta("rhythm_tap", "RHYTHM TAP", "Multi-touch chords & holds", Icons.Rounded.MusicNote, "RHYTHM", Color(0xFF7CD4FF), "Rhythm", needsVerticalScroll = false),
            CartridgeMeta("beat_2048", "BEAT 2048", "Swipe merge + 1-tap undo", Icons.Rounded.Grid4x4, "PUZZLE", Color(0xFFFFD84D), "2048", needsVerticalScroll = false),
            CartridgeMeta("pastel_tetris", "TETRIS DECK", "Pure-touch 10x18 + Hold", Icons.Rounded.Extension, "RETRO", Color(0xFFC7B8FF), "Tetris", needsVerticalScroll = false),
            CartridgeMeta("beat_catcher", "BEAT CATCHER", "Magnet, shield & rush arena", Icons.Rounded.CatchingPokemon, "ACTION", Color(0xFF8CFF9B), "Catcher", needsVerticalScroll = false),
            CartridgeMeta("simon_beats", "SIMON BEATS", "4-pad BPM fever memory", Icons.Rounded.Memory, "RHYTHM", Color(0xFFFFB58A), "Simon", needsVerticalScroll = false),
            CartridgeMeta("synth_snake", "SYNTH SNAKE", "60FPS glide + wall-wrap", Icons.Rounded.Timeline, "RETRO", Color(0xFF7AE7DF), "Snake", needsVerticalScroll = false),
            CartridgeMeta("guess_track", "GUESS TRACK", "Spoiler-free mystery vinyl", Icons.Rounded.Quiz, "QUIZ", Color(0xFFFF85B3), "Guess", needsVerticalScroll = true),
            CartridgeMeta("lyric_blank", "LYRIC BLANK", "Timed lyric fill + 50/50", Icons.Rounded.TextFields, "QUIZ", Color(0xFFA7C7FF), "Lyric", needsVerticalScroll = true),
            CartridgeMeta("memory_match", "COVER MATCH", "3D flip cover art pairs", Icons.Rounded.GridView, "PUZZLE", Color(0xFFFFE14D), "Cover", needsVerticalScroll = true),
            CartridgeMeta("tempo_tapper", "TEMPO TAPPER", "Sparkline BPM reflex lab", Icons.Rounded.Speed, "RHYTHM", Color(0xFFD2F56F), "Tempo", needsVerticalScroll = false)
        )
    }

    val categoryTags = remember { listOf("ALL", "PUZZLE", "RHYTHM", "ACTION", "RETRO", "QUIZ") }

    val visibleGames = remember(games, selectedCategory) {
        if (selectedCategory == "ALL") games else games.filter { it.tag == selectedCategory }
    }

    val topOverallScore = remember(arcadeScores) { arcadeScores.maxOfOrNull { it.score } ?: 0 }
    val sRankCount = remember(arcadeScores) { arcadeScores.count { it.grade.startsWith("S", ignoreCase = true) } }
    val avgAccuracyPct = remember(arcadeScores) {
        if (arcadeScores.isEmpty()) 0 else (arcadeScores.map { it.accuracy }.average() * 100.0).roundToInt()
    }

    val scoreGameNames = remember(arcadeScores) {
        listOf("ALL") + arcadeScores.map { it.gameId }.distinct()
    }
    val filteredScores = remember(arcadeScores, selectedScoreFilter) {
        if (selectedScoreFilter == "ALL") arcadeScores
        else arcadeScores.filter { it.gameId == selectedScoreFilter }
    }

    val waveInf = rememberInfiniteTransition(label = "arcade_hub_eq")
    val eqPhase by waveInf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "arcade_hub_eq_phase"
    )

    val liveAudioLevel = ((telemetry.leftVu + telemetry.rightVu) * 0.5f).coerceIn(0f, 1f)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 680.dp
        val gridCols = if (isTablet) 3 else 2
        val horizPad = if (isTablet) 22.dp else 14.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .brutalElasticOverscroll(),
            contentPadding = PaddingValues(start = horizPad, end = horizPad, top = statusBarTop + 10.dp, bottom = 168.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Arcade Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .displayCutoutPadding(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MUSIC ARCADE",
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
                            text = "12 pure-touch cartridges synced to your music",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BrutalMechanicalButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            activeGame = games.random().id
                        },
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

            // Beat-Reactive Live Library Sync Spotlight Banner
            item {
                val activeBpm = currentTrack?.bpm ?: 116
                Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 4.dp, y = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF111111))
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF14151E))
                            .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                activeGame = "rhythm_tap"
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(26.dp)) {
                                val barW = size.width / 5.5f
                                for (i in 0 until 4) {
                                    val energy = if (isPlaying) {
                                        (0.28f + 0.72f * abs(sin(eqPhase + i * 0.9f)) * (0.45f + liveAudioLevel * 0.55f)).coerceIn(0.2f, 1f)
                                    } else {
                                        (0.28f + 0.45f * abs(sin(eqPhase * 0.5f + i * 0.8f))).coerceIn(0.2f, 0.8f)
                                    }
                                    val bh = size.height * energy
                                    drawRoundRect(
                                        color = Color(0xFF111111),
                                        topLeft = Offset(i * (barW * 1.4f), size.height - bh),
                                        size = Size(barW, bh),
                                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isPlaying) Color(0xFFCCFF00) else Color(0xFFFFD84D))
                                )
                                Text(
                                    text = if (isPlaying) "BPM SYNCED · $activeBpm BPM" else "READY TO JAM · $activeBpm BPM",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.sp
                                    ),
                                    color = Color(0xFFCCFF00),
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = currentTrack?.title ?: "Tap to launch Rhythm Tap",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${tracks.size} library tracks · ${lyrics.size} synced lyric sheets",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.5.sp),
                                color = Color(0xFFB4B9C9),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(15.dp))
                                Text(
                                    text = "JAM",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Live Ticker Bar
            item {
                NeoBrutalTickerBar(
                    items = listOf(
                        "12 PURE-TOUCH CARTRIDGES",
                        "${arcadeScores.size} RUNS LOGGED",
                        "TOP SCORE: $topOverallScore",
                        "S-RANKS: $sRankCount",
                        "60/120 FPS PHYSICS"
                    )
                )
            }

            // Primary Tab Switcher: Cartridges vs High Scores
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
                // Genre / Cartridge Category Filter Ribbon
                item {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(categoryTags, key = { it }) { tag ->
                            val isSel = selectedCategory == tag
                            val count = if (tag == "ALL") games.size else games.count { it.tag == tag }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (isSel) Color(0xFF111111) else tokens.palette.surface)
                                    .border(2.dp, tokens.palette.ink, RoundedCornerShape(9.dp))
                                    .bouncyClick {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        selectedCategory = tag
                                    }
                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "$tag ($count)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.5.sp
                                    ),
                                    color = if (isSel) Color(0xFFCCFF00) else tokens.palette.ink,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Responsive 2-Col / 3-Col Cartridge Grid
                val rows = visibleGames.chunked(gridCols)
                items(rows.size) { rowIdx ->
                    val rowGames = rows[rowIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowGames.forEach { game ->
                            val matchingScores = arcadeScores.filter {
                                it.gameId.contains(game.scoreMatchKey, ignoreCase = true)
                            }
                            val best = matchingScores.maxOfOrNull { it.score }
                            val bestGrade = matchingScores.maxByOrNull { it.score }?.grade

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 4.dp, bottom = 4.dp)
                                    .bouncyClick {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        activeGame = game.id
                                    }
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
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (bestGrade != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color.White)
                                                        .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = bestGrade,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = tokens.monoFont,
                                                            fontWeight = FontWeight.Black,
                                                            fontSize = 8.5.sp
                                                        ),
                                                        color = Color(0xFF111111),
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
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
                // High Scores Telemetry Summary Tiles
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ArcadeSummaryStatCard(
                            label = "TOP SCORE",
                            value = topOverallScore.toString(),
                            accent = Color(0xFFCCFF00),
                            modifier = Modifier.weight(1f)
                        )
                        ArcadeSummaryStatCard(
                            label = "S-RANKS",
                            value = sRankCount.toString(),
                            accent = Color(0xFFFFD84D),
                            modifier = Modifier.weight(1f)
                        )
                        ArcadeSummaryStatCard(
                            label = "AVG ACC",
                            value = "$avgAccuracyPct%",
                            accent = Color(0xFF7CD4FF),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (scoreGameNames.size > 2) {
                    item {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(scoreGameNames, key = { it }) { gName ->
                                val active = selectedScoreFilter == gName
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (active) Color(0xFF111111) else tokens.palette.surface)
                                        .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(9.dp))
                                        .clickable { selectedScoreFilter = gName }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = gName.uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.sp
                                        ),
                                        color = if (active) Color(0xFFFFD84D) else tokens.palette.ink,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredScores.isEmpty()) {
                    item {
                        OrngCard(containerColor = tokens.palette.surface) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color(0xFFFFD84D), modifier = Modifier.size(32.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        "NO HIGH SCORES YET",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                        color = tokens.palette.ink
                                    )
                                    Text(
                                        "Play any of the 12 games to record your personal bests and S-ranks here.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.palette.inkMuted
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(filteredScores.take(50), key = { it.id }) { sc ->
                        val gradeColor = when {
                            sc.grade.startsWith("S", ignoreCase = true) -> Color(0xFFCCFF00)
                            sc.grade.startsWith("A", ignoreCase = true) -> Color(0xFF7CD4FF)
                            sc.grade.startsWith("B", ignoreCase = true) -> Color(0xFFFFD84D)
                            else -> Color(0xFFFF9DE2)
                        }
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
                                    OrngPillBadge(text = "GRADE ${sc.grade}", useMono = true, bgColor = gradeColor, contentColor = Color(0xFF111111))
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
    // Accent banner bleeds seamlessly behind the status bar and camera punch-hole/notch — ZERO TOP CROP!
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
                    // Edge-to-Edge Solid Top Header extending behind Status Bar & Display Cutout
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
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF111111)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = meta?.icon ?: Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = meta?.accent ?: Color(0xFFCCFF00),
                                        modifier = Modifier.size(20.dp)
                                    )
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
                                        text = when (runningGameId) {
                                            "guess_track" -> "SPOILER-FREE MYSTERY MODE"
                                            else -> meta?.desc ?: ""
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold),
                                        color = Color(0xFF282433),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (runningGameId != "guess_track" && currentTrack != null) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0x26111111))
                                            .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 7.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${currentTrack.bpm} BPM",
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
                            // Uncontested pure-touch surface so swipes, drags & multi-touch never fight parent scrolling
                            Modifier
                                .fillMaxSize()
                                .widthIn(max = 680.dp)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .padding(bottom = navBottomInset + 8.dp)
                        }

                        AnimatedContent(
                            targetState = runningGameId,
                            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                            label = "active_arcade_cartridge"
                        ) { activeId ->
                            Column(
                                modifier = contentModifier,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                when (activeId) {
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
}

@Composable
private fun ArcadeSummaryStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Box(modifier = modifier.padding(end = 3.dp, bottom = 3.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(accent)
                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 8.5.sp
                ),
                color = Color(0xFF111111),
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color(0xFF111111),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
