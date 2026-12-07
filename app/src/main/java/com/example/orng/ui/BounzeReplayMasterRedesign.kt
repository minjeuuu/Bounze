@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)

package com.example.orng.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Comfortable, cinematic pacing constants so Replay slides NEVER rush past the user.
 */
object BounzeReplayPacing {
    const val INTRO_SLIDE_MS: Long = 7_800L
    const val STAT_SLIDE_MS: Long = 8_600L
    const val TOP_LIST_SLIDE_MS: Long = 9_500L
    const val FINALE_SLIDE_MS: Long = 16_000L
    const val WORD_SWAP_INTERVAL_MS: Long = 2_100L
}

data class ReplayVisualPalette(
    val editionLabel: String,
    val canvasBg: Color,
    val cardSurface: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val tertiaryAccent: Color,
    val inkOnBg: Color,
    val marqueeText: String
)

data class ReplayListeningPersona(
    val archetypeTitle: String,
    val badgeCode: String,
    val wittyMascotQuote: String,
    val rotatingHeadlines: List<String>,
    val auraTag: String
)

data class ReplayCollectorSummaryData(
    val editionTitle: String,
    val periodSubtitle: String,
    val totalMinutes: Long,
    val totalPlays: Int,
    val uniqueArtistsCount: Int,
    val topGenre: String,
    val topTracks: List<Pair<String, String>>,   // title to artist
    val topArtists: List<Pair<String, String>>,  // artist to playCountLabel
    val peakHourLabel: String = "LATE NIGHT",
    val streakDays: Int = 7,
    val seedHash: Int = 0
)

/**
 * Dynamic Replay Theme & Personality Brain:
 * Every Replay timeframe and user record generates distinct Neo-Brutalist color schemes,
 * kinetic word-swapping headlines, archetype stamps, and witty Bounzy commentary.
 */
object BounzeReplayCreativeBrain {

    private val palettePool = listOf(
        ReplayVisualPalette(
            editionLabel = "ACID TAPE EDITION",
            canvasBg = Color(0xFF0A0B10),
            cardSurface = Color(0xFF151824),
            primaryAccent = Color(0xFFCCFF00),
            secondaryAccent = Color(0xFFFF4F9A),
            tertiaryAccent = Color(0xFF5CE1FF),
            inkOnBg = Color(0xFFFAF7F0),
            marqueeText = "BOUNZE! REPLAY  ★  ZERO SKIPS  ★  PURE DECIBELS  ★  CERTIFIED ROTATION  ★  "
        ),
        ReplayVisualPalette(
            editionLabel = "SOLAR RISO EDITION",
            canvasBg = Color(0xFFF6EFE2),
            cardSurface = Color(0xFFFFFFFF),
            primaryAccent = Color(0xFFFF5A1F),
            secondaryAccent = Color(0xFF2357FF),
            tertiaryAccent = Color(0xFFFFD447),
            inkOnBg = Color(0xFF0A0A0E),
            marqueeText = "BOUNZE! WRAPPED  ✦  LOUD & UNFILTERED  ✦  MAIN CHARACTER TAPE  ✦  ALL HITS  ✦  "
        ),
        ReplayVisualPalette(
            editionLabel = "CYBER VELVET EDITION",
            canvasBg = Color(0xFF110B1E),
            cardSurface = Color(0xFF1E1433),
            primaryAccent = Color(0xFF5CE1FF),
            secondaryAccent = Color(0xFFFF5E9C),
            tertiaryAccent = Color(0xFFCCFF00),
            inkOnBg = Color(0xFFF9F7FF),
            marqueeText = "NIGHT OWL REWIND  ◆  SYNTH & SOUL  ◆  NONSTOP LOOP  ◆  BOUNZE! ARCHIVE  ◆  "
        ),
        ReplayVisualPalette(
            editionLabel = "HYPER POP EDITION",
            canvasBg = Color(0xFF180A12),
            cardSurface = Color(0xFF291220),
            primaryAccent = Color(0xFFFF5C9E),
            secondaryAccent = Color(0xFFCCFF00),
            tertiaryAccent = Color(0xFFFFD447),
            inkOnBg = Color(0xFFFFF5FA),
            marqueeText = "HEAVY ROTATION  ♥  REPLAY CERTIFIED  ♥  NO BAD TRACKS  ♥  BOUNZE! DECK  ♥  "
        ),
        ReplayVisualPalette(
            editionLabel = "SWISS GOLD EDITION",
            canvasBg = Color(0xFF0E1311),
            cardSurface = Color(0xFF17211C),
            primaryAccent = Color(0xFFFFD447),
            secondaryAccent = Color(0xFF6EF5B5),
            tertiaryAccent = Color(0xFFFF6B57),
            inkOnBg = Color(0xFFF5FAF7),
            marqueeText = "AUDIOPHILE TAPE  ■  HI-RES ARCHIVE  ■  TOP ROTATION  ■  BOUNZE! STUDIO  ■  "
        )
    )

