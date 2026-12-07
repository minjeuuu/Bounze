package com.example.orng.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Immutable
data class WrappedKineticThemePack(
    val id: String,
    val primaryBg: Color,
    val secondaryPop: Color,
    val accentLime: Color,
    val cardCream: Color,
    val inkBlack: Color,
    val marqueeLines: List<String>,
    val surpriseTitles: List<String>,
    val wittyVerdict: String,
    val mascotMood: BounzyMood
)

object WrappedKineticDirector {

    fun buildThemePackForSlide(
        slideIndex: Int,
        data: BounzeReplayData
    ): WrappedKineticThemePack {
        val topArtist = data.topArtists.firstOrNull()?.first?.uppercase() ?: "YOUR FAVORITES"
        val topSong = data.topTracks.firstOrNull()?.first?.title?.uppercase() ?: "TOP ANTHEM"
        val mins = data.totalMinutes.coerceAtLeast(1)
        val hours = (mins / 60).coerceAtLeast(1)
        val plays = data.totalPlays.coerceAtLeast(1)
        val uniqueCount = data.uniqueTracksCount.coerceAtLeast(1)

        val verdict = when {
            mins >= 18_000 -> "Speakers never got a day off."
            mins >= 8_000 -> "Soundtrack stayed on from sunrise to midnight."
            plays >= 1_200 -> "When a hook hits, you run it back immediately."
            uniqueCount >= 180 -> "Zero comfort zone. Pure discovery energy."
            else -> "Tight rotation, zero skips, all favorites."
        }

        val packs = listOf(
            WrappedKineticThemePack(
                id = "minutes_slam",
                primaryBg = Color(0xFFCCFF00),
                secondaryPop = Color(0xFFFF4D9E),
                accentLime = Color(0xFF7CD4FF),
                cardCream = Color(0xFFFFFBF0),
                inkBlack = Color(0xFF111111),
                marqueeLines = listOf(
                    "$mins MINUTES LOGGED  /  $hours HOURS ON AIR  /  $plays PLAYS  /  ",
                    "LOUDER THAN EVER  /  REPLAY ${data.yearLabel}  /  PURE ROTATION  /  "
                ),
                surpriseTitles = listOf("HOLD EVERYTHING", "YOU REALLY LISTENED", "$mins MINUTES STRONG"),
                wittyVerdict = verdict,
                mascotMood = BounzyMood.REPLAY_HYPE_REVEAL
            ),
            WrappedKineticThemePack(
                id = "anthem_drop",
                primaryBg = Color(0xFFFF4D9E),
                secondaryPop = Color(0xFFFFD84D),
                accentLime = Color(0xFFCCFF00),
                cardCream = Color(0xFFFFFBF0),
                inkBlack = Color(0xFF111111),
                marqueeLines = listOf(
                    "#1 OBSESSION  /  $topSong  /  ON INFINITE LOOP  /  ",
                    "ZERO SKIPS ALLOWED  /  MAIN CHARACTER TRACK  /  "
                ),
                surpriseTitles = listOf("THE ONE SONG", "YOU COULD NOT STOP", topSong.take(26)),
                wittyVerdict = "Every time this came on, volume went straight up.",
                mascotMood = BounzyMood.EUROVISION_STAGE_DIVA
            ),
            WrappedKineticThemePack(
                id = "top_five_zine",
                primaryBg = Color(0xFF7CD4FF),
                secondaryPop = Color(0xFFCCFF00),
                accentLime = Color(0xFFFF4D9E),
                cardCream = Color(0xFFFFFBF0),
                inkBlack = Color(0xFF111111),
                marqueeLines = listOf(
                    "HEAVY ROTATION  /  TOP TRACKS  /  CERTIFIED CLASSICS  /  ",
                    "SIDE A TO SIDE B  /  PLAYLIST HALL OF FAME  /  "
                ),
                surpriseTitles = listOf("YOUR TOP FIVE", "NO FILLER TRACKS", "PLAYED TO PERFECTION"),
                wittyVerdict = "Five tracks that defined the entire timeline.",
                mascotMood = BounzyMood.KPOP_LIGHTSTICK_WAVE
            ),
            WrappedKineticThemePack(
                id = "artist_crown",
                primaryBg = Color(0xFFFFD84D),
                secondaryPop = Color(0xFFC7B8FF),
                accentLime = Color(0xFFFF4D9E),
                cardCream = Color(0xFFFFFBF0),
                inkBlack = Color(0xFF111111),
                marqueeLines = listOf(
                    "HEADLINER  /  $topArtist  /  FRONT ROW ENERGY  /  ",
                    "FAN CLUB PRESIDENT  /  TOP ARTISTS  /  "
                ),
                surpriseTitles = listOf("HEADLINER ALERT", "FRONT ROW ALWAYS", topArtist.take(26)),
                wittyVerdict = "If there was a concert tonight, you already know every lyric.",
                mascotMood = BounzyMood.CHAMPION_TROPHY_HOIST
            ),
            WrappedKineticThemePack(
                id = "audio_aura",
                primaryBg = Color(0xFFC7B8FF),
                secondaryPop = Color(0xFFCCFF00),
                accentLime = Color(0xFFFF9F68),
                cardCream = Color(0xFFFFFBF0),
                inkBlack = Color(0xFF111111),
                marqueeLines = listOf(
                    "SONIC DNA  /  COLOR FREQUENCY  /  MOOD SIGNATURE  /  ",
                    "AFTER HOURS TO SUNRISE  /  YOUR SOUND SPECTRUM  /  "
                ),
                surpriseTitles = listOf("YOUR AUDIO AURA", "COLOR OF YOUR SOUND", "PURE FREQUENCY"),
                wittyVerdict = "Bold hooks, late-night energy, unmistakable taste.",
                mascotMood = BounzyMood.SYNTHWAVE_CRUISE
            ),
            WrappedKineticThemePack(
                id = "persona_card",
                primaryBg = Color(0xFFFF9F68),
                secondaryPop = Color(0xFF7CD4FF),
                accentLime = Color(0xFFCCFF00),
                cardCream = Color(0xFFFFFBF0),
                inkBlack = Color(0xFF111111),
                marqueeLines = listOf(
                    "LISTENER PROFILE  /  PEAK HOUR  /  SIGNATURE STYLE  /  ",
                    "CERTIFIED ARCHETYPE  /  REPLAY EDITION  /  "
                ),
                surpriseTitles = listOf("WHO YOU WERE", "THE VERDICT IS IN", data.personaTitle.uppercase().take(26)),
                wittyVerdict = data.personaTagline.ifBlank { verdict },
                mascotMood = BounzyMood.REPLAY_CROWN_FLEX
            ),
            WrappedKineticThemePack(
                id = "radar_vault",
                primaryBg = Color(0xFF8CFF9B),
                secondaryPop = Color(0xFFFF4D9E),
                accentLime = Color(0xFFFFD84D),
                cardCream = Color(0xFFFFFBF0),
                inkBlack = Color(0xFF111111),
                marqueeLines = listOf(
                    "$uniqueCount TRACKS EXPLORED  /  VAULT STATS  /  DEEP CUTS  /  ",
                    "CRATE DIGGER ARCHIVE  /  EVERY DISCOVERY COUNTS  /  "
                ),
                surpriseTitles = listOf("VAULT CHECK", "DEEP CUT RADAR", "$uniqueCount UNIQUE TRACKS"),
                wittyVerdict = "Always finding the next obsession before everyone else.",
                mascotMood = BounzyMood.VINYL_RECORD_COLLECTOR
            ),
            WrappedKineticThemePack(
                id = "collector_finale",
                primaryBg = Color(0xFFFFD23F),
                secondaryPop = Color(0xFFFF4D6D),
                accentLime = Color(0xFFCCFF00),
                cardCream = Color(0xFFFFFBF0),
                inkBlack = Color(0xFF111111),
                marqueeLines = listOf(
                    "COLLECTOR POSTER  /  SAVE & SHARE  /  REPLAY ${data.yearLabel}  /  ",
                    "PNG POSTER  /  ANIMATED REEL  /  AUTO PLAYLISTS  /  "
                ),
                surpriseTitles = listOf("COLLECTOR EDITION", "READY TO DROP", "FLEX YOUR REPLAY"),
                wittyVerdict = "Save the poster, share the reel, and lock in your playlists.",
                mascotMood = BounzyMood.FESTIVAL_CONFETTI_CANNON
            )
        )
        return packs[slideIndex.coerceIn(0, packs.lastIndex)]
    }
}

