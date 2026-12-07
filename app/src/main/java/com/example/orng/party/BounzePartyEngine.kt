package com.example.orng.party

import android.content.Context
import android.net.Uri
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.example.orng.data.TrackEntity
import com.example.orng.system.ImportedBounzePack
import com.example.orng.system.LocalTrackLrcSharer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs

enum class BounzePartyRole {
    IDLE, HOST, GUEST
}

data class BounzePartyMember(
    val id: String,
    val name: String,
    val moodKey: String,
    val isHost: Boolean = false,
    val lastSeenMs: Long = System.currentTimeMillis()
)

data class BounzePartyQueueItem(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val artUri: String = "",
    val youtubeVideoId: String = "",
    val durationMs: Long = 0L,
    val addedBy: String = "Host",
    val votes: Int = 1
)

data class BounzePartyReaction(
    val id: String,
    val senderName: String,
    val label: String,
    val accentHex: String,
    val timestampMs: Long
)

data class BounzePartyNowPlaying(
    val trackId: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artUri: String = "",
    val youtubeVideoId: String = "",
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val isPlaying: Boolean = false,
    val serverWallMs: Long = 0L,
    val isLocalStreamable: Boolean = false,
    val audioExt: String = "mp3",
    val hasLrc: Boolean = false,
    val lrcOffsetMs: Long = 0L
)

data class BounzeDiscoveredParty(
    val roomCode: String,
    val hostName: String,
    val hostMoodKey: String,
    val trackTitle: String,
    val endpoint: String,
    val memberCount: Int = 1,
    val lastSeenMs: Long = System.currentTimeMillis()
)

data class BounzePartyState(
    val role: BounzePartyRole = BounzePartyRole.IDLE,
    val roomCode: String = "",
    val hostEndpoint: String = "",
    val inviteDeepLink: String = "",
    val myName: String = "Bounzer",
    val myMoodKey: String = "UPBEAT_PARTY_JUMP",
    val allowGuestControl: Boolean = true,
    val nowPlaying: BounzePartyNowPlaying = BounzePartyNowPlaying(),
    val members: List<BounzePartyMember> = emptyList(),
    val sharedQueue: List<BounzePartyQueueItem> = emptyList(),
    val reactions: List<BounzePartyReaction> = emptyList(),
    val discoveredParties: List<BounzeDiscoveredParty> = emptyList(),
    val statusMessage: String = "",
    val isConnected: Boolean = false,
    val lastSyncDriftMs: Long = 0L
)

interface BounzePartyHostCallbacks {
    fun onRemoteControl(action: String, seekMs: Long)
    fun onRemoteQueueTrackAdded(item: BounzePartyQueueItem)
}

interface BounzePartyGuestCallbacks {
    fun onSyncHostPlayback(
        nowPlaying: BounzePartyNowPlaying,
        streamUrl: String?,
        lrcText: String?,
        targetPosMs: Long
    )
}

/**
 * BOUNZE! PARTY | Real Live Collaborative Listening Jam Engine (like Spotify Jam, built for BOUNZE!).
 *
 * Works with zero accounts or subscriptions over local Wi-Fi / Hotspot via an embedded zero-dependency
 * HTTP/JSON + Local Audio Streamer ServerSocket:
 * Host broadcasts live playback state, shared queue, Bounzy crew avatars, floating reaction stamps,
 * AND streams local audio files + synced `.lrc` lyrics directly to friends' phones over `/stream` & `/lrc`
 * Guests join via Scannable QR Code, `bounze://party/...` Deep Link, or Host IP:Port code, stay
 *   drift-locked within ~180ms, add tracks to the live shared queue, react live, and can save the
 * host's local track + synced LRC straight to their library in 1 tap
 */
object BounzePartyEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(BounzePartyState())
    val state: StateFlow<BounzePartyState> = _state.asStateFlow()

    private const val PARTY_DISCOVERY_PORT = 49189
    private const val PARTY_NSD_TYPE = "_bounzeparty._tcp."
    private const val CLOUD_RELAY_BASE = "https://ntfy.sh"
    private const val SHARE_SITE_BASE = "https://minjeuuu.github.io/Bounze/"

    private val myId = UUID.randomUUID().toString().take(8)
    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private var guestPollJob: Job? = null
    private var hostBeaconJob: Job? = null
    private var hostCloudRelayJob: Job? = null
    private var hostCloudCmdJob: Job? = null
    private var discoveryJob: Job? = null
    private var discoverySocket: DatagramSocket? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var nsdManagerRef: NsdManager? = null
    private var nsdRegListener: NsdManager.RegistrationListener? = null
    private var nsdDiscListener: NsdManager.DiscoveryListener? = null
    private val discoveredPartiesMap = ConcurrentHashMap<String, BounzeDiscoveredParty>()
    @Volatile private var cloudRelayRoomTopic: String = ""
    @Volatile private var isCloudGuestMode: Boolean = false
    @Volatile private var lastCloudPushMs: Long = 0L
    private val seenCloudCmdIds = java.util.Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())

    private fun cloudTopicForCode(roomCode: String): String {
        val clean = roomCode.uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "")
        return "bounze_party_v39_$clean"
    }

    private fun cloudCmdTopicForCode(roomCode: String): String = "${cloudTopicForCode(roomCode)}_cmd"

    private fun normalizePartyRoomCode(raw: String): String? {
        val cleaned = raw.trim().uppercase(Locale.US)
        val urlCode = Regex("""[?&]party=(BNZ-[A-Z0-9]{4,6}|[A-Z0-9]{4,6})""", RegexOption.IGNORE_CASE)
            .find(cleaned)?.groupValues?.getOrNull(1)
        val deepCode = Regex("""bounze://party/(BNZ-[A-Z0-9]{4,6}|[A-Z0-9]{4,6})""", RegexOption.IGNORE_CASE)
            .find(cleaned)?.groupValues?.getOrNull(1)
        val explicitCode = Regex("""\bBNZ-?([A-Z0-9]{4,6})\b""").find(cleaned)?.groupValues?.getOrNull(1)
        val candidate = (urlCode ?: deepCode ?: explicitCode?.let { "BNZ-$it" } ?: cleaned.replace(" ", ""))
            .uppercase(Locale.US)
        return when {
            candidate.matches(Regex("""^BNZ-[A-Z0-9]{4,6}$""")) -> candidate
            candidate.matches(Regex("""^BNZ[A-Z0-9]{4,6}$""")) -> "BNZ-${candidate.removePrefix("BNZ")}"
            candidate.matches(Regex("""^[A-Z0-9]{4,6}$""")) -> "BNZ-$candidate"
            else -> null
        }
    }

    private fun publishCloudStateAsync(force: Boolean = false) {
        val topic = cloudRelayRoomTopic
        if (topic.isBlank() || _state.value.role != BounzePartyRole.HOST) return
        val now = System.currentTimeMillis()
        if (!force && now - lastCloudPushMs < 1_100L) return
        lastCloudPushMs = now
        val payload = buildStateJson().toString()
        scope.launch {
            postPlainText("$CLOUD_RELAY_BASE/$topic", payload)
        }
    }

    private fun sendCloudGuestCommand(roomCode: String, cmdJson: JSONObject) {
        val topic = cloudCmdTopicForCode(roomCode)
        scope.launch {
            postPlainText("$CLOUD_RELAY_BASE/$topic", cmdJson.toString())
        }
    }

    private val hostTrackRef = AtomicReference<TrackEntity?>(null)
    private val hostLrcRef = AtomicReference<String>("")
    private val hostTranslationRef = AtomicReference<String>("")
    private val hostOffsetRef = AtomicReference<Long>(0L)
    private val hostContextRef = AtomicReference<Context?>(null)
    private var hostCallbacks: BounzePartyHostCallbacks? = null
    private var guestCallbacks: BounzePartyGuestCallbacks? = null

    private val membersList = CopyOnWriteArrayList<BounzePartyMember>()
    private val queueList = CopyOnWriteArrayList<BounzePartyQueueItem>()
    private val reactionsList = CopyOnWriteArrayList<BounzePartyReaction>()

    fun setHostCallbacks(cb: BounzePartyHostCallbacks?) {
        hostCallbacks = cb
    }

    fun setGuestCallbacks(cb: BounzePartyGuestCallbacks?) {
        guestCallbacks = cb
    }

    private fun isPrivateRfc1918(ip: String): Boolean {
        if (ip.startsWith("192.168.") || ip.startsWith("10.")) return true
        if (ip.startsWith("172.")) {
            val second = ip.split('.').getOrNull(1)?.toIntOrNull() ?: return false
            return second in 16..31
        }
        return false
    }

    private fun interfacePriority(name: String): Int {
        val low = name.lowercase(Locale.US)
        return when {
            low.startsWith("rmnet") || low.startsWith("ccmni") || low.startsWith("tun") ||
                low.startsWith("ppp") || low.startsWith("dummy") || low == "lo" -> -1
            low.startsWith("wlan") -> 100
            low.startsWith("ap") || low.startsWith("swlan") || low.startsWith("softap") -> 95
            low.startsWith("p2p") -> 80
            low.startsWith("eth") -> 70
            else -> 20
        }
    }

    fun getLocalWifiIp(): String {
        var bestIp = "127.0.0.1"
        var bestScore = -1
        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces()
            while (ifaces != null && ifaces.hasMoreElements()) {
                val ni = ifaces.nextElement()
                if (!ni.isUp || ni.isLoopback) continue
                val prio = interfacePriority(ni.name.orEmpty())
                if (prio < 0) continue
                val addrs = ni.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress.orEmpty()
                        if (isPrivateRfc1918(ip)) {
                            val bonus = if (ip.startsWith("192.168.")) 10 else 0
                            val score = prio + bonus
                            if (score > bestScore) {
                                bestScore = score
                                bestIp = ip
                            }
                        }
                    }
                }
            }
        }
        return bestIp
    }

    fun getActiveBroadcastAddresses(): List<InetAddress> {
        val out = LinkedHashSet<InetAddress>()
        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces()
            while (ifaces != null && ifaces.hasMoreElements()) {
                val ni = ifaces.nextElement()
                if (!ni.isUp || ni.isLoopback) continue
                if (interfacePriority(ni.name.orEmpty()) < 0) continue
                for (ia in ni.interfaceAddresses) {
                    val addr = ia.address
                    val bcast = ia.broadcast
                    if (addr is Inet4Address && bcast != null && isPrivateRfc1918(addr.hostAddress.orEmpty())) {
                        out.add(bcast)
                    }
                }
            }
        }
        runCatching { out.add(InetAddress.getByName("255.255.255.255")) }
        return out.toList()
    }

    private fun acquireMulticast(context: Context) {
        if (multicastLock?.isHeld == true) return
        runCatching {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            multicastLock = wm?.createMulticastLock("bounze_party_mcast")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }
    }

    private fun releaseMulticast() {
        runCatching {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        }
        multicastLock = null
    }

    fun startNearbyPartyDiscovery(context: Context) {
        if (discoveryJob?.isActive == true) return
        acquireMulticast(context)
        val appCtx = context.applicationContext
        runCatching {
            val nsd = appCtx.getSystemService(Context.NSD_SERVICE) as? NsdManager
            nsdManagerRef = nsd
            if (nsd != null && nsdDiscListener == null) {
                val listener = object : NsdManager.DiscoveryListener {
                    override fun onDiscoveryStarted(regType: String) {}
                    override fun onServiceFound(service: NsdServiceInfo) {
                        if (!service.serviceType.contains("bounzeparty")) return
                        runCatching {
                            nsd.resolveService(service, object : NsdManager.ResolveListener {
                                override fun onResolveFailed(si: NsdServiceInfo, err: Int) {}
                                override fun onServiceResolved(si: NsdServiceInfo) {
                                    val hostIp = si.host?.hostAddress.orEmpty()
                                    val port = si.port
                                    if (hostIp.isBlank() || port <= 0) return
                                    val attrs = si.attributes
                                    val code = attrs["code"]?.toString(Charsets.UTF_8)
                                        ?: si.serviceName.removePrefix("BOUNZE_").take(10)
                                    val hostName = attrs["host"]?.toString(Charsets.UTF_8) ?: "Party Host"
                                    val moodKey = attrs["mood"]?.toString(Charsets.UTF_8) ?: "UPBEAT_PARTY_JUMP"
                                    val trackTitle = attrs["track"]?.toString(Charsets.UTF_8).orEmpty()
                                    if (code == _state.value.roomCode && _state.value.role == BounzePartyRole.HOST) return
                                    discoveredPartiesMap[code] = BounzeDiscoveredParty(
                                        roomCode = code,
                                        hostName = hostName,
                                        hostMoodKey = moodKey,
                                        trackTitle = trackTitle,
                                        endpoint = "$hostIp:$port",
                                        lastSeenMs = System.currentTimeMillis()
                                    )
                                    publishDiscoveredParties()
                                }
                            })
                        }
                    }
                    override fun onServiceLost(service: NsdServiceInfo) {
                        val code = service.serviceName.removePrefix("BOUNZE_")
                        discoveredPartiesMap.remove(code)
                        publishDiscoveredParties()
                    }
                    override fun onDiscoveryStopped(serviceType: String) {}
                    override fun onStartDiscoveryFailed(serviceType: String, err: Int) {}
                    override fun onStopDiscoveryFailed(serviceType: String, err: Int) {}
                }
                nsdDiscListener = listener
                nsd.discoverServices(PARTY_NSD_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
            }
        }
        discoveryJob = scope.launch {
            runCatching {
                val sock = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    soTimeout = 1_100
                    bind(InetSocketAddress(PARTY_DISCOVERY_PORT))
                }
                discoverySocket = sock
                val buf = ByteArray(1024)
                while (isActive) {
                    val pkt = DatagramPacket(buf, buf.size)
                    runCatching {
                        sock.receive(pkt)
                        val obj = JSONObject(String(pkt.data, 0, pkt.length, Charsets.UTF_8))
                        if (obj.optString("type") == "BOUNZE_PARTY_BEACON") {
                            val senderId = obj.optString("id")
                            val code = obj.optString("code")
                            val port = obj.optInt("port", 0)
                            val ip = pkt.address?.hostAddress?.takeIf { it.isNotBlank() } ?: obj.optString("ip")
                            if (senderId != myId && code.isNotBlank() && ip.isNotBlank() && port > 0) {
                                discoveredPartiesMap[code] = BounzeDiscoveredParty(
                                    roomCode = code,
                                    hostName = obj.optString("host", "Party Host").take(20),
                                    hostMoodKey = obj.optString("mood", "UPBEAT_PARTY_JUMP"),
                                    trackTitle = obj.optString("track", ""),
                                    endpoint = "$ip:$port",
                                    memberCount = obj.optInt("members", 1).coerceAtLeast(1),
                                    lastSeenMs = System.currentTimeMillis()
                                )
                            }
                        }
                    }
                    val now = System.currentTimeMillis()
                    discoveredPartiesMap.entries.removeIf { now - it.value.lastSeenMs > 6_000L }
                    publishDiscoveredParties()
                }
            }
        }
    }

    fun stopNearbyPartyDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = null
        runCatching { discoverySocket?.close() }
        discoverySocket = null
        nsdDiscListener?.let { l -> runCatching { nsdManagerRef?.stopServiceDiscovery(l) } }
        nsdDiscListener = null
        if (_state.value.role != BounzePartyRole.HOST) {
            releaseMulticast()
        }
    }

    private fun publishDiscoveredParties() {
        _state.value = _state.value.copy(
            discoveredParties = discoveredPartiesMap.values.sortedByDescending { it.lastSeenMs }
        )
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (1..4).map { chars.random() }.joinToString("")
        return "BNZ-$suffix"
    }

    fun startPartyHost(
        context: Context,
        hostName: String,
        moodKey: String,
        initialTrack: TrackEntity?,
        initialPosMs: Long,
        initialPlaying: Boolean,
        initialLrc: String = "",
        initialOffsetMs: Long = 0L
    ) {
        leaveOrEndParty()
        hostContextRef.set(context.applicationContext)
        val cleanName = hostName.trim().ifBlank { "DJ Host" }.take(20)
        val code = generateRoomCode()
        val ip = getLocalWifiIp()

        val sock = runCatching { ServerSocket(0) }.getOrNull()
        val port = sock?.localPort ?: 49182
        serverSocket = sock
        val endpoint = "$ip:$port"
        // NEVER expose raw LAN IP addresses in shared invite links! Clean web + room code link works on ANY network.
        val deepLink = "$SHARE_SITE_BASE?party=$code"
        cloudRelayRoomTopic = cloudTopicForCode(code)
        isCloudGuestMode = false
        seenCloudCmdIds.clear()

        membersList.clear()
        membersList.add(BounzePartyMember(id = myId, name = cleanName, moodKey = moodKey, isHost = true))
        queueList.clear()
        reactionsList.clear()

        updateHostPlayback(
            track = initialTrack,
            positionMs = initialPosMs,
            isPlaying = initialPlaying,
            lrcText = initialLrc,
            translationText = "",
            offsetMs = initialOffsetMs
        )

        _state.value = _state.value.copy(
            role = BounzePartyRole.HOST,
            roomCode = code,
            hostEndpoint = endpoint,
            inviteDeepLink = deepLink,
            myName = cleanName,
            myMoodKey = moodKey,
            allowGuestControl = true,
            members = membersList.toList(),
            sharedQueue = queueList.toList(),
            reactions = emptyList(),
            isConnected = true,
            statusMessage = "GLOBAL + WI-FI PARTY LIVE · CODE $code"
        )

        // Start Global Cross-Network Cloud Relay (lets friends join from ANY Wi-Fi, 4G, or 5G network!)
        publishCloudStateAsync(force = true)
        hostCloudRelayJob = scope.launch {
            while (isActive && _state.value.role == BounzePartyRole.HOST) {
                delay(2_200L)
                pruneStaleMembers()
                publishCloudStateAsync(force = true)
            }
        }
        hostCloudCmdJob = scope.launch {
            val cmdTopic = cloudCmdTopicForCode(code)
            while (isActive && _state.value.role == BounzePartyRole.HOST) {
                runCatching {
                    val raw = getText("$CLOUD_RELAY_BASE/$cmdTopic/json?poll=1&since=25s")
                    if (!raw.isNullOrBlank()) {
                        raw.lineSequence().forEach { line ->
                            val trimmed = line.trim()
                            if (!trimmed.startsWith("{")) return@forEach
                            val env = runCatching { JSONObject(trimmed) }.getOrNull() ?: return@forEach
                            val envId = env.optString("id")
                            if (envId.isBlank() || !seenCloudCmdIds.add(envId)) return@forEach
                            val msg = env.optString("message")
                            val cmd = runCatching { JSONObject(msg) }.getOrNull() ?: return@forEach
                            when (cmd.optString("cmd")) {
                                "JOIN" -> {
                                    val gid = cmd.optString("id").ifBlank { UUID.randomUUID().toString().take(8) }
                                    val gName = cmd.optString("name", "Guest").take(20)
                                    val gMood = cmd.optString("moodKey", "DANCING_GROOVE")
                                    val existingIdx = membersList.indexOfFirst { it.id == gid }
                                    val member = BounzePartyMember(gid, gName, gMood, false, System.currentTimeMillis())
                                    if (existingIdx >= 0) membersList[existingIdx] = member else membersList.add(member)
                                    _state.value = _state.value.copy(members = membersList.toList())
                                }
                                "QUEUE_ADD" -> {
                                    val item = BounzePartyQueueItem(
                                        id = cmd.optString("id").ifBlank { UUID.randomUUID().toString() },
                                        title = cmd.optString("title", "Track"),
                                        artist = cmd.optString("artist", "Artist"),
                                        album = cmd.optString("album"),
                                        artUri = cmd.optString("artUri"),
                                        youtubeVideoId = cmd.optString("youtubeVideoId"),
                                        durationMs = cmd.optLong("durationMs"),
                                        addedBy = cmd.optString("addedBy", "Guest")
                                    )
                                    if (queueList.none { it.id == item.id }) {
                                        queueList.add(item)
                                        _state.value = _state.value.copy(sharedQueue = queueList.toList())
                                        launch(Dispatchers.Main) { hostCallbacks?.onRemoteQueueTrackAdded(item) }
                                    }
                                }
                                "REACT" -> {
                                    reactionsList.add(
                                        BounzePartyReaction(
                                            id = UUID.randomUUID().toString().take(8),
                                            senderName = cmd.optString("senderName", "Guest"),
                                            label = cmd.optString("label", "BOUNZE!"),
                                            accentHex = cmd.optString("accentHex", "#CCFF00"),
                                            timestampMs = System.currentTimeMillis()
                                        )
                                    )
                                    while (reactionsList.size > 16) reactionsList.removeAt(0)
                                    _state.value = _state.value.copy(reactions = reactionsList.toList())
                                }
                                "CONTROL" -> {
                                    if (_state.value.allowGuestControl) {
                                        val act = cmd.optString("action")
                                        val seek = cmd.optLong("seekMs", 0L)
                                        launch(Dispatchers.Main) { hostCallbacks?.onRemoteControl(act, seek) }
                                    }
                                }
                            }
                        }
                        if (seenCloudCmdIds.size > 400) seenCloudCmdIds.clear()
                    }
                }
                delay(1_800L)
            }
        }

        if (sock != null) {
            acquireMulticast(context)
            runCatching {
                val nsd = context.applicationContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
                nsdManagerRef = nsd
                if (nsd != null) {
                    val info = NsdServiceInfo().apply {
                        serviceName = "BOUNZE_$code"
                        serviceType = PARTY_NSD_TYPE
                        setPort(port)
                        setAttribute("code", code)
                        setAttribute("host", cleanName)
                        setAttribute("mood", moodKey)
                        setAttribute("track", (initialTrack?.title ?: "").take(40))
                    }
                    val reg = object : NsdManager.RegistrationListener {
                        override fun onServiceRegistered(si: NsdServiceInfo) {}
                        override fun onRegistrationFailed(si: NsdServiceInfo, err: Int) {}
                        override fun onServiceUnregistered(si: NsdServiceInfo) {}
                        override fun onUnregistrationFailed(si: NsdServiceInfo, err: Int) {}
                    }
                    nsdRegListener = reg
                    nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, reg)
                }
            }
            hostBeaconJob = scope.launch {
                val udp = runCatching { DatagramSocket().apply { broadcast = true } }.getOrNull() ?: return@launch
                try {
                    while (isActive && !sock.isClosed) {
                        val payload = JSONObject().apply {
                            put("type", "BOUNZE_PARTY_BEACON")
                            put("id", myId)
                            put("code", code)
                            put("host", cleanName)
                            put("mood", moodKey)
                            put("track", hostTrackRef.get()?.title.orEmpty().take(48))
                            put("members", membersList.size)
                            put("ip", ip)
                            put("port", port)
                        }.toString().toByteArray(Charsets.UTF_8)
                        for (addr in getActiveBroadcastAddresses()) {
                            runCatching { udp.send(DatagramPacket(payload, payload.size, addr, PARTY_DISCOVERY_PORT)) }
                        }
                        delay(900L)
                    }
                } finally {
                    runCatching { udp.close() }
                }
            }
            serverJob = scope.launch {
                while (isActive && !sock.isClosed) {
                    val client = runCatching { sock.accept() }.getOrNull() ?: break
                    launch { handleClientSocket(client) }
                }
            }
        }
    }

    fun updateHostPlayback(
        track: TrackEntity?,
        positionMs: Long,
        isPlaying: Boolean,
        lrcText: String = "",
        translationText: String = "",
        offsetMs: Long = 0L
    ) {
        hostTrackRef.set(track)
        if (lrcText.isNotBlank()) hostLrcRef.set(lrcText) else if (track?.id != _state.value.nowPlaying.trackId) hostLrcRef.set("")
        if (translationText.isNotBlank()) hostTranslationRef.set(translationText)
        hostOffsetRef.set(offsetMs)

        val ytId = track?.id?.takeIf { it.startsWith("yt_") }?.removePrefix("yt_").orEmpty()
        val isLocal = LocalTrackLrcSharer.isLocalShareableTrack(track)
        val ext = when {
            track?.codec?.contains("flac", true) == true -> "flac"
            track?.codec?.contains("wav", true) == true -> "wav"
            track?.codec?.contains("m4a", true) == true -> "m4a"
            else -> "mp3"
        }

        val np = BounzePartyNowPlaying(
            trackId = track?.id.orEmpty(),
            title = track?.title.orEmpty(),
            artist = track?.artist.orEmpty(),
            album = track?.album.orEmpty(),
            artUri = track?.artUri.orEmpty(),
            youtubeVideoId = ytId,
            durationMs = track?.durationMs ?: 0L,
            positionMs = positionMs.coerceAtLeast(0L),
            isPlaying = isPlaying,
            serverWallMs = System.currentTimeMillis(),
            isLocalStreamable = isLocal,
            audioExt = ext,
            hasLrc = hostLrcRef.get().isNotBlank(),
            lrcOffsetMs = offsetMs
        )
        val prevNp = _state.value.nowPlaying
        _state.value = _state.value.copy(nowPlaying = np)
        val urgentChange = prevNp.trackId != np.trackId || prevNp.isPlaying != np.isPlaying || abs(prevNp.positionMs - np.positionMs) > 2_500L
        publishCloudStateAsync(force = urgentChange)
    }

    fun setAllowGuestControl(allow: Boolean) {
        if (_state.value.role != BounzePartyRole.HOST) return
        _state.value = _state.value.copy(allowGuestControl = allow)
    }

    fun addTrackToPartyQueue(track: TrackEntity) {
        val st = _state.value
        val ytId = track.id.takeIf { it.startsWith("yt_") }?.removePrefix("yt_").orEmpty()
        val item = BounzePartyQueueItem(
            id = track.id.ifBlank { UUID.randomUUID().toString() },
            title = track.title,
            artist = track.artist,
            album = track.album,
            artUri = track.artUri.orEmpty(),
            youtubeVideoId = ytId,
            durationMs = track.durationMs,
            addedBy = st.myName,
            votes = 1
        )
        if (st.role == BounzePartyRole.HOST) {
            if (queueList.none { it.id == item.id }) {
                queueList.add(item)
                _state.value = _state.value.copy(sharedQueue = queueList.toList())
                hostCallbacks?.onRemoteQueueTrackAdded(item)
                publishCloudStateAsync(force = true)
            }
        } else if (st.role == BounzePartyRole.GUEST) {
            val body = JSONObject().apply {
                put("cmd", "QUEUE_ADD")
                put("id", item.id)
                put("title", item.title)
                put("artist", item.artist)
                put("album", item.album)
                put("artUri", item.artUri)
                put("youtubeVideoId", item.youtubeVideoId)
                put("durationMs", item.durationMs)
                put("addedBy", st.myName)
            }
            if (isCloudGuestMode || st.hostEndpoint.isBlank()) {
                sendCloudGuestCommand(st.roomCode, body)
            } else {
                scope.launch {
                    if (!postJson("http://${st.hostEndpoint}/queue/add", body)) {
                        sendCloudGuestCommand(st.roomCode, body)
                    }
                }
            }
        }
    }

    fun sendReaction(label: String, accentHex: String) {
        val st = _state.value
        val reaction = BounzePartyReaction(
            id = UUID.randomUUID().toString().take(8),
            senderName = st.myName,
            label = label,
            accentHex = accentHex,
            timestampMs = System.currentTimeMillis()
        )
        if (st.role == BounzePartyRole.HOST) {
            reactionsList.add(reaction)
            while (reactionsList.size > 16) reactionsList.removeAt(0)
            _state.value = _state.value.copy(reactions = reactionsList.toList())
            publishCloudStateAsync(force = true)
        } else if (st.role == BounzePartyRole.GUEST) {
            val body = JSONObject().apply {
                put("cmd", "REACT")
                put("senderName", st.myName)
                put("label", label)
                put("accentHex", accentHex)
            }
            if (isCloudGuestMode || st.hostEndpoint.isBlank()) {
                sendCloudGuestCommand(st.roomCode, body)
            } else {
                scope.launch {
                    if (!postJson("http://${st.hostEndpoint}/react", body)) {
                        sendCloudGuestCommand(st.roomCode, body)
                    }
                }
            }
        }
    }

    fun sendGuestPlaybackControl(action: String, seekMs: Long = 0L) {
        val st = _state.value
        if (st.role == BounzePartyRole.HOST) {
            hostCallbacks?.onRemoteControl(action, seekMs)
            return
        }
        if (st.role == BounzePartyRole.GUEST && st.allowGuestControl) {
            val body = JSONObject().apply {
                put("cmd", "CONTROL")
                put("action", action)
                put("seekMs", seekMs)
                put("senderId", myId)
            }
            if (isCloudGuestMode || st.hostEndpoint.isBlank()) {
                sendCloudGuestCommand(st.roomCode, body)
            } else {
                scope.launch {
                    if (!postJson("http://${st.hostEndpoint}/control", body)) {
                        sendCloudGuestCommand(st.roomCode, body)
                    }
                }
            }
        }
    }

    fun parseHostEndpoint(rawInput: String): Pair<String, String>? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null

        // 1. Extract bounze://party/... deep link from anywhere inside a pasted invite message
        val linkMatch = Regex("""bounze://party/[^\s]+""", RegexOption.IGNORE_CASE).find(trimmed)
        if (linkMatch != null) {
            val uri = runCatching { Uri.parse(linkMatch.value) }.getOrNull()
            if (uri != null) {
                val host = uri.getQueryParameter("host")?.trim().orEmpty()
                val code = uri.lastPathSegment?.trim().orEmpty().ifBlank { "PARTY" }
                if (host.contains(":")) return code to host
            }
        }

        // 2. Match Party Room Code (e.g. "BNZ-4821", "4821", or web invite link)
        val normRoom = normalizePartyRoomCode(trimmed)
        if (normRoom != null) {
            val matchedLan = discoveredPartiesMap.values.firstOrNull { p ->
                p.roomCode.equals(normRoom, ignoreCase = true) ||
                    p.roomCode.removePrefix("BNZ-").equals(normRoom.removePrefix("BNZ-"), ignoreCase = true)
            }
            // Prefer ultra-low-latency LAN when discovered on same Wi-Fi, otherwise seamlessly use Global Cloud Relay!
            return if (matchedLan != null) matchedLan.roomCode to matchedLan.endpoint else normRoom to "CLOUD_RELAY"
        }

        // 3. Fallback: direct host:port if explicitly pasted
        val cleaned = trimmed.removePrefix("http://").removePrefix("https://").substringBefore("/")
        if (cleaned.matches(Regex("""^\d{1,3}(\.\d{1,3}){3}:\d{2,5}$"""))) {
            return "LAN-PARTY" to cleaned
        }
        return null
    }

    fun joinPartyGuest(
        rawInviteOrEndpoint: String,
        guestName: String,
        moodKey: String
    ): Boolean {
        val parsed = parseHostEndpoint(rawInviteOrEndpoint) ?: run {
            _state.value = _state.value.copy(statusMessage = "Tap a nearby party or enter any Party Code (e.g. BNZ-4821)")
            return false
        }
        leaveOrEndParty()
        val (roomHint, endpoint) = parsed
        val cleanName = guestName.trim().ifBlank { "Party Guest" }.take(20)
        val useCloudFirst = endpoint == "CLOUD_RELAY" || endpoint.isBlank()
        isCloudGuestMode = useCloudFirst

        _state.value = _state.value.copy(
            role = BounzePartyRole.GUEST,
            roomCode = roomHint,
            hostEndpoint = if (useCloudFirst) "" else endpoint,
            inviteDeepLink = "$SHARE_SITE_BASE?party=$roomHint",
            myName = cleanName,
            myMoodKey = moodKey,
            statusMessage = if (useCloudFirst) "CONNECTING VIA GLOBAL RELAY · $roomHint..." else "JOINING PARTY $roomHint...",
            isConnected = false
        )

        guestPollJob = scope.launch {
            val joinPayload = JSONObject().apply {
                put("cmd", "JOIN")
                put("id", myId)
                put("name", cleanName)
                put("moodKey", moodKey)
            }
            if (!useCloudFirst) {
                postJson("http://$endpoint/join", joinPayload)
            } else {
                sendCloudGuestCommand(roomHint, joinPayload)
            }
            var lastLoadedTrackId = ""
            var cachedHostLrc: String? = null
            var failCount = 0
            val cloudTopic = cloudTopicForCode(roomHint)

            while (isActive) {
                val t0 = System.currentTimeMillis()
                var jsonText: String? = null
                var fetchedViaCloud = isCloudGuestMode
                if (!isCloudGuestMode && endpoint.isNotBlank() && endpoint != "CLOUD_RELAY") {
                    jsonText = getText("http://$endpoint/state")
                    if (jsonText == null && failCount >= 1) {
                        // Seamlessly fail over to Global Cloud Relay if Wi-Fi LAN unreachable!
                        fetchedViaCloud = true
                    }
                }
                if (jsonText == null && (isCloudGuestMode || fetchedViaCloud)) {
                    val ndjson = getText("$CLOUD_RELAY_BASE/$cloudTopic/json?poll=1&since=90s")
                    val latestMsg = ndjson?.lineSequence()
                        ?.map { it.trim() }
                        ?.filter { it.startsWith("{") }
                        ?.mapNotNull { runCatching { JSONObject(it).optString("message") }.getOrNull() }
                        ?.lastOrNull { it.trimStart().startsWith("{") }
                    if (!latestMsg.isNullOrBlank()) {
                        jsonText = latestMsg
                        isCloudGuestMode = true
                        fetchedViaCloud = true
                    }
                }
                val rtt = (System.currentTimeMillis() - t0).coerceIn(0L, 1_800L)
                if (jsonText == null) {
                    failCount++
                    _state.value = _state.value.copy(
                        isConnected = false,
                        statusMessage = if (failCount >= 3) "WAITING FOR HOST ($roomHint)..." else "CONNECTING TO PARTY $roomHint..."
                    )
                    delay(1_500L)
                    continue
                }
                failCount = 0
                runCatching {
                    val obj = JSONObject(jsonText)
                    val code = obj.optString("roomCode", roomHint)
                    val allowCtrl = obj.optBoolean("allowGuestControl", true)
                    val npObj = obj.optJSONObject("nowPlaying")
                    val np = if (npObj != null) {
                        BounzePartyNowPlaying(
                            trackId = npObj.optString("trackId"),
                            title = npObj.optString("title"),
                            artist = npObj.optString("artist"),
                            album = npObj.optString("album"),
                            artUri = npObj.optString("artUri"),
                            youtubeVideoId = npObj.optString("youtubeVideoId"),
                            durationMs = npObj.optLong("durationMs"),
                            positionMs = npObj.optLong("positionMs"),
                            isPlaying = npObj.optBoolean("isPlaying"),
                            serverWallMs = npObj.optLong("serverWallMs"),
                            isLocalStreamable = npObj.optBoolean("isLocalStreamable") && !fetchedViaCloud,
                            audioExt = npObj.optString("audioExt", "mp3"),
                            hasLrc = npObj.optBoolean("hasLrc"),
                            lrcOffsetMs = npObj.optLong("lrcOffsetMs")
                        )
                    } else BounzePartyNowPlaying()

                    val mems = ArrayList<BounzePartyMember>()
                    obj.optJSONArray("members")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val m = arr.getJSONObject(i)
                            mems.add(
                                BounzePartyMember(
                                    id = m.optString("id"),
                                    name = m.optString("name"),
                                    moodKey = m.optString("moodKey", "DANCING_GROOVE"),
                                    isHost = m.optBoolean("isHost")
                                )
                            )
                        }
                    }
                    val qItems = ArrayList<BounzePartyQueueItem>()
                    obj.optJSONArray("queue")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val q = arr.getJSONObject(i)
                            qItems.add(
                                BounzePartyQueueItem(
                                    id = q.optString("id"),
                                    title = q.optString("title"),
                                    artist = q.optString("artist"),
                                    album = q.optString("album"),
                                    artUri = q.optString("artUri"),
                                    youtubeVideoId = q.optString("youtubeVideoId"),
                                    durationMs = q.optLong("durationMs"),
                                    addedBy = q.optString("addedBy"),
                                    votes = q.optInt("votes", 1)
                                )
                            )
                        }
                    }
                    val reacts = ArrayList<BounzePartyReaction>()
                    obj.optJSONArray("reactions")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val r = arr.getJSONObject(i)
                            reacts.add(
                                BounzePartyReaction(
                                    id = r.optString("id"),
                                    senderName = r.optString("senderName"),
                                    label = r.optString("label"),
                                    accentHex = r.optString("accentHex", "#CCFF00"),
                                    timestampMs = r.optLong("timestampMs")
                                )
                            )
                        }
                    }

                    if (np.trackId.isNotBlank() && np.trackId != lastLoadedTrackId) {
                        lastLoadedTrackId = np.trackId
                        cachedHostLrc = if (!fetchedViaCloud && np.hasLrc) getText("http://$endpoint/lrc") else null
                    }

                    val elapsedSinceServer = if (np.isPlaying && np.serverWallMs > 0L) {
                        (System.currentTimeMillis() - np.serverWallMs).coerceIn(0L, 12_000L)
                    } else 0L
                    val targetPosMs = (np.positionMs + if (fetchedViaCloud) elapsedSinceServer else (if (np.isPlaying) rtt / 2L else 0L)).coerceAtLeast(0L)
                    val streamUrl = if (!fetchedViaCloud && np.isLocalStreamable) "http://$endpoint/stream?t=${np.trackId.hashCode()}" else null

                    _state.value = _state.value.copy(
                        roomCode = code,
                        allowGuestControl = allowCtrl,
                        nowPlaying = np,
                        members = mems,
                        sharedQueue = qItems,
                        reactions = reacts,
                        isConnected = true,
                        lastSyncDriftMs = rtt / 2L,
                        statusMessage = if (fetchedViaCloud) "GLOBAL PARTY SYNCED · ${mems.size.coerceAtLeast(1)} LISTENING" else "WI-FI PARTY SYNCED · ${mems.size.coerceAtLeast(1)} LISTENING"
                    )

                    if (np.trackId.isNotBlank()) {
                        withContext(Dispatchers.Main) {
                            guestCallbacks?.onSyncHostPlayback(np, streamUrl, cachedHostLrc, targetPosMs)
                        }
                    }
                }
                if (isCloudGuestMode) {
                    sendCloudGuestCommand(roomHint, joinPayload)
                    delay(2_200L)
                } else {
                    postJson("http://$endpoint/join", joinPayload)
                    delay(950L)
                }
            }
        }
        return true
    }

    /**
     * Guest 1-Tap Save: Downloads host's local audio file + synced `.lrc` directly over Wi-Fi
     * straight into the guest's `Music/BOUNZE_Shared` library
     */
    suspend fun downloadHostTrackWithLrc(context: Context): Result<ImportedBounzePack> = withContext(Dispatchers.IO) {
        runCatching {
            val st = _state.value
            if (st.role != BounzePartyRole.GUEST || st.hostEndpoint.isBlank()) {
                error("Join a BOUNZE! Party first.")
            }
            val np = st.nowPlaying
            if (!np.isLocalStreamable || np.title.isBlank()) {
                error("Host is not playing a shareable local track right now.")
            }
            val tmpFile = File(context.cacheDir, "party_dl_${System.currentTimeMillis()}.${np.audioExt}")
            try {
                val conn = (URL("http://${st.hostEndpoint}/stream").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 15000
                }
                try {
                    if (conn.responseCode !in 200..299) error("Host audio stream unavailable")
                    conn.inputStream.use { inp ->
                        FileOutputStream(tmpFile).use { out -> inp.copyTo(out, 32 * 1024) }
                    }
                } finally {
                    conn.disconnect()
                }
                val lrc = if (np.hasLrc) getText("http://${st.hostEndpoint}/lrc").orEmpty() else ""
                LocalTrackLrcSharer.saveReceivedTrackAndLrc(
                    context = context,
                    title = np.title,
                    artist = np.artist,
                    album = np.album,
                    ext = np.audioExt,
                    audioSource = tmpFile,
                    lrcText = lrc,
                    offsetMs = np.lrcOffsetMs
                ) ?: error("Could not save downloaded track.")
            } finally {
                runCatching { tmpFile.delete() }
            }
        }
    }

    fun leaveOrEndParty() {
        hostBeaconJob?.cancel()
        hostBeaconJob = null
        hostCloudRelayJob?.cancel()
        hostCloudRelayJob = null
        hostCloudCmdJob?.cancel()
        hostCloudCmdJob = null
        serverJob?.cancel()
        serverJob = null
        guestPollJob?.cancel()
        guestPollJob = null
        cloudRelayRoomTopic = ""
        isCloudGuestMode = false
        seenCloudCmdIds.clear()
        nsdRegListener?.let { l -> runCatching { nsdManagerRef?.unregisterService(l) } }
        nsdRegListener = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        membersList.clear()
        queueList.clear()
        reactionsList.clear()
        if (discoveryJob?.isActive != true) {
            releaseMulticast()
        }
        _state.value = BounzePartyState(discoveredParties = discoveredPartiesMap.values.sortedByDescending { it.lastSeenMs })
    }

    // Embedded zero-dependency LAN HTTP server
    private fun handleClientSocket(socket: Socket) {
        socket.use { sock ->
            sock.soTimeout = 4000
            val rawIn = BufferedInputStream(sock.getInputStream(), 8192)
            fun readAsciiLine(): String? {
                val sb = StringBuilder()
                while (true) {
                    val b = rawIn.read()
                    if (b == -1) return if (sb.isEmpty()) null else sb.toString()
                    if (b == '\n'.code) break
                    if (b != '\r'.code) sb.append(b.toChar())
                    if (sb.length > 4096) break
                }
                return sb.toString()
            }
            val reqLine = readAsciiLine() ?: return
            val parts = reqLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0]
            val path = parts[1].substringBefore("?")

            var contentLength = 0
            var rangeHeader = ""
            while (true) {
                val line = readAsciiLine() ?: break
                if (line.isBlank()) break
                if (line.startsWith("Content-Length:", ignoreCase = true)) {
                    contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                } else if (line.startsWith("Range:", ignoreCase = true)) {
                    rangeHeader = line.substringAfter(":").trim()
                }
            }
            val bodyStr = if (contentLength > 0 && contentLength < 65_536) {
                val bytes = ByteArray(contentLength)
                var read = 0
                while (read < contentLength) {
                    val r = rawIn.read(bytes, read, contentLength - read)
                    if (r <= 0) break
                    read += r
                }
                String(bytes, 0, read, Charsets.UTF_8)
            } else ""

            val out = sock.getOutputStream()
            when {
                method == "GET" && path == "/state" -> {
                    pruneStaleMembers()
                    val payload = buildStateJson().toString().toByteArray(Charsets.UTF_8)
                    writeHttpBytes(out, "200 OK", "application/json", payload)
                }
                method == "GET" && path == "/lrc" -> {
                    val lrcBytes = hostLrcRef.get().toByteArray(Charsets.UTF_8)
                    writeHttpBytes(out, "200 OK", "text/plain; charset=utf-8", lrcBytes)
                }
                method == "GET" && path == "/cover" -> {
                    serveHostTrackCover(out)
                }
                method == "GET" && path == "/stream" -> {
                    streamHostLocalAudio(out, rangeHeader)
                }
                method == "POST" && path == "/join" -> {
                    runCatching {
                        val j = JSONObject(bodyStr)
                        val gid = j.optString("id").ifBlank { UUID.randomUUID().toString().take(8) }
                        val gName = j.optString("name", "Guest").take(20)
                        val gMood = j.optString("moodKey", "DANCING_GROOVE")
                        val existingIdx = membersList.indexOfFirst { it.id == gid }
                        val updatedMember = BounzePartyMember(
                            id = gid,
                            name = gName,
                            moodKey = gMood,
                            isHost = false,
                            lastSeenMs = System.currentTimeMillis()
                        )
                        if (existingIdx >= 0) {
                            val prev = membersList[existingIdx]
                            membersList[existingIdx] = updatedMember
                            if (prev.name != gName || prev.moodKey != gMood) {
                                _state.value = _state.value.copy(members = membersList.toList())
                            }
                        } else {
                            membersList.add(updatedMember)
                            _state.value = _state.value.copy(members = membersList.toList())
                        }
                    }
                    writeHttpBytes(out, "200 OK", "application/json", """{"ok":true}""".toByteArray())
                }
                method == "POST" && path == "/queue/add" -> {
                    runCatching {
                        val j = JSONObject(bodyStr)
                        val item = BounzePartyQueueItem(
                            id = j.optString("id").ifBlank { UUID.randomUUID().toString() },
                            title = j.optString("title", "Track"),
                            artist = j.optString("artist", "Artist"),
                            album = j.optString("album"),
                            artUri = j.optString("artUri"),
                            youtubeVideoId = j.optString("youtubeVideoId"),
                            durationMs = j.optLong("durationMs"),
                            addedBy = j.optString("addedBy", "Guest")
                        )
                        if (queueList.none { it.id == item.id }) {
                            queueList.add(item)
                            _state.value = _state.value.copy(sharedQueue = queueList.toList())
                            scope.launch(Dispatchers.Main) { hostCallbacks?.onRemoteQueueTrackAdded(item) }
                        }
                    }
                    writeHttpBytes(out, "200 OK", "application/json", """{"ok":true}""".toByteArray())
                }
                method == "POST" && path == "/react" -> {
                    runCatching {
                        val j = JSONObject(bodyStr)
                        reactionsList.add(
                            BounzePartyReaction(
                                id = UUID.randomUUID().toString().take(8),
                                senderName = j.optString("senderName", "Guest"),
                                label = j.optString("label", "BOUNZE!"),
                                accentHex = j.optString("accentHex", "#CCFF00"),
                                timestampMs = System.currentTimeMillis()
                            )
                        )
                        while (reactionsList.size > 16) reactionsList.removeAt(0)
                        _state.value = _state.value.copy(reactions = reactionsList.toList())
                    }
                    writeHttpBytes(out, "200 OK", "application/json", """{"ok":true}""".toByteArray())
                }
                method == "POST" && path == "/control" -> {
                    if (_state.value.allowGuestControl) {
                        runCatching {
                            val j = JSONObject(bodyStr)
                            val act = j.optString("action")
                            val seek = j.optLong("seekMs", 0L)
                            scope.launch(Dispatchers.Main) { hostCallbacks?.onRemoteControl(act, seek) }
                        }
                    }
                    writeHttpBytes(out, "200 OK", "application/json", """{"ok":true}""".toByteArray())
                }
                else -> {
                    writeHttpBytes(out, "404 Not Found", "text/plain", "Not Found".toByteArray())
                }
            }
        }
    }

    private fun serveHostTrackCover(out: java.io.OutputStream) {
        val ctx = hostContextRef.get()
        val track = hostTrackRef.get()
        val artUri = track?.artUri?.trim().orEmpty()
        if (ctx == null || artUri.isBlank()) {
            writeHttpBytes(out, "404 Not Found", "text/plain", "No cover".toByteArray())
            return
        }
        val bytes = runCatching {
            when {
                artUri.startsWith("file://") -> File(Uri.parse(artUri).path ?: return@runCatching null).takeIf { it.exists() }?.readBytes()
                artUri.startsWith("/") -> File(artUri).takeIf { it.exists() }?.readBytes()
                artUri.startsWith("content://") -> ctx.contentResolver.openInputStream(Uri.parse(artUri))?.use { it.readBytes() }
                else -> null
            }
        }.getOrNull()
        if (bytes == null || bytes.isEmpty()) {
            writeHttpBytes(out, "404 Not Found", "text/plain", "No cover".toByteArray())
            return
        }
        writeHttpBytes(out, "200 OK", "image/jpeg", bytes)
    }

    private fun streamHostLocalAudio(out: java.io.OutputStream, rangeHeader: String = "") {
        val ctx = hostContextRef.get()
        val track = hostTrackRef.get()
        if (ctx == null || track == null || !LocalTrackLrcSharer.isLocalShareableTrack(track)) {
            writeHttpBytes(out, "404 Not Found", "text/plain", "No local stream".toByteArray())
            return
        }
        val uriStr = track.uriString.trim()
        val directFile = when {
            uriStr.startsWith("/") -> File(uriStr).takeIf { it.exists() && it.canRead() }
            uriStr.startsWith("file://") -> Uri.parse(uriStr).path?.let { File(it) }?.takeIf { it.exists() && it.canRead() }
            else -> null
        }
        val mime = when {
            track.codec.contains("flac", true) -> "audio/flac"
            track.codec.contains("wav", true) -> "audio/wav"
            track.codec.contains("m4a", true) -> "audio/mp4"
            else -> "audio/mpeg"
        }
        if (directFile != null) {
            val totalLen = directFile.length()
            val rangeMatch = Regex("""bytes=(\d+)-(\d*)""").find(rangeHeader)
            val start = rangeMatch?.groupValues?.getOrNull(1)?.toLongOrNull()?.coerceIn(0L, (totalLen - 1L).coerceAtLeast(0L)) ?: 0L
            val end = rangeMatch?.groupValues?.getOrNull(2)?.toLongOrNull()?.coerceIn(start, (totalLen - 1L).coerceAtLeast(start)) ?: (totalLen - 1L).coerceAtLeast(0L)
            val chunkLen = (end - start + 1L).coerceAtLeast(0L)
            val header = if (rangeMatch != null && totalLen > 0L) {
                "HTTP/1.1 206 Partial Content\r\nContent-Type: $mime\r\nAccept-Ranges: bytes\r\nContent-Range: bytes $start-$end/$totalLen\r\nContent-Length: $chunkLen\r\nConnection: close\r\n\r\n"
            } else {
                "HTTP/1.1 200 OK\r\nContent-Type: $mime\r\nAccept-Ranges: bytes\r\nContent-Length: $totalLen\r\nConnection: close\r\n\r\n"
            }
            out.write(header.toByteArray(Charsets.US_ASCII))
            FileInputStream(directFile).use { fis ->
                if (start > 0L) fis.skip(start)
                val buf = ByteArray(32 * 1024)
                var remaining = chunkLen
                while (remaining > 0L) {
                    val r = fis.read(buf, 0, minOf(buf.size.toLong(), remaining).toInt())
                    if (r <= 0) break
                    out.write(buf, 0, r)
                    remaining -= r
                }
            }
            out.flush()
            return
        }
        val stream = runCatching { ctx.contentResolver.openInputStream(Uri.parse(uriStr)) }.getOrNull()
        if (stream == null) {
            writeHttpBytes(out, "404 Not Found", "text/plain", "Cannot open audio".toByteArray())
            return
        }
        val header = "HTTP/1.1 200 OK\r\nContent-Type: $mime\r\nConnection: close\r\n\r\n"
        out.write(header.toByteArray(Charsets.US_ASCII))
        BufferedInputStream(stream).use { bis ->
            bis.copyTo(out, 32 * 1024)
        }
        out.flush()
    }

    private fun writeHttpBytes(out: java.io.OutputStream, status: String, contentType: String, body: ByteArray) {
        val header = "HTTP/1.1 $status\r\nContent-Type: $contentType\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n"
        out.write(header.toByteArray(Charsets.US_ASCII))
        out.write(body)
        out.flush()
    }

    private fun pruneStaleMembers() {
        val now = System.currentTimeMillis()
        val removed = membersList.removeAll { !it.isHost && now - it.lastSeenMs > 12_000L }
        if (removed) _state.value = _state.value.copy(members = membersList.toList())
    }

    private fun buildStateJson(): JSONObject {
        val st = _state.value
        val np = st.nowPlaying
        val liveElapsed = if (np.isPlaying && np.serverWallMs > 0L) {
            (System.currentTimeMillis() - np.serverWallMs).coerceIn(0L, 600_000L)
        } else 0L
        val curPos = (np.positionMs + liveElapsed).coerceAtMost(np.durationMs.coerceAtLeast(np.positionMs))
        return JSONObject().apply {
            put("roomCode", st.roomCode)
            put("allowGuestControl", st.allowGuestControl)
            put("nowPlaying", JSONObject().apply {
                put("trackId", np.trackId)
                put("title", np.title)
                put("artist", np.artist)
                put("album", np.album)
                put("artUri", np.artUri)
                put("youtubeVideoId", np.youtubeVideoId)
                put("durationMs", np.durationMs)
                put("positionMs", curPos)
                put("isPlaying", np.isPlaying)
                put("serverWallMs", System.currentTimeMillis())
                put("isLocalStreamable", np.isLocalStreamable)
                put("audioExt", np.audioExt)
                put("hasLrc", np.hasLrc)
                put("lrcOffsetMs", np.lrcOffsetMs)
            })
            put("members", JSONArray().apply {
                membersList.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("name", m.name)
                        put("moodKey", m.moodKey)
                        put("isHost", m.isHost)
                    })
                }
            })
            put("queue", JSONArray().apply {
                queueList.forEach { q ->
                    put(JSONObject().apply {
                        put("id", q.id)
                        put("title", q.title)
                        put("artist", q.artist)
                        put("album", q.album)
                        put("artUri", q.artUri)
                        put("youtubeVideoId", q.youtubeVideoId)
                        put("durationMs", q.durationMs)
                        put("addedBy", q.addedBy)
                        put("votes", q.votes)
                    })
                }
            })
            put("reactions", JSONArray().apply {
                reactionsList.takeLast(8).forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("senderName", r.senderName)
                        put("label", r.label)
                        put("accentHex", r.accentHex)
                        put("timestampMs", r.timestampMs)
                    })
                }
            })
        }
    }

    private fun getText(urlStr: String): String? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 2500
            readTimeout = 2500
            requestMethod = "GET"
        }
        try {
            if (conn.responseCode in 200..299) conn.inputStream.bufferedReader().use { it.readText() } else null
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun postPlainText(urlStr: String, bodyText: String): Boolean = runCatching {
        val bytes = bodyText.toByteArray(Charsets.UTF_8)
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 4_000
            readTimeout = 4_000
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "text/plain; charset=utf-8")
            setFixedLengthStreamingMode(bytes.size)
        }
        try {
            conn.outputStream.use { it.write(bytes) }
            conn.responseCode in 200..299
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(false)

    private fun postJson(urlStr: String, body: JSONObject): Boolean = runCatching {
        val bytes = body.toString().toByteArray(Charsets.UTF_8)
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 2500
            readTimeout = 2500
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setFixedLengthStreamingMode(bytes.size)
        }
        try {
            conn.outputStream.use { it.write(bytes) }
            conn.responseCode in 200..299
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(false)
}
