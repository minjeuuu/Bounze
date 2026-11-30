package com.example.orng.ui

import android.app.Activity
import android.app.PictureInPictureParams
import android.os.Build
import android.util.Rational
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.NativeStreamSessionState
import com.example.orng.audio.AudioTelemetry
import com.example.orng.online.AdFreeYouTubeVideoStage
import com.example.orng.online.BounzeOnlineService
import com.example.orng.online.OnlineRadioStation
import com.example.orng.online.YtMusicItem
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Android 8+ / Android 12+ Native Picture-in-Picture launcher for BOUNZE! streams.
 */
object NativePictureInPictureHelper {
    fun enterNativePiP(activity: Activity?, aspectWidth: Int = 16, aspectHeight: Int = 9): Boolean {
        if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            val builder = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(aspectWidth.coerceAtLeast(1), aspectHeight.coerceAtLeast(1)))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                builder.setAutoEnterEnabled(true)
                builder.setSeamlessResizeEnabled(true)
            }
            activity.enterPictureInPictureMode(builder.build())
            true
        }.getOrDefault(false)
    }
}

private data class StreamReactionBurst(
    val id: String = UUID.randomUUID().toString(),
    val icon: ImageVector,
    val iconTint: Color,
    val badgeBg: Color,
    val horizontalBias: Float,
    val swayPx: Float,
    val targetRotationDeg: Float
)

/**
 * Complete Neo-Brutalist Native Stream Theater Overlay for BOUNZE!:
 * - Embeds the pure native Media3 ExoPlayer (`AdFreeYouTubeVideoStage`) with fullscreen & gestures.
 * - Live 24-bar animated spectrum driven by Bounze's `AudioTelemetry`.
 * - Pure vector icon reaction bursts (zero emojis), instant Previous/Next stream switching,
 *   Up-Next Queue rail, and 1-tap Offline HD Download.
 */