@Composable
fun WrappedKineticBackdropLayer(
    pack: WrappedKineticThemePack,
    slideIndex: Int,
    wavePhase: Float,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "kinetic_backdrop")
    val marqueeShift by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "kinetic_marquee"
    )
    val stickerPulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "kinetic_pulse"
    )

    Box(modifier = modifier.fillMaxSize().clipToBounds()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 28.dp.toPx()
            var y = step * 0.5f
            var r = 0
            while (y < size.height) {
                var x = if (r % 2 == 0) step * 0.5f else step
                while (x < size.width) {
                    drawCircle(
                        color = pack.inkBlack.copy(alpha = 0.08f),
                        radius = 2.0.dp.toPx(),
                        center = Offset(x, y)
                    )
                    x += step
                }
                y += step
                r++
            }

            val starR = (26f + stickerPulse * 8f).dp.toPx()
            val c1 = Offset(size.width * 0.88f, size.height * 0.22f)
            rotate(degrees = wavePhase * 22f, pivot = c1) {
                val p = Path()
                for (i in 0 until 16) {
                    val rad = if (i % 2 == 0) starR else starR * 0.46f
                    val a = i * PI / 8.0
                    val px = c1.x + (cos(a) * rad).toFloat()
                    val py = c1.y + (sin(a) * rad).toFloat()
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
                drawPath(p, pack.secondaryPop)
                drawPath(p, pack.inkBlack, style = Stroke(2.6.dp.toPx(), join = StrokeJoin.Round))
            }

            val c2 = Offset(size.width * 0.12f, size.height * 0.78f)
            val sq = (32f + stickerPulse * 6f).dp.toPx()
            rotate(degrees = -14f + sin(wavePhase) * 9f, pivot = c2) {
                val tl = Offset(c2.x - sq * 0.5f, c2.y - sq * 0.5f)
                drawRoundRect(pack.inkBlack, tl + Offset(4.dp.toPx(), 4.dp.toPx()), Size(sq, sq), CornerRadius(8.dp.toPx()))
                drawRoundRect(pack.accentLime, tl, Size(sq, sq), CornerRadius(8.dp.toPx()))
                drawRoundRect(pack.inkBlack, tl, Size(sq, sq), CornerRadius(8.dp.toPx()), style = Stroke(2.6.dp.toPx()))
            }

            val c3 = Offset(size.width * 0.86f, size.height * 0.76f)
            val rad3 = (22f + stickerPulse * 5f).dp.toPx()
            drawCircle(pack.inkBlack, rad3, c3 + Offset(3.5.dp.toPx(), 3.5.dp.toPx()))
            drawCircle(pack.cardCream, rad3, c3)
            drawCircle(pack.inkBlack, rad3, c3, style = Stroke(2.6.dp.toPx()))
            drawCircle(pack.secondaryPop, rad3 * 0.38f, c3)
        }

        WrappedBrutalMarqueeRibbon(
            text = pack.marqueeLines.firstOrNull().orEmpty(),
            bgColor = pack.inkBlack,
            textColor = pack.accentLime,
            borderColor = pack.inkBlack,
            rotationDeg = if (slideIndex % 2 == 0) -2.4f else 2.2f,
            shift = marqueeShift,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 86.dp)
        )

        WrappedBrutalMarqueeRibbon(
            text = pack.marqueeLines.getOrElse(1) { pack.marqueeLines.firstOrNull().orEmpty() },
            bgColor = pack.secondaryPop,
            textColor = pack.inkBlack,
            borderColor = pack.inkBlack,
            rotationDeg = if (slideIndex % 2 == 0) 2.2f else -2.4f,
            shift = 1f - marqueeShift,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp)
        )
    }
}

