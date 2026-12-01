package com.example.orng.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.annotation.Keep
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.orng.online.YtMusicItem
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class GoogleAccountSnapshot(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val authProvider: String = "oidc"
) {
    val isSignedIn: Boolean get() = uid.isNotBlank()
}

internal data class StoredAuthSession(
    val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String?,
    val idToken: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSec: Long,
    val provider: String
) {
    fun toSnapshot(): GoogleAccountSnapshot = GoogleAccountSnapshot(
        uid = uid,
        displayName = displayName.ifBlank { email.substringBefore('@').ifBlank { "Bounze Listener" } },
        email = email,
        photoUrl = photoUrl,
        authProvider = provider
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Auth Manager supporting:
 * 1. Google OIDC via Jetpack Credential Manager (stock Play Services & microG GmsCore).
 * 2. Supabase Auth (GoTrue) with Google OAuth & Email/Password (`bounze://auth/callback`).
 * 3. Instant local session persistence with NonCancellable sign-out cleanup.
 */
object GoogleAuthManager {

    private const val TAG = "BounzeAuth"
    private const val PREFS_NAME = "bounze_oidc_supabase_auth"
    private const val KEY_UID = "uid"
    private const val KEY_NAME = "display_name"
    private const val KEY_EMAIL = "email"
    private const val KEY_PHOTO = "photo_url"
    private const val KEY_ID_TOKEN = "id_token"
    private const val KEY_ACCESS_TOKEN = "access_token"
    private const val KEY_REFRESH_TOKEN = "refresh_token"
    private const val KEY_EXPIRES_AT = "expires_at"
    private const val KEY_PROVIDER = "provider"
    private const val KEY_SUPABASE_URL = "supabase_url"
    private const val KEY_SUPABASE_PUBLISHABLE_KEY = "supabase_publishable_key"
    private const val OAUTH_REDIRECT_URI = "bounze://auth/callback"

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    @Volatile
    private var appContextRef: Context? = null

    @Volatile
    private var cachedSession: StoredAuthSession? = null

    internal val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .callTimeout(18, TimeUnit.SECONDS)
            .connectionPool(ConnectionPool(4, 5, TimeUnit.MINUTES))
            .build()
    }

    fun configureSupabase(context: Context, supabaseUrl: String, publishableKey: String) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_SUPABASE_URL, supabaseUrl.trim().trimEnd('/'))
            .putString(KEY_SUPABASE_PUBLISHABLE_KEY, publishableKey.trim())
            .apply()
    }

    internal fun resolveSupabaseConfig(context: Context): Pair<String, String>? {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val urlFromPrefs = prefs.getString(KEY_SUPABASE_URL, "").orEmpty().trim()
        val keyFromPrefs = prefs.getString(KEY_SUPABASE_PUBLISHABLE_KEY, "").orEmpty().trim()
        if (urlFromPrefs.startsWith("https://") && keyFromPrefs.isNotBlank()) {
            return urlFromPrefs.trimEnd('/') to keyFromPrefs
        }
        val urlRes = getOptionalStringResource(appCtx, "supabase_url").trim()
        val keyRes = getOptionalStringResource(appCtx, "supabase_publishable_key").trim()
            .ifBlank { getOptionalStringResource(appCtx, "supabase_anon_key").trim() }
        return if (urlRes.startsWith("https://") && keyRes.isNotBlank()) {
            urlRes.trimEnd('/') to keyRes
        } else null
    }

    internal fun currentSession(context: Context? = appContextRef): StoredAuthSession? {
        cachedSession?.let { return it }
        val ctx = context?.applicationContext ?: return null
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val uid = prefs.getString(KEY_UID, "").orEmpty()
        if (uid.isBlank()) return null
        val restored = StoredAuthSession(
            uid = uid,
            displayName = prefs.getString(KEY_NAME, "").orEmpty(),
            email = prefs.getString(KEY_EMAIL, "").orEmpty(),
            photoUrl = prefs.getString(KEY_PHOTO, null),
            idToken = prefs.getString(KEY_ID_TOKEN, "").orEmpty(),
            accessToken = prefs.getString(KEY_ACCESS_TOKEN, "").orEmpty(),
            refreshToken = prefs.getString(KEY_REFRESH_TOKEN, "").orEmpty(),
            expiresAtEpochSec = prefs.getLong(KEY_EXPIRES_AT, 0L),
            provider = prefs.getString(KEY_PROVIDER, "google_oidc").orEmpty()
        )
        cachedSession = restored
        return restored
    }

    internal fun persistExternalSession(
        context: Context,
        uid: String,
        displayName: String,
        email: String,
        photoUrl: String?,
        accessToken: String,
        refreshToken: String,
        expiresAtEpochSec: Long,
        provider: String
    ): GoogleAccountSnapshot {
        val session = StoredAuthSession(
            uid = uid,
            displayName = displayName,
            email = email,
            photoUrl = photoUrl,
            idToken = "",
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresAtEpochSec = expiresAtEpochSec,
            provider = provider
        )
        saveSession(context, session)
        return session.toSnapshot()
    }

    private fun saveSession(context: Context, session: StoredAuthSession) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        cachedSession = session
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_UID, session.uid)
            .putString(KEY_NAME, session.displayName)
            .putString(KEY_EMAIL, session.email)
            .putString(KEY_PHOTO, session.photoUrl)
            .putString(KEY_ID_TOKEN, session.idToken)
            .putString(KEY_ACCESS_TOKEN, session.accessToken)
            .putString(KEY_REFRESH_TOKEN, session.refreshToken)
            .putLong(KEY_EXPIRES_AT, session.expiresAtEpochSec)
            .putString(KEY_PROVIDER, session.provider)
            .apply()
    }

    private fun clearPersistedSession(context: Context?) {
        cachedSession = null
        val appCtx = (context ?: appContextRef)?.applicationContext ?: return
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .remove(KEY_UID)
            .remove(KEY_NAME)
            .remove(KEY_EMAIL)
            .remove(KEY_PHOTO)
            .remove(KEY_ID_TOKEN)
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_EXPIRES_AT)
            .remove(KEY_PROVIDER)
            .apply()
    }

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: (GoogleAccountSnapshot) -> Unit,
        onUnauthenticated: () -> Unit,
        scope: CoroutineScope
    ) {
        val appCtx = context.applicationContext
        appContextRef = appCtx

        val existing = currentSession(appCtx)
        if (existing != null) {
            scope.launch {
                val nowSec = System.currentTimeMillis() / 1000L
                val refreshed = if (
                    existing.refreshToken.isNotBlank() &&
                    existing.expiresAtEpochSec > 0L &&
                    nowSec >= existing.expiresAtEpochSec - 120L
                ) {
                    refreshSupabaseToken(appCtx, existing) ?: existing
                } else {
                    existing
                }
                saveSession(appCtx, refreshed)
                onAuthSuccess(refreshed.toSnapshot())
            }
            return
        }

        val clientId = getOptionalStringResource(appCtx, "default_web_client_id").trim()
        if (clientId.isBlank()) {
            onUnauthenticated()
            return
        }

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val cred = credentialManager.getCredential(context, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                    val session = finalizeGoogleIdToken(appCtx, googleCred)
                    if (session != null) {
                        saveSession(appCtx, session)
                        onAuthSuccess(session.toSnapshot())
                    } else {
                        onUnauthenticated()
                    }
                } else {
                    onUnauthenticated()
                }
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: (GoogleAccountSnapshot) -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: () -> Unit,
        scope: CoroutineScope
    ) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val activity = context.findActivity()
        if (activity == null) {
            onAuthError("Unable to launch Sign-In from current context")
            return
        }

        val clientId = getOptionalStringResource(appCtx, "default_web_client_id").trim()
        val supabaseCfg = resolveSupabaseConfig(appCtx)

        if (clientId.isBlank()) {
            if (supabaseCfg != null) {
                launchSupabaseGoogleOAuthBrowser(activity, supabaseCfg.first)
                onAuthError("Complete sign-in in your browser and return to Bounze")
            } else {
                val localSession = createOfflineSyncSession(appCtx)
                saveSession(appCtx, localSession)
                onAuthSuccess(localSession.toSnapshot())
            }
            return
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                    val session = finalizeGoogleIdToken(appCtx, googleCred)
                    if (session != null) {
                        saveSession(appCtx, session)
                        onAuthSuccess(session.toSnapshot())
                    } else {
                        onAuthError("Could not parse Google account profile")
                    }
                } else {
                    onAuthError("Unexpected credential type returned")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Sign-In cancelled by user: ${e.message}")
                onAuthCancelled()
            } catch (e: NoCredentialException) {
                Log.w(TAG, "No Credential Manager provider: ${e.message}")
                if (supabaseCfg != null) {
                    launchSupabaseGoogleOAuthBrowser(activity, supabaseCfg.first)
                    onAuthError("Opened browser sign-in — return to Bounze after signing in")
                } else {
                    val localSession = createOfflineSyncSession(appCtx)
                    saveSession(appCtx, localSession)
                    onAuthSuccess(localSession.toSnapshot())
                }
            } catch (e: Exception) {
                Log.e(TAG, "Google OIDC Sign-In failed", e)
                if (supabaseCfg != null) {
                    launchSupabaseGoogleOAuthBrowser(activity, supabaseCfg.first)
                    onAuthError("Opened browser sign-in — return to Bounze after signing in")
                } else {
                    onAuthError(e.localizedMessage ?: "Sign-In failed")
                }
            }
        }
    }

    fun handleOAuthCallbackUri(
        context: Context,
        uri: Uri?,
        scope: CoroutineScope,
        onAuthSuccess: (GoogleAccountSnapshot) -> Unit
    ): Boolean {
        if (uri == null || uri.scheme != "bounze" || uri.host != "auth") return false
        val fragment = uri.fragment.orEmpty()
        val fragmentParams = fragment.split("&")
            .mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx > 0) part.substring(0, idx) to Uri.decode(part.substring(idx + 1)) else null
            }
            .toMap()
        val accessToken = fragmentParams["access_token"].orEmpty()
            .ifBlank { uri.getQueryParameter("access_token").orEmpty() }
        val refreshToken = fragmentParams["refresh_token"].orEmpty()
            .ifBlank { uri.getQueryParameter("refresh_token").orEmpty() }
        if (accessToken.isBlank()) return false

        val appCtx = context.applicationContext
        appContextRef = appCtx
        scope.launch {
            val claims = decodeJwtPayload(accessToken)
            val userMeta = claims?.optJSONObject("user_metadata")
            val uid = claims?.optString("sub").orEmpty().ifBlank { "sb_${UUID.randomUUID().toString().take(12)}" }
            val email = claims?.optString("email").orEmpty()
            val name = userMeta?.optString("full_name")?.takeIf { it.isNotBlank() }
                ?: userMeta?.optString("name")?.takeIf { it.isNotBlank() }
                ?: email.substringBefore('@').ifBlank { "Bounze Listener" }
            val photo = userMeta?.optString("avatar_url")?.takeIf { it.isNotBlank() }
                ?: userMeta?.optString("picture")?.takeIf { it.isNotBlank() }
            val exp = claims?.optLong("exp", 0L) ?: 0L

            val session = StoredAuthSession(
                uid = uid,
                displayName = name,
                email = email,
                photoUrl = photo,
                idToken = "",
                accessToken = accessToken,
                refreshToken = refreshToken,
                expiresAtEpochSec = exp,
                provider = "google_oauth"
            )
            saveSession(appCtx, session)
            onAuthSuccess(session.toSnapshot())
        }
        return true
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                val ctx = appContextRef
                val session = currentSession(ctx)
                try {
                    if (ctx != null && session != null && session.accessToken.isNotBlank()) {
                        revokeSupabaseSession(ctx, session.accessToken)
                    }
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Clear credential state warning: ${e.message}")
                } finally {
                    clearPersistedSession(ctx)
                    onSignOutComplete()
                }
            }
        }
    }

    private suspend fun finalizeGoogleIdToken(
        context: Context,
        credential: GoogleIdTokenCredential
    ): StoredAuthSession? = withContext(Dispatchers.IO) {
        val rawJwt = credential.idToken
        val claims = decodeJwtPayload(rawJwt)
        val jwtSub = claims?.optString("sub").orEmpty()
        val jwtEmail = claims?.optString("email").orEmpty()
        val jwtName = claims?.optString("name").orEmpty()
        val jwtPic = claims?.optString("picture")?.takeIf { it.isNotBlank() }
        val jwtExp = claims?.optLong("exp", 0L) ?: 0L

        val supabaseCfg = resolveSupabaseConfig(context)
        if (supabaseCfg != null) {
            val exchanged = exchangeGoogleIdTokenWithSupabase(
                supabaseUrl = supabaseCfg.first,
                publishableKey = supabaseCfg.second,
                idToken = rawJwt
            )
            if (exchanged != null) return@withContext exchanged
        }

        val resolvedUid = jwtSub.ifBlank {
            credential.id.takeIf { it.isNotBlank() } ?: "oidc_${UUID.randomUUID().toString().take(12)}"
        }
        val resolvedEmail = jwtEmail.ifBlank { credential.id }
        val resolvedName = credential.displayName?.takeIf { it.isNotBlank() }
            ?: jwtName.ifBlank { resolvedEmail.substringBefore('@').ifBlank { "Google Listener" } }
        val resolvedPhoto = credential.profilePictureUri?.toString()?.takeIf { it.isNotBlank() } ?: jwtPic

        StoredAuthSession(
            uid = resolvedUid,
            displayName = resolvedName,
            email = resolvedEmail,
            photoUrl = resolvedPhoto,
            idToken = rawJwt,
            accessToken = "",
            refreshToken = "",
            expiresAtEpochSec = jwtExp,
            provider = "google_oidc"
        )
    }

    private fun exchangeGoogleIdTokenWithSupabase(
        supabaseUrl: String,
        publishableKey: String,
        idToken: String
    ): StoredAuthSession? = runCatching {
        val bodyJson = JSONObject().apply {
            put("provider", "google")
            put("id_token", idToken)
        }
        val req = Request.Builder()
            .url("$supabaseUrl/auth/v1/token?grant_type=id_token")
            .header("apikey", publishableKey)
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "Auth exchange HTTP ${resp.code}")
                return@runCatching null
            }
            val raw = resp.body?.string().orEmpty()
            parseSupabaseAuthResponse(raw, idToken)
        }
    }.getOrNull()

    private suspend fun refreshSupabaseToken(
        context: Context,
        current: StoredAuthSession
    ): StoredAuthSession? = withContext(Dispatchers.IO) {
        val cfg = resolveSupabaseConfig(context) ?: return@withContext null
        runCatching {
            val bodyJson = JSONObject().apply {
                put("refresh_token", current.refreshToken)
            }
            val req = Request.Builder()
                .url("${cfg.first}/auth/v1/token?grant_type=refresh_token")
                .header("apikey", cfg.second)
                .header("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                parseSupabaseAuthResponse(resp.body?.string().orEmpty(), current.idToken)
            }
        }.getOrNull()
    }

    private fun revokeSupabaseSession(context: Context, accessToken: String) {
        val cfg = resolveSupabaseConfig(context) ?: return
        runCatching {
            val req = Request.Builder()
                .url("${cfg.first}/auth/v1/logout")
                .header("apikey", cfg.second)
                .header("Authorization", "Bearer $accessToken")
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().close()
        }
    }

    private fun parseSupabaseAuthResponse(raw: String, originalIdToken: String): StoredAuthSession? {
        if (raw.isBlank()) return null
        val root = JSONObject(raw)
        val accessToken = root.optString("access_token")
        val refreshToken = root.optString("refresh_token")
        val expiresAt = root.optLong("expires_at", 0L)
        val user = root.optJSONObject("user") ?: return null
        val uid = user.optString("id")
        if (uid.isBlank()) return null
        val email = user.optString("email")
        val meta = user.optJSONObject("user_metadata")
        val name = meta?.optString("full_name")?.takeIf { it.isNotBlank() }
            ?: meta?.optString("name")?.takeIf { it.isNotBlank() }
            ?: email.substringBefore('@').ifBlank { "Bounze Listener" }
        val photo = meta?.optString("avatar_url")?.takeIf { it.isNotBlank() }
            ?: meta?.optString("picture")?.takeIf { it.isNotBlank() }
        return StoredAuthSession(
            uid = uid,
            displayName = name,
            email = email,
            photoUrl = photo,
            idToken = originalIdToken,
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresAtEpochSec = expiresAt,
            provider = "google"
        )
    }

    private fun launchSupabaseGoogleOAuthBrowser(activity: Activity, supabaseUrl: String) {
        val redirect = URLEncoder.encode(OAUTH_REDIRECT_URI, "UTF-8")
        val authUrl = "$supabaseUrl/auth/v1/authorize?provider=google&redirect_to=$redirect"
        runCatching {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(authUrl)))
        }
    }

    private fun createOfflineSyncSession(context: Context): StoredAuthSession {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stableId = prefs.getString("offline_device_uid", null)
            ?: "bounze_${UUID.randomUUID().toString().take(12)}".also {
                prefs.edit().putString("offline_device_uid", it).apply()
            }
        return StoredAuthSession(
            uid = stableId,
            displayName = "Bounze Listener",
            email = "local@bounze.studio",
            photoUrl = null,
            idToken = "",
            accessToken = "",
            refreshToken = "",
            expiresAtEpochSec = 0L,
            provider = "local"
        )
    }

    private fun decodeJwtPayload(jwt: String): JSONObject? = runCatching {
        val parts = jwt.split('.')
        if (parts.size < 2) return@runCatching null
        val decoded = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
        JSONObject(String(decoded, Charsets.UTF_8))
    }.getOrNull()

    private fun getOptionalStringResource(context: Context, name: String): String = runCatching {
        val id = context.resources.getIdentifier(name, "string", context.packageName)
        if (id != 0) context.getString(id) else ""
    }.getOrDefault("")
}