    fun paletteFor(editionTitle: String, seedHash: Int): ReplayVisualPalette {
        val key = editionTitle.lowercase()
        val baseIdx = when {
            "month" in key -> 0
            "mid" in key || "quarter" in key -> 2
            "week" in key -> 3
            "all" in key -> 4
            "year" in key || "wrapped" in key -> 1
            else -> abs(seedHash) % palettePool.size
        }
        val shifted = (baseIdx + (abs(seedHash) % 2)) % palettePool.size
        return palettePool[shifted]
    }

    fun analyzePersona(data: ReplayCollectorSummaryData): ReplayListeningPersona {
        val topArtist = data.topArtists.firstOrNull()?.first?.ifBlank { "Your #1 Artist" } ?: "Your #1 Artist"
        val topTrack = data.topTracks.firstOrNull()?.first?.ifBlank { "that #1 anthem" } ?: "that #1 anthem"
        return when {
            data.totalMinutes >= 25_000L -> ReplayListeningPersona(
                archetypeTitle = "THE SONIC ARCHITECT",
                badgeCode = "TIER S+ • AUDIOPHILE",
                wittyMascotQuote = "$topArtist owes you royalties at this point. ${data.totalMinutes} mins?! Iconic.",
                rotatingHeadlines = listOf("UNSTOPPABLE.", "PURE DECIBELS.", "CERTIFIED LEGEND."),
                auraTag = "HIGH VOLTAGE"
            )
            data.totalMinutes >= 8_000L -> ReplayListeningPersona(
                archetypeTitle = "THE LOOP ALCHEMIST",
                badgeCode = "TIER A+ • NO SKIPS",
                wittyMascotQuote = "You played \"$topTrack\" like it was paying rent—and honestly, taste.",
                rotatingHeadlines = listOf("ZERO SKIPS.", "ELITE TASTE.", "LOUD & CLEAR."),
                auraTag = "MAIN CHARACTER"
            )
            data.uniqueArtistsCount >= 35 -> ReplayListeningPersona(
                archetypeTitle = "THE GENRE VOYAGER",
                badgeCode = "EXPLORER • ${data.uniqueArtistsCount} ARTISTS",
                wittyMascotQuote = "Passport stamped across ${data.uniqueArtistsCount} artists. Not a single boring queue.",
                rotatingHeadlines = listOf("BORDERLESS.", "CURATED.", "ALWAYS FRESH."),
                auraTag = "CURATOR AURA"
            )
            else -> ReplayListeningPersona(
                archetypeTitle = "THE VELVET REPEATER",
                badgeCode = "BOUNZE! ORIGINAL",
                wittyMascotQuote = "Quality over noise. $topArtist practically lives in your headphones right now.",
                rotatingHeadlines = listOf("ALL KILLER.", "NO FILLER.", "PURE VIBE."),
                auraTag = "GOLDEN EAR"
            )
        }
    }
}

/**
 * Completely redesigned Grand Finale Collector's Slide for BounzeReplayStudio.
 *
 * Clean, magazine-grade Neo-Brutalist poster layout — NO cluttered quick-exit or
 * timeframe switcher chrome — built to feel like Spotify Wrapped + Git-Wrapped + Apple Replay
 * fused with BOUNZE!'s signature mascot & tactile brutalist aesthetics.
 */
