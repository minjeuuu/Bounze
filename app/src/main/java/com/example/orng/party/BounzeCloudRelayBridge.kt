package com.example.orng.party

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

data class CloudRelayDropResult(
    val code: String,
    val shareUrl: String,
    val fileName: String,
    val byteSize: Long
)

object BounzeCloudRelayBridge {

    private const val RELAY_BASE = "https://ntfy.sh"
    private const val FILE_DROP_BASE = "https://transfer.sh"
    private const val PUBLIC_WEB_BASE = "https://bounze.app"
    private val codeChars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val rng = SecureRandom()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    fun generateCleanRoomCode(length: Int = 6): String = buildString(length) {
        repeat(length) { append(codeChars[rng.nextInt(codeChars.length)]) }
    }

    fun buildPublicPartyInviteUrl(roomCode: String): String {
        val clean = roomCode.uppercase().filter { it.isLetterOrDigit() }.take(8)
        return "$PUBLIC_WEB_BASE/party/$clean"
    }

    fun buildCleanPartyShareText(roomCode: String, trackTitle: String? = null): String {
        val clean = roomCode.uppercase().filter { it.isLetterOrDigit() }.take(8)
        val url = buildPublicPartyInviteUrl(clean)
        val nowPart = trackTitle?.takeIf { it.isNotBlank() }?.let { " | Playing: $it" }.orEmpty()
        return "Join my listening room$nowPart\nRoom Code: $clean\nLink: $url"
    }

    suspend fun publishPartyState(roomCode: String, payload: JSONObject): Boolean = withContext(Dispatchers.IO) {
        val topic = "bz_party_${roomCode.uppercase().filter { it.isLetterOrDigit() }}"
        runCatching {
            val req = Request.Builder()
                .url("$RELAY_BASE/$topic")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    suspend fun pollLatestPartyState(roomCode: String): JSONObject? = withContext(Dispatchers.IO) {
        val topic = "bz_party_${roomCode.uppercase().filter { it.isLetterOrDigit() }}"
        runCatching {
            val req = Request.Builder()
                .url("$RELAY_BASE/$topic/json?poll=1&since=90s")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val lines = resp.body?.string().orEmpty().lines().filter { it.isNotBlank() }
                val last = lines.lastOrNull() ?: return@runCatching null
                val env = JSONObject(last)
                val msg = env.optString("message")
                if (msg.startsWith("{")) JSONObject(msg) else null
            }
        }.getOrNull()
    }

    suspend fun uploadFileOverInternet(file: File): Result<CloudRelayDropResult> = withContext(Dispatchers.IO) {
        runCatching {
            val dropCode = generateCleanRoomCode(6)
            val safeName = file.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val req = Request.Builder()
                .url("$FILE_DROP_BASE/$safeName")
                .header("Max-Downloads", "5")
                .header("Max-Days", "1")
                .put(file.asRequestBody("application/octet-stream".toMediaType()))
                .build()
            val uploadedUrl = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Upload failed (HTTP ${resp.code})")
                resp.body?.string()?.trim().orEmpty()
            }
            if (uploadedUrl.isBlank()) error("Empty transfer response")

            val meta = JSONObject().apply {
                put("url", uploadedUrl)
                put("name", file.name)
                put("size", file.length())
            }
            val topicReq = Request.Builder()
                .url("$RELAY_BASE/bz_drop_$dropCode")
                .post(meta.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(topicReq).execute().close()

            CloudRelayDropResult(
                code = dropCode,
                shareUrl = "$PUBLIC_WEB_BASE/drop/$dropCode",
                fileName = file.name,
                byteSize = file.length()
            )
        }
    }

    suspend fun downloadFileByCode(dropCode: String, destDir: File): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = dropCode.uppercase().filter { it.isLetterOrDigit() }
            val metaReq = Request.Builder()
                .url("$RELAY_BASE/bz_drop_$clean/json?poll=1&since=24h")
                .get()
                .build()
            val metaJson = client.newCall(metaReq).execute().use { resp ->
                val line = resp.body?.string().orEmpty().lines().lastOrNull { it.isNotBlank() }
                    ?: error("Transfer code not found or expired")
                JSONObject(JSONObject(line).getString("message"))
            }
            val dlUrl = metaJson.getString("url")
            val name = metaJson.optString("name", "track_$clean.flac")
            if (!destDir.exists()) destDir.mkdirs()
            val outFile = File(destDir, name)
            val dlReq = Request.Builder().url(dlUrl).get().build()
            client.newCall(dlReq).execute().use { resp ->
                if (!resp.isSuccessful) error("Download failed (HTTP ${resp.code})")
                resp.body?.byteStream()?.use { input ->
                    FileOutputStream(outFile).use { output -> input.copyTo(output) }
                } ?: error("Empty file stream")
            }
            outFile
        }
    }
}