@Composable
fun WrappedBrutalMarqueeRibbon(
    text: String,
    bgColor: Color,
    textColor: Color,
    borderColor: Color,
    rotationDeg: Float,
    shift: Float,
    modifier: Modifier = Modifier
) {
    val repeated = remember(text) { text.repeat(5) }
    val tokens = LocalOrngTokens.current
    Box(
        modifier = modifier
            .fillMaxWidth(1.25f)
            .rotate(rotationDeg)
            .background(bgColor)
            .border(2.2.dp, borderColor)
            .padding(vertical = 5.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = repeated,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 10.sp,
                letterSpacing = 1.6.sp
            ),
            color = textColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.graphicsLayer {
                translationX = -(shift * 320f)
            }
        )
    }
}

@Composable
fun WrappedKineticHeadlineBanner(
    pack: WrappedKineticThemePack,
    slideIndex: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    var phraseIdx by remember(slideIndex) { mutableIntStateOf(0) }
    val slamScale = remember(slideIndex) { Animatable(0.76f) }

    LaunchedEffect(slideIndex) {
        slamScale.snapTo(0.76f)
        slamScale.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium))
        while (pack.surpriseTitles.size > 1) {
            delay(1850L)
            phraseIdx = (phraseIdx + 1) % pack.surpriseTitles.size
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = slamScale.value
                scaleY = slamScale.value
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.padding(end = 4.dp, bottom = 4.dp)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 4.dp, y = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(pack.inkBlack)
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(pack.cardCream)
                    .border(2.6.dp, pack.inkBlack, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BounzeMascotCanvas(
                    mood = pack.mascotMood,
                    accentColor = pack.accentLime,
                    secondaryColor = pack.secondaryPop,
                    stableBodyColor = true,
                    modifier = Modifier.size(46.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AnimatedContent(
                        targetState = pack.surpriseTitles.getOrElse(phraseIdx) { pack.surpriseTitles.first() },
                        transitionSpec = {
                            (slideInVertically(tween(260)) { it / 2 } + fadeIn(tween(220))) togetherWith
                                (slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(180)))
                        },
                        label = "kinetic_title_swap"
                    ) { headline ->
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            ),
                            color = pack.inkBlack
                        )
                    }
                    Text(
                        text = pack.wittyVerdict,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = pack.inkBlack.copy(alpha = 0.78f)
                    )
                }
            }
        }
    }
}
