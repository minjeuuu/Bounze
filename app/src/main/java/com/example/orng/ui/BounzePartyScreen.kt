package com.example.orng.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import com.example.orng.party.BounzePartyEngine
import com.example.orng.party.BounzePartyMember
import com.example.orng.party.BounzePartyRole
import com.example.orng.party.BounzePartyState
import com.example.orng.system.ImportedBounzePack
import com.example.orng.system.LocalTrackLrcSharer
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch
import java.util.Locale

private val PARTY_MOOD_PICKS = listOf(
    "PARTY_JAM_HOST" to "JAM HOST",
        "PARTY_SYNC_DANCE" to "SYNC JAM",
        "PARTY_CROWD_WAVE" to "CROWD WAVE",
        "UPBEAT_PARTY_JUMP" to "PARTY",
    "DJ_SCRATCH" to "DJ DECK",
    "CROWN_CHAMPION" to "VIP",
    "SHADES_COOL" to "CHILL",
    "DRUMMER_BEAT" to "DRUMMER",
    "SINGING_KARAOKE" to "SINGER"
)

private val PARTY_REACTIONS = listOf(
    Triple("FIRE!", "#FF4D9E", Color(0xFFFF4D9E)),
    Triple("BASS DROP!", "#CCFF00", Color(0xFFCCFF00)),
    Triple("SING IT!", "#7CD4FF", Color(0xFF7CD4FF)),
    Triple("BOUNZE!", "#FFD84D", Color(0xFFFFD84D)),
    Triple("ENCORE!", "#C7B8FF", Color(0xFFC7B8FF))
)

private fun moodFromKey(key: String): BounzyMood =
    runCatching { BounzyMood.valueOf(key) }.getOrDefault(BounzyMood.UPBEAT_PARTY_JUMP)