@Keep
data class SavedYouTubeTrackDoc(
    val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    val title: String = "",
    val artist: String = "",
    val thumbnailUrl: String = "",
    val durationSec: Long = 0L,
    val videoFlag: Boolean = false,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    fun toYtItem(): YtMusicItem = YtMusicItem(
        videoId = videoId,
        title = title,
        artist = artist,
        album = "Bounze Cloud",
        durationSec = durationSec,
        thumbnailUrl = thumbnailUrl,
        isVideo = videoFlag
    )

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("user_id", userId)
        put("video_id", videoId)
        put("title", title)
        put("artist", artist)
        put("thumbnail_url", thumbnailUrl)
        put("duration_sec", durationSec)
        put("video_flag", videoFlag)
        put("created_at_ms", createdAtMs)
        put("updated_at_ms", updatedAtMs)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): SavedYouTubeTrackDoc = SavedYouTubeTrackDoc(
            id = obj.optString("id"),
            userId = obj.optString("user_id", obj.optString("userId")),
            videoId = obj.optString("video_id", obj.optString("videoId")),
            title = obj.optString("title"),
            artist = obj.optString("artist"),
            thumbnailUrl = obj.optString("thumbnail_url", obj.optString("thumbnailUrl")),
            durationSec = obj.optLong("duration_sec", obj.optLong("durationSec", 0L)),
            videoFlag = obj.optBoolean("video_flag", obj.optBoolean("videoFlag", false)),
            createdAtMs = obj.optLong("created_at_ms", 0L),
            updatedAtMs = obj.optLong("updated_at_ms", 0L)
        )
    }
}