@Composable
fun NativeStreamTheaterOverlay(
    session: NativeStreamSessionState,
    telemetry: AudioTelemetry,
    isPlayingAudio: Boolean,
    onSelectStream: (YtMusicItem) -> Unit,
    onNextStream: () -> Unit,
    onPreviousStream: () -> Unit,
    onDownloadVideo: (String) -> Unit,
    onEnterPiP: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()
    val reactions = remember { mutableStateListOf<StreamReactionBurst>() }
    val activeItem = session.activeItem
    val activeVid = session.activeVideoId ?: activeItem?.videoId

    fun fireReaction(icon: ImageVector, iconTint: Color, badgeBg: Color) {
        val burst = StreamReactionBurst(
            icon = icon,
            iconTint = iconTint,
            badgeBg = badgeBg,
            horizontalBias = Random.nextFloat().coerceIn(0.12f, 0.88f),
            swayPx = Random.nextFloat() * 54f - 27f,
            targetRotationDeg = Random.nextFloat() * 34f - 17f
        )
        reactions.add(burst)
        scope.launch {
            delay(1_900L)
            reactions.remove(burst)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.palette.bg),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. TOP THEATER CONSOLE HEADER
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OrngPillBadge(
                        text = "NATIVE THEATER",
                        bgColor = Color(0xFFCCFF00),
                        contentColor = Color(0xFF111111),
                        useMono = true
                    )
                    OrngPillBadge(
                        text = "ZERO WEBVIEW",
                        bgColor = Color(0xFF7CD4FF),
                        contentColor = Color(0xFF111111),
                        useMono = true
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFFD84D))
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            .bouncyClick { onEnterPiP() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.PictureInPictureAlt,
                            contentDescription = "Picture in Picture",
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.palette.surface)
                            .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                            .bouncyClick { onClose() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Close Theater",
                            tint = tokens.palette.ink,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // 2. PURE NATIVE EXOPLAYER STAGE + FLOATING VECTOR ICON BURSTS
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                AdFreeYouTubeVideoStage(
                    videoId = activeVid,
                    directVideoUrl = session.resolvedStreams?.videoStreamUrl,
                    trackTitle = activeItem?.title ?: session.resolvedStreams?.title ?: "Bounze Native Stream",
                    trackArtist = activeItem?.artist ?: session.resolvedStreams?.artist ?: "Bounze",
                    onCloseVideo = onClose,
                    onDownloadVideo = onDownloadVideo,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                )

                // Floating pure vector icon badges over stage
                Box(modifier = Modifier.matchParentSize()) {
                    reactions.forEach { burst ->
                        AnimatedReactionParticle(
                            burst = burst,
                            modifier = Modifier.align(Alignment.BottomEnd)
                        )
                    }
                }
            }
        }

        // 3. LIVE SPECTRUM + TRACK ACTION DECK
        item {
            Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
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
                        .border(2.4.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeItem?.title ?: session.resolvedStreams?.title ?: "Ready to Stream",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(activeItem?.artist ?: session.resolvedStreams?.artist ?: "Bounze Native")
                                    val variants = session.resolvedStreams?.videoVariants.orEmpty()
                                    if (variants.isNotEmpty()) {
                                        append(" · MAX ${variants.first().label}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = tokens.palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TheaterReactionButton(
                                icon = Icons.Rounded.Favorite,
                                tint = Color(0xFF111111),
                                bgColor = Color(0xFFFF6B8B)
                            ) {
                                fireReaction(Icons.Rounded.Favorite, Color(0xFF111111), Color(0xFFFF6B8B))
                            }
                            TheaterReactionButton(
                                icon = Icons.Rounded.LocalFireDepartment,
                                tint = Color(0xFF111111),
                                bgColor = Color(0xFFFFB547)
                            ) {
                                fireReaction(Icons.Rounded.LocalFireDepartment, Color(0xFF111111), Color(0xFFFFB547))
                            }
                            TheaterReactionButton(
                                icon = Icons.Rounded.Bolt,
                                tint = Color(0xFF111111),
                                bgColor = Color(0xFFCCFF00)
                            ) {
                                fireReaction(Icons.Rounded.Bolt, Color(0xFF111111), Color(0xFFCCFF00))
                            }
                        }
                    }

                    // Live moving 24-bar Neo-Brutalist spectrum visualizer
                    LiveNeoBrutalSpectrumBar(
                        telemetry = telemetry,
                        active = isPlayingAudio || session.isTheaterOpen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BrutalMechanicalButton(
                            onClick = onPreviousStream,
                            containerColor = tokens.palette.surface2,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 9.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                                Text(
                                    "PREV STREAM",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                    color = tokens.palette.ink
                                )
                            }
                        }

                        BrutalMechanicalButton(
                            onClick = onNextStream,
                            containerColor = Color(0xFFCCFF00),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 9.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "NEXT STREAM",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                    color = Color(0xFF111111)
                                )
                                Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                            }
                        }

                        if (!activeVid.isNullOrBlank()) {
                            BrutalMechanicalButton(
                                onClick = { onDownloadVideo(activeVid) },
                                containerColor = Color(0xFF7CD4FF),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = "Save Offline", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // 4. UP-NEXT NATIVE STREAM QUEUE RAIL
        if (session.streamQueue.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                        Text(
                            text = "UP NEXT QUEUE (${session.streamQueue.size})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = tokens.palette.ink
                        )
                    }
                    Text(
                        text = "INSTANT SWITCH",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp
                        ),
                        color = tokens.palette.inkMuted
                    )
                }
            }

            itemsIndexed(session.streamQueue, key = { idx, item -> "q_${item.videoId}_$idx" }) { idx, item ->
                val isActive = item.videoId == activeVid
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isActive) Color(0xFFCCFF00) else tokens.palette.surface)
                        .border(
                            width = if (isActive) 2.5.dp else 1.8.dp,
                            color = tokens.palette.ink,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .bouncyClick { onSelectStream(item) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF14151E))
                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                    ) {
                        if (item.thumbnailUrl.isNotBlank()) {
                            AsyncImage(
                                model = item.thumbnailUrl,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .background(Color(0xFF111111))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d", idx + 1),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 8.sp
                                ),
                                color = Color(0xFFCCFF00)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = if (isActive) Color(0xFF111111) else tokens.palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.artist}${if (item.durationSec > 0L) " · ${formatDurationMs(item.durationSec * 1000L)}" else ""}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = if (isActive) Color(0xFF282433) else tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isActive) {
                        OrngPillBadge(
                            text = "ON AIR",
                            bgColor = Color(0xFF111111),
                            contentColor = Color(0xFFCCFF00),
                            useMono = true
                        )
                    } else {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = "Play",
                            tint = tokens.palette.ink,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive Native Live Radio Console with animated digital frequency dial,
 * live ICY Now-Airing metadata banner, real latency ping indicator, and genre tuner.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NativeLiveRadioConsole(
    session: NativeStreamSessionState,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    onTuneStation: (OnlineRadioStation) -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()
    var selectedGenreTag by remember { mutableStateOf("all") }
    var stations by remember { mutableStateOf<List<OnlineRadioStation>>(emptyList()) }
    var loadingStations by remember { mutableStateOf(true) }

    fun loadStations(tag: String) {
        scope.launch {
            loadingStations = true
            stations = BounzeOnlineService.fetchLiveRadioStations(tag = tag)
            loadingStations = false
        }
    }

    LaunchedEffect(selectedGenreTag) {
        loadStations(selectedGenreTag)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. ANIMATED LIVE RADIO TUNER DECK
        item {
            val activeStation = session.activeRadioStation
            val icy = session.radioNowPlaying
            val health = session.streamHealth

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
                        .background(Color(0xFF12141E))
                        .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OrngPillBadge(
                                text = if (activeStation != null && isPlaying) "ON AIR" else "LIVE RADIO",
                                bgColor = if (activeStation != null && isPlaying) Color(0xFFFF3B5C) else Color(0xFFCCFF00),
                                contentColor = if (activeStation != null && isPlaying) Color.White else Color(0xFF111111),
                                useMono = true
                            )
                            if (health != null && health.isReachable) {
                                OrngPillBadge(
                                    text = "${health.latencyMs}MS · ${health.icyBitrateKbps.takeIf { it > 0 } ?: activeStation?.bitrateKbps ?: 128}K",
                                    bgColor = Color(0xFF7CD4FF),
                                    contentColor = Color(0xFF111111),
                                    useMono = true
                                )
                            }
                        }

                        if (activeStation != null) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFCCFF00))
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                    .bouncyClick { onTogglePlayPause() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play/Pause Radio",
                                    tint = Color(0xFF111111),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = activeStation?.name ?: "SELECT A GLOBAL STATION",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = icy?.let { "NOW AIRING: ${it.artist} — ${it.title}" }
                            ?: activeStation?.let { "${it.genre.uppercase()} · ${it.country} · ${it.bitrateKbps} kbps" }
                            ?: "30+ curated global streams + live ICY track detection",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFFCCFF00),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Animated Moving Analog Frequency Dial + Spectrum
                    AnimatedRadioFrequencyDial(
                        isPlaying = isPlaying && activeStation != null,
                        energy = telemetry.rms,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    )
                }
            }
        }

        // 2. GENRE PACK CHIPS
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BounzeOnlineService.radioGenrePacks.forEach { pack ->
                    val selected = selectedGenreTag == pack.tag
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(pack.accentHex) else tokens.palette.surface)
                            .border(
                                width = if (selected) 2.2.dp else 1.6.dp,
                                color = if (selected) Color(0xFF111111) else tokens.palette.borderColor,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .bouncyClick { selectedGenreTag = pack.tag }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = pack.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = if (selected) Color(0xFF111111) else tokens.palette.ink
                        )
                    }
                }
            }
        }

        // 3. LIVE STATION CARDS
        if (loadingStations) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFFCCFF00), strokeWidth = 3.dp)
                }
            }
        } else {
            items(stations, key = { it.id }) { station ->
                val isCurrent = session.activeRadioStation?.streamUrl == station.streamUrl
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isCurrent) Color(0xFFCCFF00) else tokens.palette.surface)
                        .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                        .bouncyClick { onTuneStation(station) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isCurrent) Color(0xFF111111) else Color(0xFF7CD4FF))
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Radio,
                            contentDescription = null,
                            tint = if (isCurrent) Color(0xFFCCFF00) else Color(0xFF111111),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = station.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = if (isCurrent) Color(0xFF111111) else tokens.palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${station.genre.uppercase()} · ${station.country} · ${station.bitrateKbps} KBPS",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = if (isCurrent) Color(0xFF282433) else tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Icon(
                        if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Tune",
                        tint = if (isCurrent) Color(0xFF111111) else tokens.palette.ink,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/**
 * Floating Neo-Brutalist Mini Stream Dock for switching back to the Native Theater at any time.
 */