/**
 * BOUNZE! PARTY | Real Live Collaborative Listening Jam Screen (like Spotify Jam, powered by BOUNZE!).
 * Supports responsive Phone stacked flow AND Tablet 2-Pane Editorial Split (>= 720dp),
 * Scannable QR Invites, Shared Live Queue, Live Bounzy Crew, Floating Reactions,
 * AND 1-Tap Local Track + Synced LRC File Sharing & Wi-Fi Receiving
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzePartyScreen(
    tracks: List<TrackEntity>,
    currentTrack: TrackEntity?,
    currentPositionMs: Long,
    isPlaying: Boolean,
    currentLrcText: String,
    currentLrcOffsetMs: Long,
    defaultDisplayName: String,
    onImportedSharedTrack: (ImportedBounzePack) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val partyState by BounzePartyEngine.state.collectAsState()

    var nickname by remember(defaultDisplayName) {
        mutableStateOf(defaultDisplayName.ifBlank { "Bounzer" })
    }
    var selectedMoodKey by remember { mutableStateOf("PARTY_JAM_HOST") }
    var joinInput by remember { mutableStateOf("") }
    var showAddTrackSheet by remember { mutableStateOf(false) }
    var trackFilter by remember { mutableStateOf("") }
    var isSavingHostTrack by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        BounzePartyEngine.startNearbyPartyDiscovery(context)
        onDispose {
            BounzePartyEngine.stopNearbyPartyDiscovery()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 720.dp
        val horizPad = if (isTablet) 24.dp else 14.dp

        if (partyState.role == BounzePartyRole.IDLE) {
            // LOBBY: Start a BOUNZE! Party OR Join a Friend's Party + Share Local Track + LRC Card
            val scrollState = rememberScrollState()
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1120.dp)
                        .verticalScroll(scrollState)
                        .padding(horizontal = horizPad, vertical = 14.dp)
                        .padding(bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Hero Banner with Official Dancing Bounzy Crew
                    Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 5.dp, y = 5.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(0xFF111111))
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(0xFFCCFF00))
                                .border(3.dp, Color(0xFF111111), RoundedCornerShape(22.dp))
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            BounzeMascotCanvas(
                                mood = moodFromKey(selectedMoodKey),
                                accentColor = Color(0xFFFFFBF0),
                                secondaryColor = Color(0xFFFF4D9E),
                                stableBodyColor = true,
                                modifier = Modifier.size(if (isTablet) 96.dp else 76.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                OrngPillBadge(
                                    text = "LIVE COLLABORATIVE JAM",
                                    bgColor = Color(0xFF111111),
                                    contentColor = Color(0xFFCCFF00),
                                    useMono = true
                                )
                                Text(
                                    text = "BOUNZE! PARTY",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFF111111)
                                )
                                Text(
                                    text = "Listen together in real time across ANY Wi-Fi, 4G, or 5G network worldwide! Share a live queue, send reactions, and stream tracks + synced LRC.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFF181A24)
                                )
                            }
                        }
                    }

                    // Profile Setup (Nickname + Bounzy Avatar Mood)
                    OrngCard(containerColor = tokens.palette.surface) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "YOUR PARTY PROFILE",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.ink
                            )
                            OutlinedTextField(
                                value = nickname,
                                onValueChange = { nickname = it.take(20) },
                                label = { Text("Nickname") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = tokens.palette.ink,
                                    unfocusedBorderColor = tokens.palette.borderColor,
                                    focusedTextColor = tokens.palette.ink,
                                    unfocusedTextColor = tokens.palette.ink
                                )
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                PARTY_MOOD_PICKS.forEach { (key, label) ->
                                    NeoBrutalOptionPill(
                                        label = label,
                                        selected = selectedMoodKey == key,
                                        selectedColor = Color(0xFFFFD84D),
                                        onClick = { selectedMoodKey = key }
                                    )
                                }
                            }
                        }
                    }

                    // Responsive 2-Column Host vs Join Cards on Tablet (Stacked on Phone)
                    val hostCard: @Composable (Modifier) -> Unit = { mod ->
                        OrngCard(containerColor = tokens.palette.surface, modifier = mod) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OrngPillBadge(
                                    text = "HOST A SESSION",
                                    bgColor = Color(0xFFFF9DE2),
                                    contentColor = Color(0xFF111111),
                                    useMono = true
                                )
                                Text(
                                    text = "Start a BOUNZE! Party",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                                Text(
                                    text = "Generate a live Room Code & QR invite. Friends anywhere in the world (same Wi-Fi OR different networks!) sync live to your track, queue & reactions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.palette.inkMuted
                                )
                                BrutalMechanicalButton(
                                    onClick = {
                                        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
                                        BounzePartyEngine.startPartyHost(
                                            context = context,
                                            hostName = nickname,
                                            moodKey = selectedMoodKey,
                                            initialTrack = currentTrack,
                                            initialPosMs = currentPositionMs,
                                            initialPlaying = isPlaying,
                                            initialLrc = currentLrcText,
                                            initialOffsetMs = currentLrcOffsetMs
                                        )
                                        onShowToast("BOUNZE! Party started! Share your QR or invite link.")
                                    },
                                    containerColor = Color(0xFFCCFF00),
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(19.dp))
                                        Text(
                                            text = "START PARTY NOW",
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

                    val joinCard: @Composable (Modifier) -> Unit = { mod ->
                        OrngCard(containerColor = tokens.palette.surface, modifier = mod) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OrngPillBadge(
                                    text = "JOIN FRIENDS",
                                    bgColor = Color(0xFF7CD4FF),
                                    contentColor = Color(0xFF111111),
                                    useMono = true
                                )
                                Text(
                                    text = "Join a Live Party",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                                if (partyState.discoveredParties.isNotEmpty()) {
                                    Text(
                                        text = "NEARBY PARTIES ON WI-FI (1-TAP JOIN)",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 10.sp
                                        ),
                                        color = tokens.palette.accent
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        partyState.discoveredParties.forEach { nearby ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color(0xFF141622))
                                                    .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(14.dp))
                                                    .bouncyClick {
                                                        val ok = BounzePartyEngine.joinPartyGuest(
                                                            rawInviteOrEndpoint = nearby.roomCode,
                                                            guestName = nickname,
                                                            moodKey = selectedMoodKey
                                                        )
                                                        if (ok) onShowToast("Joining ${nearby.hostName}'s Party!")
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                BounzeMascotCanvas(
                                                    mood = runCatching { BounzyMood.valueOf(nearby.hostMoodKey) }
                                                        .getOrDefault(BounzyMood.UPBEAT_PARTY_JUMP),
                                                    accentColor = Color(0xFFFFD84D),
                                                    secondaryColor = Color(0xFFFF4D9E),
                                                    stableBodyColor = true,
                                                    modifier = Modifier.size(36.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${nearby.hostName} · ${nearby.roomCode}",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                                        color = Color.White,
                                                        softWrap = true
                                                    )
                                                    Text(
                                                        text = nearby.trackTitle.ifBlank { "Live Jam Ready" },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color(0xFF7CD4FF),
                                                        softWrap = true
                                                    )
                                                }
                                                OrngPillBadge(
                                                    text = "JOIN",
                                                    bgColor = Color(0xFFCCFF00),
                                                    contentColor = Color(0xFF111111),
                                                    useMono = true
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Same Wi-Fi parties appear here automatically | or type ANY friend's Room Code below to join across different networks!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.palette.inkMuted
                                    )
                                }
                                OutlinedTextField(
                                    value = joinInput,
                                    onValueChange = { joinInput = it },
                                    label = { Text("Party Code or Invite Link") },
                                    placeholder = { Text("BNZ-4821 or paste invite link") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = tokens.palette.ink,
                                        unfocusedBorderColor = tokens.palette.borderColor,
                                        focusedTextColor = tokens.palette.ink,
                                        unfocusedTextColor = tokens.palette.ink
                                    )
                                )
                                BrutalMechanicalButton(
                                    onClick = {
                                        val ok = BounzePartyEngine.joinPartyGuest(
                                            rawInviteOrEndpoint = joinInput,
                                            guestName = nickname,
                                            moodKey = selectedMoodKey
                                        )
                                        if (ok) {
                                            onShowToast("Joining BOUNZE! Party...")
                                        } else {
                                            onShowToast("Enter a nearby Party Code (e.g. BNZ-4821) or paste a Party invite link.")
                                        }
                                    },
                                    containerColor = Color(0xFF7CD4FF),
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Icon(Icons.Rounded.Link, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(19.dp))
                                        Text(
                                            text = "JOIN PARTY",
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

                    if (isTablet) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            hostCard(Modifier.weight(1f))
                            joinCard(Modifier.weight(1f))
                        }
                    } else {
                        hostCard(Modifier.fillMaxWidth())
                        joinCard(Modifier.fillMaxWidth())
                    }
                }
            }
        } else {
            // LIVE ACTIVE BOUNZE! PARTY ROOM (Host or Guest) | Responsive 2-Pane Split on Tablets
            val leftStageContent: @Composable (Modifier) -> Unit = { mod ->
                Column(
                    modifier = mod,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Live Status & Invite QR Card
                    OrngCard(containerColor = Color(0xFF141622)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(15.dp),
                            verticalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OrngPillBadge(
                                    text = if (partyState.role == BounzePartyRole.HOST) "HOST · ${partyState.roomCode}" else "GUEST · ${partyState.roomCode}",
                                    bgColor = Color(0xFFCCFF00),
                                    contentColor = Color(0xFF111111),
                                    useMono = true
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Color(0xFFFF4D6D))
                                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                        .bouncyClick {
                                            BounzePartyEngine.leaveOrEndParty()
                                            onShowToast("Left BOUNZE! Party.")
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.Logout, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = if (partyState.role == BounzePartyRole.HOST) "END" else "LEAVE",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            Text(
                                text = partyState.statusMessage.ifBlank { "LIVE PARTY SYNC ACTIVE" },
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold),
                                color = Color(0xFF7CD4FF)
                            )

                            // Real Scannable QR Code + Copy / Share Invite Link
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFFFFBF0))
                                    .border(2.4.dp, Color(0xFFCCFF00), RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RealQrCodeMatrix(
                                    payload = partyState.inviteDeepLink.ifBlank { partyState.hostEndpoint },
                                    modifier = Modifier.size(88.dp),
                                    darkColor = Color(0xFF111111),
                                    lightColor = Color.White,
                                    borderWidth = 2.dp,
                                    borderColor = Color(0xFF111111),
                                    cornerRadius = 8.dp
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "CODE: ${partyState.roomCode}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = Color(0xFF111111),
                                        softWrap = true
                                    )
                                    Text(
                                        text = "Friends anywhere can join with Room Code ${partyState.roomCode} (works on ANY network | no IP address needed)!",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF334155)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFFCCFF00))
                                                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                                .clickable {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    cm?.setPrimaryClip(ClipData.newPlainText("BOUNZE Party Code", partyState.roomCode))
                                                    onShowToast("Copied Party Code ${partyState.roomCode}!")
                                                }
                                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(13.dp))
                                                Text("COPY CODE", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFFFF9DE2))
                                                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                                .clickable {
                                                    val nowSong = partyState.nowPlaying.title.takeIf { it.isNotBlank() }?.let { " | Now Spinning: $it" }.orEmpty()
                                                    val shareMsg = com.example.orng.party.BounzeCloudRelayBridge.buildCleanPartyShareText(partyState.roomCode, partyState.nowPlaying.title)
                                                    val share = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_TEXT, shareMsg)
                                                    }
                                                    context.startActivity(Intent.createChooser(share, "Invite Friends to BOUNZE! Party"))
                                                }
                                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(13.dp))
                                                Text("INVITE", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                            }
                                        }
                                    }
                                }
                            }

                            // Host Permission Toggle (Just like Spotify Jam!)
                            if (partyState.role == BounzePartyRole.HOST) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "LET GUESTS CONTROL PLAYBACK",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = Color.White
                                    )
                                    Switch(
                                        checked = partyState.allowGuestControl,
                                        onCheckedChange = { BounzePartyEngine.setAllowGuestControl(it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color(0xFF111111),
                                            checkedTrackColor = Color(0xFFCCFF00)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Connected Party Crew with Official Animated Bounzy Avatars
                    OrngCard(containerColor = tokens.palette.surface) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "PARTY CREW (${partyState.members.size.coerceAtLeast(1)} LIVE)",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val crew = partyState.members.ifEmpty {
                                    listOf(BounzePartyMember("me", partyState.myName, partyState.myMoodKey, partyState.role == BounzePartyRole.HOST))
                                }
                                crew.forEach { member ->
                                    Column(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (member.isHost) Color(0xFFCCFF00) else tokens.palette.surface2)
                                            .border(2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        BounzeMascotCanvas(
                                            mood = moodFromKey(member.moodKey),
                                            accentColor = Color(0xFFFFFBF0),
                                            secondaryColor = Color(0xFFFF4D9E),
                                            stableBodyColor = true,
                                            modifier = Modifier.size(46.dp)
                                        )
                                        Text(
                                            text = if (member.isHost) "${member.name} (HOST)" else member.name,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                            color = if (member.isHost) Color(0xFF111111) else tokens.palette.ink,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val rightStageContent: @Composable (Modifier) -> Unit = { mod ->
                Column(
                    modifier = mod,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Synced Now Playing Stage + Live Reactions + Guest Save Local Track + LRC
                    OrngCard(containerColor = tokens.palette.surface) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OrngPillBadge(text = "NOW SYNCING", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                                if (partyState.nowPlaying.hasLrc) {
                                    OrngPillBadge(text = "SYNCED LRC LIVE", bgColor = Color(0xFF7CD4FF), contentColor = Color(0xFF111111), useMono = true)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF141622))
                                        .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val resolvedPartyArt = remember(partyState.nowPlaying.artUri, partyState.role, partyState.hostEndpoint, partyState.nowPlaying.trackId) {
                                        val raw = partyState.nowPlaying.artUri
                                        if (partyState.role == BounzePartyRole.GUEST &&
                                            partyState.hostEndpoint.isNotBlank() &&
                                            (raw.isBlank() || raw.startsWith("file://") || raw.startsWith("content://") || raw.startsWith("/"))
                                        ) {
                                            "http://${partyState.hostEndpoint}/cover?t=${partyState.nowPlaying.trackId.hashCode()}"
                                        } else raw
                                    }
                                    if (resolvedPartyArt.isNotBlank()) {
                                        AsyncImage(
                                            model = resolvedPartyArt,
                                            contentDescription = partyState.nowPlaying.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(28.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = partyState.nowPlaying.title.ifBlank { "Play a track to sync everyone!" },
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = tokens.palette.ink,
                                        maxLines = 2,
                                        softWrap = true
                                    )
                                    Text(
                                        text = partyState.nowPlaying.artist.ifBlank { "Waiting for host playback..." },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = tokens.palette.inkMuted,
                                        maxLines = 1,
                                        softWrap = true
                                    )
                                }
                            }
                            if (partyState.role == BounzePartyRole.HOST || partyState.allowGuestControl) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    NeoBrutalCircleButton(
                                        onClick = { BounzePartyEngine.sendGuestPlaybackControl("PREV") },
                                        bgColor = tokens.palette.surface2,
                                        size = 42.dp
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipPrevious,
                                            contentDescription = "Previous",
                                            tint = tokens.palette.ink
                                        )
                                    }
                                    NeoBrutalCircleButton(
                                        onClick = {
                                            BounzePartyEngine.sendGuestPlaybackControl(
                                                if (partyState.nowPlaying.isPlaying) "PAUSE" else "PLAY"
                                            )
                                        },
                                        bgColor = Color(0xFFCCFF00),
                                        size = 48.dp
                                    ) {
                                        Icon(
                                            imageVector = if (partyState.nowPlaying.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = "Play Pause",
                                            tint = Color(0xFF111111)
                                        )
                                    }
                                    NeoBrutalCircleButton(
                                        onClick = { BounzePartyEngine.sendGuestPlaybackControl("NEXT") },
                                        bgColor = Color(0xFFFFD84D),
                                        size = 42.dp
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipNext,
                                            contentDescription = "Next",
                                            tint = Color(0xFF111111)
                                        )
                                    }
                                }
                            }

                            // Guest 1-Tap Save Host's Local Track + Synced LRC directly over Wi-Fi
                            if (partyState.role == BounzePartyRole.GUEST && partyState.nowPlaying.isLocalStreamable) {
                                BrutalMechanicalButton(
                                    onClick = {
                                        if (isSavingHostTrack) return@BrutalMechanicalButton
                                        isSavingHostTrack = true
                                        scope.launch {
                                            val res = BounzePartyEngine.downloadHostTrackWithLrc(context)
                                            isSavingHostTrack = false
                                            res.onSuccess { imported ->
                                                onImportedSharedTrack(imported)
                                                onShowToast("Saved \"${imported.title}\" + Synced LRC to your library!")
                                            }.onFailure { err ->
                                                onShowToast(err.localizedMessage ?: "Could not save host track")
                                            }
                                        }
                                    },
                                    containerColor = Color(0xFFFFD84D),
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(vertical = 10.dp, horizontal = 12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
                                        Text(
                                            text = if (isSavingHostTrack) "DOWNLOADING TRACK + LRC..." else "SAVE HOST TRACK + SYNCED LRC",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                            color = Color(0xFF111111)
                                        )
                                    }
                                }
                            }

                            val livePartyLyric = com.example.orng.widgets.WidgetSyncManager.liveLyricCurrent
                            if (partyState.nowPlaying.durationMs > 0L) {
                                val prog = (partyState.nowPlaying.positionMs.toFloat() / partyState.nowPlaying.durationMs.toFloat()).coerceIn(0f, 1f)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    androidx.compose.material3.LinearProgressIndicator(
                                        progress = { prog },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                        color = Color(0xFFCCFF00),
                                        trackColor = tokens.palette.surface2
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            text = if (partyState.role == BounzePartyRole.GUEST) "SYNC DRIFT: ${kotlin.math.abs(partyState.lastSyncDriftMs)}ms" else "HOST MASTER CLOCK",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold, fontSize = 9.sp),
                                            color = tokens.palette.inkMuted
                                        )
                                        if (livePartyLyric.isNotBlank()) {
                                            Text(
                                                text = livePartyLyric,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                                color = tokens.palette.accent,
                                                softWrap = true,
                                                modifier = Modifier.weight(1f).padding(start = 10.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Live Reaction Stamps
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PARTY_REACTIONS.forEach { (lbl, hex, col) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(col)
                                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                            .bouncyClick {
                                                runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                                BounzePartyEngine.sendReaction(lbl, hex)
                                            }
                                            .padding(horizontal = 9.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                            color = Color(0xFF111111)
                                        )
                                    }
                                }
                            }

                            if (partyState.reactions.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    partyState.reactions.takeLast(5).forEach { r ->
                                        OrngPillBadge(
                                            text = "${r.senderName.uppercase(Locale.US)}: ${r.label}",
                                            bgColor = Color(0xFF111111),
                                            contentColor = Color(0xFFCCFF00),
                                            useMono = true
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Shared Party Queue Card
                    OrngCard(containerColor = tokens.palette.surface) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "SHARED PARTY QUEUE (${partyState.sharedQueue.size})",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = tokens.palette.ink
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Color(0xFFCCFF00))
                                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                        .bouncyClick { showAddTrackSheet = !showAddTrackSheet }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(if (showAddTrackSheet) Icons.Rounded.Check else Icons.Rounded.PlaylistAdd, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(15.dp))
                                        Text(
                                            text = if (showAddTrackSheet) "DONE" else "ADD SONG",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                            color = Color(0xFF111111)
                                        )
                                    }
                                }
                            }

                            if (showAddTrackSheet) {
                                OutlinedTextField(
                                    value = trackFilter,
                                    onValueChange = { trackFilter = it },
                                    label = { Text("Filter your library to add") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                val filtered = remember(tracks, trackFilter) {
                                    val q = trackFilter.trim().lowercase(Locale.US)
                                    tracks.filter {
                                        q.isBlank() || it.title.lowercase(Locale.US).contains(q) || it.artist.lowercase(Locale.US).contains(q)
                                    }.take(12)
                                }
                                filtered.forEach { t ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tokens.palette.surface2)
                                            .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                            .clickable {
                                                BounzePartyEngine.addTrackToPartyQueue(t)
                                                onShowToast("Added \"${t.title}\" to Party Queue!")
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                            Text(t.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(t.artist, style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Icon(Icons.Rounded.Add, contentDescription = "Add", tint = tokens.palette.ink)
                                    }
                                }
                            } else if (partyState.sharedQueue.isEmpty()) {
                                Text(
                                    text = "Tap ADD SONG to drop tracks into the live Party Queue together!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.palette.inkMuted
                                )
                            } else {
                                partyState.sharedQueue.forEachIndexed { idx, qItem ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(tokens.palette.surface2)
                                            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(11.dp))
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        Text(
                                            text = "0${idx + 1}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                            color = tokens.palette.inkMuted
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(qItem.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${qItem.artist} · Added by ${qItem.addedBy}", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isTablet) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = horizPad, vertical = 14.dp)
                        .padding(bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    leftStageContent(Modifier.weight(0.45f).verticalScroll(rememberScrollState()))
                    rightStageContent(Modifier.weight(0.55f).verticalScroll(rememberScrollState()))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = horizPad, vertical = 12.dp)
                        .padding(bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    leftStageContent(Modifier.fillMaxWidth())
                    rightStageContent(Modifier.fillMaxWidth())
                }
            }
        }
    }
}