class YouTubeCloudRepository(context: Context) {

    private val appContext: Context = context.applicationContext
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    companion object {
        private const val TAG = "BounzeCloudVault"
        private val flowsByUid = ConcurrentHashMap<String, MutableStateFlow<List<SavedYouTubeTrackDoc>>>()
    }

    private fun flowFor(uid: String): MutableStateFlow<List<SavedYouTubeTrackDoc>> =
        flowsByUid.getOrPut(uid) { MutableStateFlow(readLocalVault(uid)) }

    private fun vaultFile(uid: String): File {
        val safeUid = uid.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(48)
        return File(appContext.filesDir, "bounze_saved_streams_$safeUid.json")
    }

    private fun requireUserId(): String =
        GoogleAuthManager.currentSession(appContext)?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Sign in to sync saved tracks.")

    private fun readLocalVault(uid: String): List<SavedYouTubeTrackDoc> = runCatching {
        val file = vaultFile(uid)
        if (!file.exists()) return@runCatching emptyList<SavedYouTubeTrackDoc>()
        val arr = JSONArray(file.readText())
        buildList<SavedYouTubeTrackDoc> {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val doc = SavedYouTubeTrackDoc.fromJsonObject(obj)
                if (doc.videoId.isNotBlank()) add(doc)
            }
        }.sortedByDescending { it.updatedAtMs }
    }.getOrDefault(emptyList())

    private fun writeLocalVault(uid: String, items: List<SavedYouTubeTrackDoc>) {
        runCatching {
            val arr = JSONArray()
            items.forEach { arr.put(it.toJsonObject()) }
            vaultFile(uid).writeText(arr.toString())
        }
    }

    fun observeSavedTracks(uid: String): Flow<List<SavedYouTubeTrackDoc>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val stateFlow = flowFor(uid)
        val remote = withContext(Dispatchers.IO) { fetchSupabaseTracks(uid) }
        if (remote != null) {
            val merged = (remote + stateFlow.value)
                .distinctBy { it.videoId }
                .sortedByDescending { it.updatedAtMs }
            writeLocalVault(uid, merged)
            stateFlow.value = merged
        }
        emitAll(stateFlow.asStateFlow())
    }

    suspend fun saveTrack(item: YtMusicItem): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val uid = requireUserId()
            val now = System.currentTimeMillis()
            val docId = "yt_${item.videoId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(60)}"
            val doc = SavedYouTubeTrackDoc(
                id = docId,
                userId = uid,
                videoId = item.videoId.take(64),
                title = item.title.ifBlank { "Untitled" }.take(240),
                artist = item.artist.ifBlank { "Bounze Stream" }.take(160),
                thumbnailUrl = item.thumbnailUrl.take(600),
                durationSec = item.durationSec.coerceIn(0L, 86400L),
                videoFlag = item.isVideo,
                createdAtMs = now,
                updatedAtMs = now
            )

            val flow = flowFor(uid)
            val updated = (listOf(doc) + flow.value.filterNot { it.videoId == doc.videoId })
                .sortedByDescending { it.updatedAtMs }
            writeLocalVault(uid, updated)
            flow.value = updated

            upsertSupabaseTrack(doc)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Save track failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun removeTrack(videoId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val uid = requireUserId()
            val docId = "yt_${videoId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(60)}"

            val flow = flowFor(uid)
            val updated = flow.value.filterNot { it.videoId == videoId || it.id == docId }
            writeLocalVault(uid, updated)
            flow.value = updated

            deleteSupabaseTrack(uid, docId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Remove track failed: ${e.message}")
            Result.failure(e)
        }
    }

    private fun fetchSupabaseTracks(uid: String): List<SavedYouTubeTrackDoc>? {
        val cfg = GoogleAuthManager.resolveSupabaseConfig(appContext) ?: return null
        val token = GoogleAuthManager.currentSession(appContext)?.accessToken?.takeIf { it.isNotBlank() } ?: return null
        return try {
            val encodedUid = URLEncoder.encode(uid, "UTF-8")
            val req = Request.Builder()
                .url("${cfg.first}/rest/v1/youtube_saved?user_id=eq.$encodedUid&order=updated_at_ms.desc")
                .header("apikey", cfg.second)
                .header("Authorization", "Bearer $token")
                .get()
                .build()
            GoogleAuthManager.httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val arr = JSONArray(resp.body?.string().orEmpty())
                val results = mutableListOf<SavedYouTubeTrackDoc>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    results.add(SavedYouTubeTrackDoc.fromJsonObject(obj))
                }
                results
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun upsertSupabaseTrack(doc: SavedYouTubeTrackDoc) {
        val cfg = GoogleAuthManager.resolveSupabaseConfig(appContext) ?: return
        val token = GoogleAuthManager.currentSession(appContext)?.accessToken?.takeIf { it.isNotBlank() } ?: return
        runCatching {
            val req = Request.Builder()
                .url("${cfg.first}/rest/v1/youtube_saved")
                .header("apikey", cfg.second)
                .header("Authorization", "Bearer $token")
                .header("Prefer", "resolution=merge-duplicates")
                .post(doc.toJsonObject().toString().toRequestBody(jsonMediaType))
                .build()
            GoogleAuthManager.httpClient.newCall(req).execute().close()
        }
    }

    private fun deleteSupabaseTrack(uid: String, docId: String) {
        val cfg = GoogleAuthManager.resolveSupabaseConfig(appContext) ?: return
        val token = GoogleAuthManager.currentSession(appContext)?.accessToken?.takeIf { it.isNotBlank() } ?: return
        runCatching {
            val encodedUid = URLEncoder.encode(uid, "UTF-8")
            val encodedId = URLEncoder.encode(docId, "UTF-8")
            val req = Request.Builder()
                .url("${cfg.first}/rest/v1/youtube_saved?id=eq.$encodedId&user_id=eq.$encodedUid")
                .header("apikey", cfg.second)
                .header("Authorization", "Bearer $token")
                .delete()
                .build()
            GoogleAuthManager.httpClient.newCall(req).execute().close()
        }
    }
}
