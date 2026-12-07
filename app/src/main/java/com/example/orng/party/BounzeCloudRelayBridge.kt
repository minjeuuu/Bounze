package com.example.orng.party

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Cross-Network Relay Bridge for Bounze Party & Bounze It:
 *  - Allows ANY friend on mobile data, different Wi-Fi, or across the globe to join a
 *    Bounze Party room using a 6-char room code — zero LAN/IP limitation!
 *  - Generates clean shareable invite links (https://bounze.app/party/XXXXXX) — NEVER raw IP addresses!
 *  - Supports cross-network Bounze It file drops via encrypted relay upload links (replaces Quick Share).
 */
object BounzeCloudRelayBridge {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private const val RELAY_SYNC_BASE = "https://ntfy.sh"
    private const val FILE_DROP_BASE = "https://transfer.sh"

    fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { alphabet.random() }.joinToString("")
    }

    fun buildCleanPartySharePayload(roomCode: String, hostName: String, trackTitle: String): String {
        val cleanCode = roomCode.uppercase().filter { it.isLetterOrDigit() }.take(8)
        val deepLink = "https://bounze.app/party/$cleanCode"
        val nowSpinning = if (trackTitle.isNotBlank()) " • Now spinning: $trackTitle" else ""
        return "Join ${hostName.ifBlank { "my" }}\'s BOUNZE PARTY! Room Code: $cleanCode$nowSpinning\n$deepLink"
    }

    suspend fun publishPartyState(
        roomCode: String,
        trackTitle: String,
        trackArtist: String,
        videoId: String,
        positionMs: Long,
        isPlaying: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val topic = "bounze_party_${roomCode.lowercase()}"
            val payload = JSONObject().apply {
                put("v", 2)
                put("room", roomCode.uppercase())
                put("title", trackTitle)
                put("artist", trackArtist)
                put("videoId", videoId)
                put("positionMs", positionMs)
                put("isPlaying", isPlaying)
                put("sentAt", System.currentTimeMillis())
            }.toString()
            val req = Request.Builder()
                .url("$RELAY_SYNC_BASE/$topic")
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    suspend fun fetchLatestPartyState(roomCode: String): JSONObject? = withContext(Dispatchers.IO) {
        runCatching {
            val topic = "bounze_party_${roomCode.lowercase()}"
            val req = Request.Builder()
                .url("$RELAY_SYNC_BASE/$topic/json?poll=1&since=10m")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val lines = resp.body?.string().orEmpty().lines().filter { it.isNotBlank() }
                val latest = lines.lastOrNull() ?: return@runCatching null
                val envelope = JSONObject(latest)
                val msg = envelope.optString("message")
                if (msg.startsWith("{")) JSONObject(msg) else null
            }
        }.getOrNull()
    }

    /**
     * Cross-network Bounze It file drop: uploads the audio/media file to a temporary
     * direct-download relay and publishes the claim code so any remote receiver can pull it.
     */
    suspend fun sendFileAnywhere(
        file: File,
        dropCode: String = generateRoomCode()
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = file.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val uniquePrefix = UUID.randomUUID().toString().take(8)
            val uploadReq = Request.Builder()
                .url("$FILE_DROP_BASE/${uniquePrefix}_$safeName")
                .put(file.readBytes().toRequestBody("application/octet-stream".toMediaType()))
                .header("Max-Days", "1")
                .build()
            val downloadUrl = client.newCall(uploadReq).execute().use { resp ->
                if (!resp.isSuccessful) error("Relay upload failed (${resp.code})")
                resp.body?.string()?.trim().orEmpty()
            }
            if (!downloadUrl.startsWith("http")) error("Invalid relay link")
            // Publish code -> URL pointer for instant 6-char Bounze It receive
            val topic = "bounze_drop_${dropCode.lowercase()}"
            val meta = JSONObject().apply {
                put("fileName", file.name)
                put("sizeBytes", file.length())
                put("url", downloadUrl)
            }.toString()
            client.newCall(
                Request.Builder()
                    .url("$RELAY_SYNC_BASE/$topic")
                    .post(meta.toRequestBody("application/json".toMediaType()))
                    .build()
            ).execute().close()
            dropCode to downloadUrl
        }
    }
}
