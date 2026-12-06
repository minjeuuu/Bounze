package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.data.TrackEntity
import com.example.orng.party.BounzeFastThrowEngine
import com.example.orng.party.BounzeNearbyPeer
import com.example.orng.system.ImportedBounzePack
import com.example.orng.system.LocalTrackLrcSharer
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * BOUNZE! IT — Ultra-Fast Instant Track Throw & Complete Tag + Art + LRC Dropper!
 *
 * Swipe/Flick the vinyl track card UPWARD to bounce the complete fully-tagged audio file
 * (with embedded ID3v2.3 / FLAC tags + Cover Art + Synced LRC) straight to a nearby friend
 * over Wi-Fi in < 0.3 seconds, OR tap 1-Click Share Audio+LRC / .bounzepack!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeDropModalScreen(
    track: TrackEntity?,
    lrcText: String,
    translationText: String,
    lrcOffsetMs: Long,
    defaultDisplayName: String,
    onImportedTrack: (ImportedBounzePack) -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val dropState by BounzeFastThrowEngine.state.collectAsState()

    var activeTab by remember { mutableIntStateOf(if (track != null && LocalTrackLrcSharer.isLocalShareableTrack(track)) 0 else 1) }
    var selectedPeer by remember { mutableStateOf<BounzeNearbyPeer?>(null) }
    var manualEndpoint by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf(defaultDisplayName.ifBlank { "Bounzer" }) }
    val dragOffsetY = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        BounzeFastThrowEngine.setOnTrackCaught { pack ->
            onImportedTrack(pack)
            onShowToast("BOUNZE CAUGHT! Saved ${pack.title} + tags + synced LRC!")
        }
        BounzeFastThrowEngine.startNearbyRadar(displayName)
    }

    LaunchedEffect(dropState.nearbyPeers) {
        if (selectedPeer == null && dropState.nearbyPeers.isNotEmpty()) {
            selectedPeer = dropState.nearbyPeers.first()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            BounzeFastThrowEngine.stopAll()
        }
    }

    val pulseInf = rememberInfiniteTransition(label = "bounze_drop_radar")
    val radarPhase by pulseInf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700), RepeatMode.Restart),
        label = "radar_wave"
    )

    fun performLaunchBounce() {
        val t = track ?: run {
            onShowToast("Pick a local track to bounce!")
            return
        }
        if (!LocalTrackLrcSharer.isLocalShareableTrack(t)) {
            onShowToast("Download or pick a local audio file first!")
            return
        }
        val peer = selectedPeer
        val parsedManual = manualEndpoint.trim().takeIf { it.contains(":") }?.let { raw ->
            val clean = raw.removePrefix("http://").removePrefix("https://").substringBefore("/")
            val host = clean.substringBefore(":")
            val port = clean.substringAfter(":").toIntOrNull()
            if (host.isNotBlank() && port != null && port in 1..65535) host to port else null
        }

        val targetPair = when {
            peer != null -> peer.ip to peer.port
            parsedManual != null -> parsedManual
            else -> null
        }

        scope.launch {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            // Elastic upward launch animation!
            dragOffsetY.animateTo(-420f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
            if (targetPair != null) {
                val res = BounzeFastThrowEngine.throwTrackToEndpoint(
                    context = context,
                    targetIp = targetPair.first,
                    targetPort = targetPair.second,
                    track = t,
                    lrcText = lrcText,
                    translationText = translationText,
                    offsetMs = lrcOffsetMs
                )
                res.onSuccess { onShowToast(it) }
                    .onFailure { onShowToast(it.message ?: "Could not reach peer") }
            } else {
                // No Wi-Fi peer open? Launch instant system Share Sheet with complete embedded tags + cover art + LRC!
                val res = LocalTrackLrcSharer.shareTrackAndLrcFiles(
                    context = context,
                    track = t,
                    lrcText = lrcText,
                    offsetMs = lrcOffsetMs
                )
                res.onSuccess { onShowToast(it) }
                    .onFailure { onShowToast(it.message ?: "Share failed") }
            }
            dragOffsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.palette.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFCCFF00))
                            .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(22.dp))
                    }
                    Column {
                        Text(
                            text = "BOUNZE! IT",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink
                        )
                        Text(
                            text = "INSTANT AUDIO + FULL TAGS + ART + LRC",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = tokens.palette.inkMuted
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF111111))
                        .border(2.dp, tokens.palette.ink, CircleShape)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color(0xFFCCFF00), modifier = Modifier.size(20.dp))
                }
            }

            // Mode Switcher: SEND BOUNZE vs CATCH BOUNZE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    0 to "BOUNZE SEND",
                    1 to "CATCH BOUNZE"
                ).forEach { (idx, label) ->
                    val sel = activeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (sel) (if (idx == 0) Color(0xFFCCFF00) else Color(0xFF7CD4FF)) else tokens.palette.surface)
                            .border(2.4.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                            .clickable {
                                activeTab = idx
                                if (idx == 1 && !dropState.isCatchingMode) {
                                    BounzeFastThrowEngine.startCatchMode(context, displayName)
                                }
                            }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (idx == 0) Icons.Rounded.ArrowUpward else Icons.Rounded.Radar,
                                contentDescription = null,
                                tint = if (sel) Color(0xFF111111) else tokens.palette.ink,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = if (sel) Color(0xFF111111) else tokens.palette.ink
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (activeTab == 0) {
                    // ==================== SEND / FLICK-TO-BOUNZE MODE ====================
                    val isShareable = LocalTrackLrcSharer.isLocalShareableTrack(track)

                    // Nearby Wi-Fi Radar Strip
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF131622))
                            .border(2.5.dp, Color(0xFF111111), RoundedCornerShape(18.dp))
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.WifiTethering, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(18.dp))
                                    Text(
                                        text = if (dropState.nearbyPeers.isEmpty()) "SCANNING WI-FI FOR CATCHERS..." else "${dropState.nearbyPeers.size} NEARBY FRIEND(S) READY!",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = Color(0xFFCCFF00)
                                    )
                                }
                            }

                            if (dropState.nearbyPeers.isEmpty()) {
                                Text(
                                    text = "Tell your friend to tap CATCH BOUNZE on the same Wi-Fi/hotspot — OR swipe up right now to instant-share via Quick Share / Nearby Share!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1)
                                )
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    dropState.nearbyPeers.forEach { peer ->
                                        val isPicked = selectedPeer?.id == peer.id
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (isPicked) Color(0xFFCCFF00) else Color(0xFF23283B))
                                                .border(2.dp, if (isPicked) Color.White else Color(0xFF7CD4FF), RoundedCornerShape(14.dp))
                                                .clickable { selectedPeer = peer }
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            BounzeMascotCanvas(
                                                mood = runCatching { BounzyMood.valueOf(peer.moodKey) }.getOrDefault(BounzyMood.UPBEAT_PARTY_JUMP),
                                                accentColor = Color(0xFFFFD84D),
                                                secondaryColor = Color(0xFFFF4D9E),
                                                stableBodyColor = true,
                                                modifier = Modifier.size(30.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = peer.name,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                                    color = if (isPicked) Color(0xFF111111) else Color.White
                                                )
                                                Text(
                                                    text = peer.ip,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp),
                                                    color = if (isPicked) Color(0xFF282433) else Color(0xFF7CD4FF)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // SWIPE-UP SPRING LAUNCHER TRACK CARD!
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset { IntOffset(0, dragOffsetY.value.roundToInt()) }
                            .pointerInput(track?.id, selectedPeer?.id, manualEndpoint) {
                                detectVerticalDragGestures(
                                    onVerticalDrag = { _, dragAmount ->
                                        scope.launch {
                                            val next = (dragOffsetY.value + dragAmount).coerceIn(-240f, 36f)
                                            dragOffsetY.snapTo(next)
                                        }
                                    },
                                    onDragEnd = {
                                        if (dragOffsetY.value < -85f) {
                                            performLaunchBounce()
                                        } else {
                                            scope.launch {
                                                dragOffsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch {
                                            dragOffsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                        }
                                    }
                                )
                            }
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFFFFFBF0))
                            .border(3.dp, Color(0xFF111111), RoundedCornerShape(22.dp))
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Swipe-up prompt pill
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFF111111))
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (selectedPeer != null) "FLICK UP TO BOUNZE TO ${selectedPeer!!.name.uppercase()}!" else "FLICK UP TO BOUNZE NOW!",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 10.sp
                                    ),
                                    color = Color(0xFFCCFF00)
                                )
                            }

                            if (track != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    GenerativeAlbumCover(track = track, size = 72.dp, cornerRadius = 14.dp)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = Color(0xFF111111),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${track.artist} / ${track.album}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF334155),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.technicalBadge,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold),
                                            color = Color(0xFF0F172A),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Complete Bundle Payload Checklist!
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        Triple(if (isShareable) "LOSSLESS/ORIGINAL AUDIO" else "LOCAL FILE REQUIRED", isShareable, Color(0xFFCCFF00)),
                                        Triple("COMPLETE TAGS (ID3/FLAC)", isShareable, Color(0xFF7CD4FF)),
                                        Triple("COVER ART EMBEDDED", isShareable, Color(0xFFFFD84D)),
                                        Triple(if (lrcText.isNotBlank()) "SYNCED .LRC INCLUDED" else "NO LRC YET", lrcText.isNotBlank(), Color(0xFFFF9DE2))
                                    ).forEach { (txt, ok, bg) ->
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (ok) bg else Color(0xFFE2E8F0))
                                                .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = if (ok) Color(0xFF111111) else Color(0xFF64748B),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = txt,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 9.5.sp
                                                ),
                                                color = Color(0xFF111111)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "Play or pick any local track from your Library to BOUNZE it with full tags, cover art & synced LRC!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF334155),
                                    textAlign = TextAlign.Center
                                )
                            }

                            if (dropState.isTransferring) {
                                LinearProgressIndicator(
                                    progress = { dropState.transferProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                    color = Color(0xFFFF4D9E),
                                    trackColor = Color(0xFF111111)
                                )
                            }
                            if (dropState.transferStatus.isNotBlank()) {
                                Text(
                                    text = dropState.transferStatus,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // 1-Tap Instant Actions Row
                    if (track != null && isShareable) {
                        BrutalMechanicalButton(
                            onClick = { performLaunchBounce() },
                            containerColor = Color(0xFFCCFF00),
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 14.dp, horizontal = 14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                                Text(
                                    text = if (selectedPeer != null) "INSTANT WI-FI BOUNZE TO ${selectedPeer!!.name.uppercase()}" else "BOUNZE TAGGED AUDIO + SYNCED .LRC",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFF111111),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BrutalMechanicalButton(
                                onClick = {
                                    scope.launch {
                                        val res = LocalTrackLrcSharer.shareTrackAndLrcFiles(context, track, lrcText, lrcOffsetMs)
                                        res.onSuccess { onShowToast(it) }.onFailure { onShowToast(it.message ?: "Failed") }
                                    }
                                },
                                containerColor = Color(0xFF7CD4FF),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "AUDIO + .LRC",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = Color(0xFF111111),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            BrutalMechanicalButton(
                                onClick = {
                                    scope.launch {
                                        val res = LocalTrackLrcSharer.sharePortableBounzePack(context, track, lrcText, translationText, lrcOffsetMs)
                                        res.onSuccess { onShowToast(it) }.onFailure { onShowToast(it.message ?: "Failed") }
                                    }
                                },
                                containerColor = Color(0xFFFF9DE2),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                    Text(
                                        text = ".BOUNZEPACK",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = Color(0xFF111111),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Optional direct IP:PORT override if Wi-Fi isolates UDP broadcast
                        OutlinedTextField(
                            value = manualEndpoint,
                            onValueChange = { manualEndpoint = it },
                            singleLine = true,
                            label = { Text("Direct Friend IP:PORT (optional)", fontFamily = tokens.monoFont, fontSize = 11.sp) },
                            placeholder = { Text("192.168.1.20:49182", fontFamily = tokens.monoFont) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = tokens.palette.ink,
                                unfocusedBorderColor = tokens.palette.borderColor,
                                focusedTextColor = tokens.palette.ink,
                                unfocusedTextColor = tokens.palette.ink
                            )
                        )
                    }
                } else {
                    // ==================== CATCH BOUNZE RADAR MODE ====================
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF131622))
                            .border(3.dp, Color(0xFFCCFF00), RoundedCornerShape(22.dp))
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(156.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val maxR = size.minDimension * 0.48f
                                    for (ring in 0..2) {
                                        val p = (radarPhase + ring * 0.33f) % 1f
                                        drawCircle(
                                            color = Color(0xFFCCFF00).copy(alpha = (1f - p) * 0.72f),
                                            radius = maxR * (0.28f + p * 0.72f),
                                            center = Offset(size.width * 0.5f, size.height * 0.5f),
                                            style = Stroke(width = 3.2f)
                                        )
                                    }
                                }
                                BounzeMascotCanvas(
                                    mood = if (dropState.lastCaughtTrackTitle.isNotBlank()) BounzyMood.CROWN_CHAMPION else BounzyMood.UPBEAT_PARTY_JUMP,
                                    accentColor = Color(0xFFFFD84D),
                                    secondaryColor = Color(0xFFFF4D9E),
                                    stableBodyColor = true,
                                    modifier = Modifier.size(84.dp)
                                )
                            }

                            Text(
                                text = if (dropState.isCatchingMode) "RADAR OPEN — READY TO CATCH!" else "TAP BELOW TO OPEN CATCH RADAR",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFFCCFF00),
                                textAlign = TextAlign.Center
                            )

                            if (dropState.myEndpoint.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF23283B))
                                        .border(1.8.dp, Color(0xFF7CD4FF), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "DIRECT ADDRESS: ${dropState.myEndpoint}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = Color(0xFF7CD4FF)
                                    )
                                }
                            }

                            Text(
                                text = "Caught audio files arrive with complete embedded tags, cover art, and synced .lrc — automatically imported straight into your BOUNZE! Library.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1),
                                textAlign = TextAlign.Center
                            )

                            if (dropState.isTransferring) {
                                LinearProgressIndicator(
                                    progress = { dropState.transferProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                    color = Color(0xFFCCFF00),
                                    trackColor = Color(0xFF23283B)
                                )
                            }

                            if (dropState.transferStatus.isNotBlank()) {
                                Text(
                                    text = dropState.transferStatus,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFFFFD84D),
                                    textAlign = TextAlign.Center
                                )
                            }

                            BrutalMechanicalButton(
                                onClick = {
                                    if (dropState.isCatchingMode) {
                                        BounzeFastThrowEngine.stopCatchMode()
                                    } else {
                                        BounzeFastThrowEngine.startCatchMode(context, displayName)
                                    }
                                },
                                containerColor = if (dropState.isCatchingMode) Color(0xFFFF6B6B) else Color(0xFFCCFF00),
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(vertical = 13.dp)
                            ) {
                                Text(
                                    text = if (dropState.isCatchingMode) "STOP CATCH RADAR" else "OPEN CATCH RADAR",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