@Composable
fun NativeFloatingMiniStreamBar(
    title: String,
    subtitle: String,
    coverUrl: String?,
    isPlaying: Boolean,
    isVideoMode: Boolean,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Box(modifier = modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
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
                .background(Color(0xFF141620))
                .border(2.4.dp, Color(0xFFCCFF00), RoundedCornerShape(16.dp))
                .bouncyClick { onExpand() }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1F2230))
                    .border(1.8.dp, Color(0xFFCCFF00), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (!coverUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = coverUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        if (isVideoMode) Icons.Rounded.OndemandVideo else Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = Color(0xFFCCFF00),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                    color = Color(0xFFCCFF00),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFFCCFF00))
                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                    .bouncyClick { onTogglePlayPause() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF7CD4FF))
                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                    .bouncyClick { onNext() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.SkipNext,
                    contentDescription = "Next Stream",
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveNeoBrutalSpectrumBar(
    telemetry: AudioTelemetry,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "spectrumPhase")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1_300, easing = LinearEasing)),
        label = "phase"
    )

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0E1018))
            .border(1.8.dp, Color(0xFF282C3D), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        val bars = 24
        val gap = 3.dp.toPx()
        val barWidth = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
        val bassBoost = telemetry.bass.coerceIn(0f, 1f)
        val midBoost = telemetry.mid.coerceIn(0f, 1f)
        val trebleBoost = telemetry.treble.coerceIn(0f, 1f)

        for (i in 0 until bars) {
            val norm = i.toFloat() / bars.toFloat()
            val bandEnergy = when {
                norm < 0.33f -> bassBoost
                norm < 0.66f -> midBoost
                else -> trebleBoost
            }
            val wave = if (active) {
                ((sin(phase + i * 0.52f) + 1f) * 0.5f) * (0.35f + bandEnergy * 0.65f)
            } else {
                0.14f
            }
            val barH = (size.height * wave.coerceIn(0.12f, 1f))
            val x = i * (barWidth + gap)
            val color = when {
                i % 3 == 0 -> Color(0xFFCCFF00)
                i % 3 == 1 -> Color(0xFF7CD4FF)
                else -> Color(0xFFFF9DE2)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, size.height - barH),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }
}

