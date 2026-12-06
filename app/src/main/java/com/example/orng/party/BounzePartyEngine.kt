package com.example.orng.party

import android.content.Context
import android.net.Uri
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
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.util.Locale
import java.util.UUID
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

data class BounzePartyState(
    val role: BounzePartyRole = BounzePartyRole.IDLE,
    val roomCode: String = "",
    val hostEndpoint: String = "", // e.g. 192.168.1.12:49182
    val inviteDeepLink: String = "",
    val myName: String = "Bounzer",
    val myMoodKey: String = "UPBEAT_PARTY_JUMP",
    val allowGuestControl: Boolean = true,
    val nowPlaying: BounzePartyNowPlaying = BounzePartyNowPlaying(),
    val members: List<BounzePartyMember> = emptyList(),
    val sharedQueue: List<BounzePartyQueueItem> = emptyList(),
    val reactions: List<BounzePartyReaction> = emptyList(),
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
 * BOUNZE! PARTY — Real Live Collaborative Listening Jam Engine (like Spotify Jam, built for BOUNZE!).
 *
 * Works with ZERO accounts or subscriptions over local Wi-Fi / Hotspot via an embedded zero-dependency
 * HTTP/JSON + Local Audio Streamer ServerSocket:
 * - Host broadcasts live playback state, shared queue, Bounzy crew avatars, floating reaction stamps,
 *   AND streams local audio files + synced `.lrc` lyrics directly to friends' phones over `/stream` & `/lrc`!
 * - Guests join via Scannable QR Code, `bounze://party/...` Deep Link, or Host IP:Port code, stay
 *   drift-locked within ~180ms, add tracks to the live shared queue, react live, and can save the
 *   host's local track + synced LRC straight to their library in 1 tap!
 */
object BounzePartyEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(BounzePartyState())
    val state: StateFlow<BounzePartyState> = _state.asStateFlow()

    private val myId = UUID.randomUUID().toString().take(8)
    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private var guestPollJob: Job? = null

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

    fun getLocalWifiIp(): String {
        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces()
            while (ifaces != null && ifaces.hasMoreElements()) {
                val ni = ifaces.nextElement()
                if (!ni.isUp || ni.isLoopback) continue
                val addrs = ni.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress.orEmpty()
                        if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                            return ip
                        }
                    }
                }
            }
        }
        return "127.0.0.1"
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
        val deepLink = "bounze://party/$code?host=$endpoint"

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
            isConnected = sock != null,
            statusMessage = if (sock != null) "LIVE ON WI-FI · $endpoint" else "LOCAL PARTY READY"
        )

        if (sock != null) {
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
        _state.value = _state.value.copy(nowPlaying = np)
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
            }
        } else if (st.role == BounzePartyRole.GUEST && st.hostEndpoint.isNotBlank()) {
            scope.launch {
                val body = JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("artist", item.artist)
                    put("album", item.album)
                    put("artUri", item.artUri)
                    put("youtubeVideoId", item.youtubeVideoId)
                    put("durationMs", item.durationMs)
                    put("addedBy", st.myName)
                }
                postJson("http://${st.hostEndpoint}/queue/add", body)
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
        } else if (st.role == BounzePartyRole.GUEST && st.hostEndpoint.isNotBlank()) {
            scope.launch {
                val body = JSONObject().apply {
                    put("senderName", st.myName)
                    put("label", label)
                    put("accentHex", accentHex)
                }
                postJson("http://${st.hostEndpoint}/react", body)
            }
        }
    }

    fun sendGuestPlaybackControl(action: String, seekMs: Long = 0L) {
        val st = _state.value
        if (st.role == BounzePartyRole.HOST) {
            hostCallbacks?.onRemoteControl(action, seekMs)
            return
        }
        if (st.role == BounzePartyRole.GUEST && st.allowGuestControl && st.hostEndpoint.isNotBlank()) {
            scope.launch {
                val body = JSONObject().apply {
                    put("action", action)
                    put("seekMs", seekMs)
                    put("senderId", myId)
                }
                postJson("http://${st.hostEndpoint}/control", body)
            }
        }
    }

    fun parseHostEndpoint(rawInput: String): Pair<String, String>? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null
        if (trimmed.startsWith("bounze://party", ignoreCase = true)) {
            val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
            val host = uri.getQueryParameter("host")?.trim().orEmpty()
            val code = uri.lastPathSegment?.trim().orEmpty().ifBlank { "PARTY" }
            if (host.contains(":")) return code to host
        }
        // Accept raw IP:PORT directly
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
            _state.value = _state.value.copy(statusMessage = "Enter host IP:PORT or scan/paste bounze://party invite link")
            return false
        }
        leaveOrEndParty()
        val (roomHint, endpoint) = parsed
        val cleanName = guestName.trim().ifBlank { "Party Guest" }.take(20)

        _state.value = BounzePartyState(
            role = BounzePartyRole.GUEST,
            roomCode = roomHint,
            hostEndpoint = endpoint,
            inviteDeepLink = "bounze://party/$roomHint?host=$endpoint",
            myName = cleanName,
            myMoodKey = moodKey,
            statusMessage = "CONNECTING TO $endpoint...",
            isConnected = false
        )

        guestPollJob = scope.launch {
            // Announce guest arrival
            postJson(
                "http://$endpoint/join",
                JSONObject().apply {
                    put("id", myId)
                    put("name", cleanName)
                    put("moodKey", moodKey)
                }
            )
            var lastLoadedTrackId = ""
            var cachedHostLrc: String? = null
            var failCount = 0

            while (isActive) {
                val t0 = System.currentTimeMillis()
                val jsonText = getText("http://$endpoint/state")
                val rtt = (System.currentTimeMillis() - t0).coerceIn(0L, 1_500L)
                if (jsonText == null) {
                    failCount++
                    _state.value = _state.value.copy(
                        isConnected = false,
                        statusMessage = if (failCount >= 3) "HOST DISCONNECTED · RETRYING..." else "CONNECTING TO HOST..."
                    )
                    delay(1_400L)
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
                            isLocalStreamable = npObj.optBoolean("isLocalStreamable"),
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

                    // Fetch host's synced LRC automatically whenever track changes!
                    if (np.trackId.isNotBlank() && np.trackId != lastLoadedTrackId) {
                        lastLoadedTrackId = np.trackId
                        cachedHostLrc = if (np.hasLrc) getText("http://$endpoint/lrc") else null
                    }

                    val targetPosMs = (np.positionMs + if (np.isPlaying) (rtt / 2L) else 0L).coerceAtLeast(0L)
                    val streamUrl = if (np.isLocalStreamable) "http://$endpoint/stream?t=${np.trackId.hashCode()}" else null

                    _state.value = _state.value.copy(
                        roomCode = code,
                        allowGuestControl = allowCtrl,
                        nowPlaying = np,
                        members = mems,
                        sharedQueue = qItems,
                        reactions = reacts,
                        isConnected = true,
                        lastSyncDriftMs = rtt / 2L,
                        statusMessage = "SYNCED WITH PARTY · ${mems.size} LISTENING"
                    )

                    if (np.trackId.isNotBlank()) {
                        withContext(Dispatchers.Main) {
                            guestCallbacks?.onSyncHostPlayback(np, streamUrl, cachedHostLrc, targetPosMs)
                        }
                    }
                }
                // Keep heartbeat alive with guest name/mood
                postJson(
                    "http://$endpoint/join",
                    JSONObject().apply {
                        put("id", myId)
                        put("name", cleanName)
                        put("moodKey", moodKey)
                    }
                )
                delay(950L)
            }
        }
        return true
    }

    /**
     * Guest 1-Tap Save: Downloads host's local audio file + synced `.lrc` directly over Wi-Fi
     * straight into the guest's `Music/BOUNZE_Shared` library!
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
        serverJob?.cancel()
        serverJob = null
        guestPollJob?.cancel()
        guestPollJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        membersList.clear()
        queueList.clear()
        reactionsList.clear()
        _state.value = BounzePartyState()
    }

    // ==================== EMBEDDED ZERO-DEPENDENCY LAN HTTP SERVER ====================
    private fun handleClientSocket(socket: Socket) {
        socket.use { sock ->
            sock.soTimeout = 4000
            val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
            val reqLine = reader.readLine() ?: return
            val parts = reqLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0]
            val path = parts[1].substringBefore("?")

            var contentLength = 0
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isBlank()) break
                if (line.startsWith("Content-Length:", ignoreCase = true)) {
                    contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                }
            }
            val bodyStr = if (contentLength > 0 && contentLength < 65_536) {
                val buf = CharArray(contentLength)
                var read = 0
                while (read < contentLength) {
                    val r = reader.read(buf, read, contentLength - read)
                    if (r <= 0) break
                    read += r
                }
                String(buf, 0, read)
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
                method == "GET" && path == "/stream" -> {
                    streamHostLocalAudio(out)
                }
                method == "POST" && path == "/join" -> {
                    runCatching {
                        val j = JSONObject(bodyStr)
                        val gid = j.optString("id").ifBlank { UUID.randomUUID().toString().take(8) }
                        val gName = j.optString("name", "Guest").take(20)
                        val gMood = j.optString("moodKey", "DANCING_GROOVE")
                        membersList.removeAll { it.id == gid }
                        membersList.add(BounzePartyMember(id = gid, name = gName, moodKey = gMood, isHost = false))
                        _state.value = _state.value.copy(members = membersList.toList())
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

    private fun streamHostLocalAudio(out: java.io.OutputStream) {
        val ctx = hostContextRef.get()
        val track = hostTrackRef.get()
        if (ctx == null || track == null || !LocalTrackLrcSharer.isLocalShareableTrack(track)) {
            writeHttpBytes(out, "404 Not Found", "text/plain", "No local stream".toByteArray())
            return
        }
        val uriStr = track.uriString.trim()
        val stream = runCatching {
            when {
                uriStr.startsWith("/") -> FileInputStream(File(uriStr))
                uriStr.startsWith("file://") -> FileInputStream(File(Uri.parse(uriStr).path ?: return@runCatching null))
                else -> ctx.contentResolver.openInputStream(Uri.parse(uriStr))
            }
        }.getOrNull()
        if (stream == null) {
            writeHttpBytes(out, "404 Not Found", "text/plain", "Cannot open audio".toByteArray())
            return
        }
        val mime = when {
            track.codec.contains("flac", true) -> "audio/flac"
            track.codec.contains("wav", true) -> "audio/wav"
            track.codec.contains("m4a", true) -> "audio/mp4"
            else -> "audio/mpeg"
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