@Composable
fun BounzeReplayGrandFinaleSlide(
    summary: ReplayCollectorSummaryData,
    onSaveAutoPlaylist: () -> Unit,
    onSavePosterImage: () -> Unit,
    onExportStoryVideo: () -> Unit,
    onShareStory: () -> Unit,
    modifier: Modifier = Modifier,
    displayFont: FontFamily = FontFamily.SansSerif,
    monoFont: FontFamily = FontFamily.Monospace
) {
    val palette = remember(summary.editionTitle, summary.seedHash) {
        BounzeReplayCreativeBrain.paletteFor(summary.editionTitle, summary.seedHash)
    }
    val persona = remember(summary) {
        BounzeReplayCreativeBrain.analyzePersona(summary)
    }
    val hardInk = Color(0xFF09090D)
    val cardInk = remember(palette.cardSurface) {
        if (palette.cardSurface.luminance() > 0.45f) hardInk else Color(0xFFFAF7F0)
    }

    // Kinetic word-replacing headline ticker
    var headlineIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(persona.rotatingHeadlines) {
        while (true) {
            delay(BounzeReplayPacing.WORD_SWAP_INTERVAL_MS)
            headlineIdx = (headlineIdx + 1) % persona.rotatingHeadlines.size
        }
    }

    val inf = rememberInfiniteTransition(label = "finalePulse")
    val stickerFloat by inf.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "finaleFloat"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvasBg)
    ) {
        // Halftone Neo-Brutalist poster texture background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 20.dp.toPx()
            val dotColor = palette.primaryAccent.copy(alpha = 0.08f)
            var y = 0f
            while (y < size.height) {
                var x = 0f
                while (x < size.width) {
                    drawCircle(dotColor, radius = 2.dp.toPx(), center = Offset(x, y))
                    x += step
                }
                y += step
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Tilted Top Marquee Ribbon
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth()
                    .rotate(-1.6f)
                    .background(palette.primaryAccent)
                    .border(2.5.dp, hardInk)
                    .padding(vertical = 6.dp)
            ) {
                Text(
                    text = palette.marqueeText + palette.marqueeText,
                    color = hardInk,
                    fontFamily = monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.2.sp,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, velocity = 60.dp)
                )
            }

            // 2. Main Collector's Poster Sheet
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Header with Edition Stamp + Kinetic Replacing Headline
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.secondaryAccent)
                                .border(2.dp, hardInk, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "${summary.editionTitle.uppercase()} • ${palette.editionLabel}",
                                color = hardInk,
                                fontFamily = monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.sp,
                                letterSpacing = 0.7.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        AnimatedContent(
                            targetState = persona.rotatingHeadlines[headlineIdx],
                            transitionSpec = {
                                (slideInVertically { it / 2 } + fadeIn(tween(260))) togetherWith
                                    (slideOutVertically { -it / 2 } + fadeOut(tween(220)))
                            },
                            label = "kineticHeadlineSwap"
                        ) { headline ->
                            Text(
                                text = headline,
                                color = palette.inkOnBg,
                                fontFamily = displayFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 32.sp,
                                letterSpacing = (-0.8).sp
                            )
                        }
                    }

                    // Mini Expressive Bounzy Mascot Stamp
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .offset(y = stickerFloat.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.primaryAccent)
                            .border(2.6.dp, hardInk, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(46.dp)) {
                            val w = size.width; val h = size.height
                            drawOval(hardInk, Offset(w * 0.22f, h * 0.26f), Size(w * 0.18f, h * 0.24f))
                            val wink = Path().apply {
                                moveTo(w * 0.58f, h * 0.30f)
                                lineTo(w * 0.76f, h * 0.38f)
                                lineTo(w * 0.58f, h * 0.46f)
                            }
                            drawPath(wink, hardInk, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            val smile = Path().apply {
                                moveTo(w * 0.28f, h * 0.60f)
                                quadraticTo(w * 0.50f, h * 0.84f, w * 0.72f, h * 0.60f)
                                close()
                            }
                            drawPath(smile, hardInk)
                        }
                    }
                }

                // Bounzy Persona Speech Bubble Card
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 4.dp, y = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(hardInk)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.cardSurface)
                            .border(2.5.dp, hardInk, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.tertiaryAccent)
                                    .border(1.8.dp, hardInk, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = persona.archetypeTitle,
                                    color = hardInk,
                                    fontFamily = monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                )
                            }
                            Text(
                                text = persona.badgeCode,
                                color = palette.primaryAccent,
                                fontFamily = monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            )
                        }
                        Text(
                            text = "“${persona.wittyMascotQuote}”",
                            color = cardInk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp
                        )
                    }
                }

                // 3-Column Bento Stat Stamps (Minutes / Plays / Top Genre)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReplayStatStampTile(
                        label = "MINUTES",
                        value = summary.totalMinutes.toString(),
                        fill = palette.primaryAccent,
                        ink = hardInk,
                        monoFont = monoFont,
                        modifier = Modifier.weight(1f)
                    )
                    ReplayStatStampTile(
                        label = "SPINS",
                        value = summary.totalPlays.toString(),
                        fill = palette.secondaryAccent,
                        ink = hardInk,
                        monoFont = monoFont,
                        modifier = Modifier.weight(1f)
                    )
                    ReplayStatStampTile(
                        label = "TOP VIBE",
                        value = summary.topGenre.ifBlank { "POP" }.take(9).uppercase(),
                        fill = palette.tertiaryAccent,
                        ink = hardInk,
                        monoFont = monoFont,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Dual Poster Roster: Top 5 Songs & Top 5 Artists
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReplayRankedRosterCard(
                        header = "TOP TRACKS",
                        badgeColor = palette.primaryAccent,
                        cardBg = palette.cardSurface,
                        cardInk = cardInk,
                        hardInk = hardInk,
                        items = summary.topTracks.take(5),
                        monoFont = monoFont,
                        modifier = Modifier.weight(1f)
                    )
                    ReplayRankedRosterCard(
                        header = "TOP ARTISTS",
                        badgeColor = palette.secondaryAccent,
                        cardBg = palette.cardSurface,
                        cardInk = cardInk,
                        hardInk = hardInk,
                        items = summary.topArtists.take(5),
                        monoFont = monoFont,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Authentic Collector Barcode + Edition Serial Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.cardSurface)
                        .border(2.2.dp, hardInk, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "BOUNZE! COLLECTOR PRESSING",
                            color = cardInk,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.5.sp
                        )
                        Text(
                            text = "${summary.periodSubtitle.uppercase()} • ${persona.auraTag} • ${summary.peakHourLabel}",
                            color = cardInk.copy(alpha = 0.72f),
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp
                        )
                    }
                    // Decorative Neo-Brutalist barcode bars
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        listOf(3, 1, 2, 4, 1, 3, 2, 1, 4, 2, 1, 3).forEach { w ->
                            Box(
                                modifier = Modifier
                                    .width(w.dp)
                                    .height(24.dp)
                                    .background(cardInk)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

                // Action Dock: Save Auto-Playlist + Save 1080x1920 Poster + Export Video + IG Story
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BounzeBrutalKeyButton(
                        label = "SAVE PLAYLIST",
                        icon = Icons.Rounded.LibraryMusic,
                        isActive = true,
                        activeFill = palette.primaryAccent,
                        borderInk = hardInk,
                        fontFamily = monoFont,
                        onClick = onSaveAutoPlaylist,
                        modifier = Modifier.weight(1f)
                    )
                    BounzeBrutalKeyButton(
                        label = "IG STORY",
                        icon = Icons.Rounded.Share,
                        isActive = true,
                        activeFill = palette.secondaryAccent,
                        borderInk = hardInk,
                        fontFamily = monoFont,
                        onClick = onShareStory,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BounzeBrutalKeyButton(
                        label = "SAVE POSTER",
                        icon = Icons.Rounded.Download,
                        isActive = false,
                        inactiveFill = palette.cardSurface,
                        borderInk = hardInk,
                        fontFamily = monoFont,
                        onClick = onSavePosterImage,
                        modifier = Modifier.weight(1f)
                    )
                    BounzeBrutalKeyButton(
                        label = "SAVE VIDEO",
                        icon = Icons.Rounded.Movie,
                        isActive = true,
                        activeFill = palette.tertiaryAccent,
                        borderInk = hardInk,
                        fontFamily = monoFont,
                        onClick = onExportStoryVideo,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReplayStatStampTile(
    label: String,
    value: String,
    fill: Color,
    ink: Color,
    monoFont: FontFamily,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.padding(end = 3.dp, bottom = 3.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ink)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(fill)
                .border(2.3.dp, ink, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                color = ink.copy(alpha = 0.78f),
                fontFamily = monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 8.5.sp,
                letterSpacing = 0.6.sp
            )
            Text(
                text = value,
                color = ink,
                fontFamily = monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReplayRankedRosterCard(
    header: String,
    badgeColor: Color,
    cardBg: Color,
    cardInk: Color,
    hardInk: Color,
    items: List<Pair<String, String>>,
    monoFont: FontFamily,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.padding(end = 3.dp, bottom = 3.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(hardInk)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(cardBg)
                .border(2.4.dp, hardInk, RoundedCornerShape(14.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(badgeColor)
                    .border(1.6.dp, hardInk, RoundedCornerShape(5.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = header,
                    color = hardInk,
                    fontFamily = monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp,
                    letterSpacing = 0.5.sp
                )
            }
            val safeItems = if (items.isEmpty()) listOf("Start Spinning" to "BOUNZE!") else items
            safeItems.forEachIndexed { idx, (primary, secondary) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${idx + 1}",
                        color = badgeColor,
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = primary,
                            color = cardInk,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (secondary.isNotBlank()) {
                            Text(
                                text = secondary,
                                color = cardInk.copy(alpha = 0.65f),
                                fontFamily = monoFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