@Composable
private fun AnimatedRadioFrequencyDial(
    isPlaying: Boolean,
    energy: Float,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "radioDial")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2_800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dialDrift"
    )

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0A0B10))
            .border(1.8.dp, Color(0xFFCCFF00), RoundedCornerShape(10.dp))
    ) {
        val ticks = 36
        val step = size.width / ticks
        for (i in 1 until ticks) {
            val major = i % 4 == 0
            val tickH = if (major) size.height * 0.52f else size.height * 0.28f
            val x = i * step
            drawLine(
                color = if (major) Color(0xFFCBD5E1) else Color(0xFF475569),
                start = Offset(x, size.height),
                end = Offset(x, size.height - tickH),
                strokeWidth = if (major) 2.dp.toPx() else 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Animated live needle reacting to audio RMS energy
        val needleNorm = if (isPlaying) {
            (0.25f + drift * 0.5f + energy * 0.12f).coerceIn(0.08f, 0.92f)
        } else {
            0.5f
        }
        val needleX = size.width * needleNorm
        drawLine(
            color = Color(0xFFFF3B5C),
            start = Offset(needleX, 0f),
            end = Offset(needleX, size.height),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFFCCFF00),
            radius = 5.dp.toPx(),
            center = Offset(needleX, size.height * 0.22f)
        )
    }
}

@Composable
private fun TheaterReactionButton(
    icon: ImageVector,
    tint: Color,
    bgColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(2.dp, Color(0xFF111111), CircleShape)
            .bouncyClick { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun AnimatedReactionParticle(
    burst: StreamReactionBurst,
    modifier: Modifier = Modifier
) {
    var started by remember(burst.id) { mutableStateOf(false) }
    LaunchedEffect(burst.id) { started = true }

    val yShift by animateFloatAsState(
        targetValue = if (started) -235f else 0f,
        animationSpec = tween(1_800, easing = FastOutSlowInEasing),
        label = "burstY"
    )
    val xShift by animateFloatAsState(
        targetValue = if (started) burst.swayPx else 0f,
        animationSpec = tween(1_800, easing = FastOutSlowInEasing),
        label = "burstX"
    )
    val scale by animateFloatAsState(
        targetValue = if (started) 1.08f else 0.45f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "burstScale"
    )
    val rotation by animateFloatAsState(
        targetValue = if (started) burst.targetRotationDeg else 0f,
        animationSpec = tween(1_800, easing = FastOutSlowInEasing),
        label = "burstRot"
    )
    val alpha by animateFloatAsState(
        targetValue = if (started) 0f else 1f,
        animationSpec = tween(1_800, easing = LinearEasing),
        label = "burstAlpha"
    )

    Box(
        modifier = modifier
            .padding(end = (18 + burst.horizontalBias * 88).dp, bottom = 36.dp)
            .offset { IntOffset(xShift.roundToInt(), yShift.roundToInt()) }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = rotation
            }
            .alpha(alpha)
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(burst.badgeBg)
            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = burst.icon,
            contentDescription = null,
            tint = burst.iconTint,
            modifier = Modifier.size(18.dp)
        )
    }
}
