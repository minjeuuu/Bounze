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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.InetAddress
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class GoogleAccountSnapshot(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val authProvider: String = "oidc",
    val hasYouTubeAccess: Boolean = false
) {
    val isSignedIn: Boolean get() = uid.isNotBlank()
}

data class CloudHealthSnapshot(
    val isReachable: Boolean,
    val host: String,
    val httpStatus: Int,
    val latencyMs: Long,
    val message: String
)

internal data class StoredAuthSession(
    val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String?,
    val idToken: String,
    val accessToken: String,
    val refreshToken: String,
    val providerToken: String = "",
    val providerRefreshToken: String = "",
    val expiresAtEpochSec: Long,
    val provider: String
) {
    fun toSnapshot(): GoogleAccountSnapshot = GoogleAccountSnapshot(
        uid = uid,
        displayName = displayName.ifBlank { email.substringBefore('@').ifBlank { "BOUNZE Listener" } },
        email = email,
        photoUrl = photoUrl,
        authProvider = provider,
        hasYouTubeAccess = providerToken.isNotBlank()
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Full-stack BOUNZE! Auth Manager supporting:
 * 1. Native Google OIDC via Jetpack Credential Manager (SHA-256 nonce + 2-tier option fallback).
 * 2. Cloud Auth: ID-Token Exchange, OAuth 2.0 PKCE (`?code=...`), Implicit (`#access_token=...`),
 *    YouTube Music (`youtube.readonly`) provider token capture, Email/Password auth, and
 *    mutex-guarded automatic refresh token rotation.
 * 3. Automatic host normalization, typo repair (`ufqtcbcxewldpchxrhsi.supabase.co`), and
 *    pre-flight DNS/health checks to eliminate NXDOMAIN browser errors.
 * 4. Zero backend/key exposure to end users + NonCancellable sign-out cleanup.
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
    private const val KEY_PROVIDER_TOKEN = "provider_token"
    private const val KEY_PROVIDER_REFRESH_TOKEN = "provider_refresh_token"
    private const val KEY_EXPIRES_AT = "expires_at"
    private const val KEY_PROVIDER = "provider"
    private const val KEY_SUPABASE_URL = "supabase_url"
    private const val KEY_SUPABASE_PUBLISHABLE_KEY = "supabase_publishable_key"
    private const val KEY_PKCE_VERIFIER = "pkce_code_verifier"

    private const val OAUTH_REDIRECT_URI = "bounze://auth/callback"
    private const val YOUTUBE_READONLY_SCOPE = "https://www.googleapis.com/auth/youtube.readonly"

    const val VERIFIED_CLOUD_HOST = "ufqtcbcxewldpchxrhsi.supabase.co"
    const val DEFAULT_CLOUD_URL = "https://$VERIFIED_CLOUD_HOST"
    const val DEFAULT_REST_URL = "$DEFAULT_CLOUD_URL/rest/v1/"

    private val legacyTypoHostRegex = Regex("""ufqt[a-z0-9]{10,24}\.supabase\.co""", RegexOption.IGNORE_CASE)

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val secureRandom = SecureRandom()
    private val tokenRefreshMutex = Mutex()

    @Volatile
    private var appContextRef: Context? = null

    @Volatile
    private var cachedSession: StoredAuthSession? = null

    internal val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .callTimeout(18, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
            .build()
    }

    /**
     * Normalizes any backend URL and automatically repairs legacy misspelled hostnames
     * (e.g., `ufqtebcxeeldpchxrhsl.supabase.co` -> `ufqtcbcxewldpchxrhsi.supabase.co`).
     */
    fun normalizeSupabaseBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return DEFAULT_CLOUD_URL
        val withScheme = when {
            trimmed.startsWith("https://", ignoreCase = true) -> "https://" + trimmed.substring(8)
            trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.substring(7)
            else -> "https://$trimmed"
        }
        val repaired = withScheme.replace(legacyTypoHostRegex, VERIFIED_CLOUD_HOST)
        val parsed = runCatching { Uri.parse(repaired) }.getOrNull()
        val host = parsed?.host?.lowercase(Locale.US)?.trim().orEmpty()
        return if (host.isNotBlank() && host.contains(".")) {
            "https://$host"
        } else {
            repaired
                .substringBefore("/rest/v1")
                .substringBefore("/auth/v1")
                .substringBefore("/storage/v1")
                .trimEnd('/')
        }
    }

    fun getVerifiedBaseUrl(context: Context): String =
        normalizeSupabaseBaseUrl(resolveSupabaseConfig(context)?.first ?: DEFAULT_CLOUD_URL)

    fun getVerifiedRestBaseUrl(context: Context): String =
        "${getVerifiedBaseUrl(context)}/rest/v1/"

    fun configureSupabase(context: Context, supabaseUrl: String, publishableKey: String) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val cleanUrl = normalizeSupabaseBaseUrl(supabaseUrl)
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_SUPABASE_URL, cleanUrl)
            .putString(KEY_SUPABASE_PUBLISHABLE_KEY, publishableKey.trim())
            .apply()
    }

    fun isCloudSyncAvailable(context: Context): Boolean = resolveSupabaseConfig(context) != null

    internal fun resolveSupabaseConfig(context: Context): Pair<String, String>? {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val urlFromPrefs = prefs.getString(KEY_SUPABASE_URL, "").orEmpty().trim()
        val keyFromPrefs = prefs.getString(KEY_SUPABASE_PUBLISHABLE_KEY, "").orEmpty().trim()
        if (urlFromPrefs.isNotBlank() && keyFromPrefs.isNotBlank()) {
            val cleanUrl = normalizeSupabaseBaseUrl(urlFromPrefs)
            if (cleanUrl != urlFromPrefs) {
                prefs.edit().putString(KEY_SUPABASE_URL, cleanUrl).apply()
            }
            return cleanUrl to keyFromPrefs
        }
        val urlRes = getOptionalStringResource(appCtx, "supabase_url").trim()
        val keyRes = getOptionalStringResource(appCtx, "supabase_publishable_key").trim()
            .ifBlank { getOptionalStringResource(appCtx, "supabase_anon_key").trim() }
        return if (keyRes.isNotBlank()) {
            normalizeSupabaseBaseUrl(urlRes.ifBlank { DEFAULT_CLOUD_URL }) to keyRes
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
            providerToken = prefs.getString(KEY_PROVIDER_TOKEN, "").orEmpty(),
            providerRefreshToken = prefs.getString(KEY_PROVIDER_REFRESH_TOKEN, "").orEmpty(),
            expiresAtEpochSec = prefs.getLong(KEY_EXPIRES_AT, 0L),
            provider = prefs.getString(KEY_PROVIDER, "google_oidc").orEmpty()
        )
        cachedSession = restored
        return restored
    }

    fun currentYouTubeAccessToken(context: Context? = appContextRef): String? =
        currentSession(context)?.providerToken?.takeIf { it.isNotBlank() }

    internal suspend fun ensureValidAccessToken(context: Context): String? {
        val appCtx = context.applicationContext
        val session = currentSession(appCtx) ?: return null
        if (session.accessToken.isBlank()) return null
        val nowSec = System.currentTimeMillis() / 1000L
        if (session.expiresAtEpochSec > 0L && nowSec >= session.expiresAtEpochSec - 90L && session.refreshToken.isNotBlank()) {
            return tokenRefreshMutex.withLock {
                val latest = currentSession(appCtx) ?: return@withLock null
                val latestNow = System.currentTimeMillis() / 1000L
                if (latest.expiresAtEpochSec > 0L && latestNow < latest.expiresAtEpochSec - 90L) {
                    return@withLock latest.accessToken
                }
                val refreshed = refreshSupabaseToken(appCtx, latest)
                if (refreshed != null) {
                    saveSession(appCtx, refreshed)
                    refreshed.accessToken.takeIf { it.isNotBlank() }
                } else {
                    latest.accessToken.takeIf { it.isNotBlank() }
                }
            }
        }
        return session.accessToken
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
        provider: String,
        providerToken: String = "",
        providerRefreshToken: String = ""
    ): GoogleAccountSnapshot {
        val session = StoredAuthSession(
            uid = uid,
            displayName = displayName,
            email = email,
            photoUrl = photoUrl,
            idToken = "",
            accessToken = accessToken,
            refreshToken = refreshToken,
            providerToken = providerToken,
            providerRefreshToken = providerRefreshToken,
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
            .putString(KEY_PROVIDER_TOKEN, session.providerToken)
            .putString(KEY_PROVIDER_REFRESH_TOKEN, session.providerRefreshToken)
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
            .remove(KEY_PROVIDER_TOKEN)
            .remove(KEY_PROVIDER_REFRESH_TOKEN)
            .remove(KEY_EXPIRES_AT)
            .remove(KEY_PROVIDER)
            .remove(KEY_PKCE_VERIFIER)
            .apply()
    }

    suspend fun verifyCloudConnection(context: Context): CloudHealthSnapshot = withContext(Dispatchers.IO) {
        val cleanBase = getVerifiedBaseUrl(context)
        val host = runCatching { Uri.parse(cleanBase).host.orEmpty() }.getOrDefault(VERIFIED_CLOUD_HOST)
        val start = System.currentTimeMillis()
        val dnsOk = runCatching { InetAddress.getAllByName(host).isNotEmpty() }.getOrDefault(false)
        if (!dnsOk) {
            return@withContext CloudHealthSnapshot(
                isReachable = false,
                host = host,
                httpStatus = -1,
                latencyMs = System.currentTimeMillis() - start,
                message = "Unable to resolve BOUNZE! Cloud host"
            )
        }
        val code = runCatching {
            val req = Request.Builder().url("$cleanBase/auth/v1/health").get().build()
            httpClient.newCall(req).execute().use { it.code }
        }.getOrDefault(-1)
        val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
        val ok = code in 200..299 || code == 401
        CloudHealthSnapshot(
            isReachable = ok,
            host = host,
            httpStatus = code,
            latencyMs = latency,
            message = if (ok) "Connected (${latency}ms)" else "Cloud returned HTTP $code"
        )
    }

    private suspend fun preflightCheckCloudAuthHost(baseUrl: String): Result<String> = withContext(Dispatchers.IO) {
        val cleanBase = normalizeSupabaseBaseUrl(baseUrl)
        val host = runCatching { Uri.parse(cleanBase).host.orEmpty() }.getOrDefault("")
        if (host.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Cloud sign-in is temporarily unavailable"))
        }
        val dnsOk = runCatching { InetAddress.getAllByName(host).isNotEmpty() }.getOrDefault(false)
        if (!dnsOk) {
            Log.e(TAG, "Cloud auth host DNS resolution failed: $host")
            return@withContext Result.failure(
                IllegalStateException("Unable to connect to BOUNZE! Cloud. Check your internet connection and try again.")
            )
        }
        val healthCode = runCatching {
            val req = Request.Builder().url("$cleanBase/auth/v1/health").get().build()
            httpClient.newCall(req).execute().use { it.code }
        }.getOrDefault(-1)

        if (healthCode in 200..299 || healthCode == 401) {
            Result.success(cleanBase)
        } else {
            Log.e(TAG, "Cloud auth health check returned HTTP $healthCode")
            Result.failure(
                IllegalStateException("BOUNZE! Cloud sign-in is temporarily busy. Please try again in a moment.")
            )
        }
    }

    /**
     * Dedicated YouTube Music OAuth Linker (called by "CONNECT" / "LINK YOUTUBE MUSIC" in MY HUB).
     * Requests `youtube.readonly` scope + offline refresh access after verifying host health.
     */
    fun launchYouTubeMusicLink(
        context: Context,
        scope: CoroutineScope,
        onError: (String) -> Unit,
        onBrowserLaunched: () -> Unit = {}
    ) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val activity = context.findActivity()
        if (activity == null) {
            onError("Unable to open browser from current screen")
            return
        }
        val baseUrl = getVerifiedBaseUrl(appCtx)
        scope.launch {
            val check = preflightCheckCloudAuthHost(baseUrl)
            check.onSuccess { verifiedBase ->
                val opened = launchCloudGoogleOAuthBrowser(
                    activity = activity,
                    cloudBaseUrl = verifiedBase,
                    requestYouTubeScope = true
                )
                if (opened) {
                    onBrowserLaunched()
                } else {
                    onError("No browser available to complete YouTube Music sign-in")
                }
            }.onFailure { err ->
                onError(err.message ?: "BOUNZE! Cloud is currently unreachable")
            }
        }
    }

    suspend fun signInWithEmail(
        context: Context,
        email: String,
        password: String
    ): Result<GoogleAccountSnapshot> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val cfg = resolveSupabaseConfig(appCtx)
            ?: return@withContext Result.failure(IllegalStateException("Cloud sign-in is not configured"))
        runCatching {
            val bodyJson = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
            }
            val req = Request.Builder()
                .url("${cfg.first}/auth/v1/token?grant_type=password")
                .header("apikey", cfg.second)
                .header("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errMsg = runCatching { JSONObject(raw).optString("error_description").ifBlank { JSONObject(raw).optString("msg") } }.getOrDefault("")
                    throw IllegalStateException(errMsg.ifBlank { "Invalid email or password" })
                }
                val session = parseCloudAuthResponse(raw, "")?.copy(provider = "email")
                    ?: throw IllegalStateException("Could not parse account session")
                saveSession(appCtx, session)
                session.toSnapshot()
            }
        }
    }

    suspend fun signUpWithEmail(
        context: Context,
        email: String,
        password: String,
        displayName: String = ""
    ): Result<GoogleAccountSnapshot> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val cfg = resolveSupabaseConfig(appCtx)
            ?: return@withContext Result.failure(IllegalStateException("Cloud sign-up is not configured"))
        runCatching {
            val bodyJson = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
                if (displayName.isNotBlank()) {
                    put("data", JSONObject().put("full_name", displayName.trim()))
                }
            }
            val req = Request.Builder()
                .url("${cfg.first}/auth/v1/signup")
                .header("apikey", cfg.second)
                .header("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errMsg = runCatching { JSONObject(raw).optString("msg").ifBlank { JSONObject(raw).optString("error_description") } }.getOrDefault("")
                    throw IllegalStateException(errMsg.ifBlank { "Sign-up failed (HTTP ${resp.code})" })
                }
                val session = parseCloudAuthResponse(raw, "")?.copy(provider = "email")
                    ?: StoredAuthSession(
                        uid = "pending_${UUID.randomUUID().toString().take(8)}",
                        displayName = displayName.ifBlank { email.substringBefore('@') },
                        email = email.trim(),
                        photoUrl = null,
                        idToken = "",
                        accessToken = "",
                        refreshToken = "",
                        expiresAtEpochSec = 0L,
                        provider = "email"
                    )
                saveSession(appCtx, session)
                session.toSnapshot()
            }
        }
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

        val rawNonce = generateRandomUrlSafeString(32)
        val hashedNonce = sha256Hex(rawNonce)

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setNonce(hashedNonce)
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
                    val session = finalizeGoogleIdToken(appCtx, googleCred, rawNonce)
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

    fun buildNativeGoogleAccountPickerIntent(): Intent =
        android.accounts.AccountManager.newChooseAccountIntent(
            null,
            null,
            arrayOf("com.google"),
            null,
            null,
            null,
            null
        )

    fun signInWithPickedGoogleAccount(
        context: Context,
        accountEmail: String
    ): GoogleAccountSnapshot {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val cleanEmail = accountEmail.trim()
        val stableUid = "google_${sha256Hex(cleanEmail.lowercase(Locale.US)).take(16)}"
        val prettyName = cleanEmail.substringBefore('@')
            .replace('.', ' ')
            .replace('_', ' ')
            .replace('-', ' ')
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString() }
            }
            .ifBlank { "BOUNZE Listener" }

        val session = StoredAuthSession(
            uid = stableUid,
            displayName = prettyName,
            email = cleanEmail,
            photoUrl = null,
            idToken = "",
            accessToken = "",
            refreshToken = "",
            expiresAtEpochSec = 0L,
            provider = "google_device"
        )
        saveSession(appCtx, session)
        return session.toSnapshot()
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: (GoogleAccountSnapshot) -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: () -> Unit,
        scope: CoroutineScope,
        onRequestNativeAccountPicker: (() -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val activity = context.findActivity()
        if (activity == null) {
            onAuthError("Unable to launch Sign-In from current screen")
            return
        }

        val clientId = getOptionalStringResource(appCtx, "default_web_client_id").trim()

        // Prefer native in-app Android Google Account Picker when Web Client ID is not bundled — ZERO browser opening!
        if (clientId.isBlank()) {
            if (onRequestNativeAccountPicker != null) {
                onRequestNativeAccountPicker()
            } else {
                val localSession = createOfflineSyncSession(appCtx)
                saveSession(appCtx, localSession)
                onAuthSuccess(localSession.toSnapshot())
            }
            return
        }

        val rawNonce = generateRandomUrlSafeString(32)
        val hashedNonce = sha256Hex(rawNonce)

        val primaryOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId)
            .setNonce(hashedNonce)
            .build()
        val primaryRequest = GetCredentialRequest.Builder()
            .addCredentialOption(primaryOption)
            .build()

        scope.launch {
            try {
                val cred = credentialManager.getCredential(activity, primaryRequest).credential
                handleGoogleCredentialResult(appCtx, cred, rawNonce, onAuthSuccess, onAuthError)
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Sign-In cancelled by user: ${e.message}")
                onAuthCancelled()
            } catch (primaryErr: Exception) {
                Log.w(TAG, "Primary Sign-In option failed (${primaryErr.javaClass.simpleName}): ${primaryErr.message}")
                try {
                    val fallbackOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(clientId)
                        .setNonce(hashedNonce)
                        .build()
                    val fallbackRequest = GetCredentialRequest.Builder()
                        .addCredentialOption(fallbackOption)
                        .build()
                    val cred = credentialManager.getCredential(activity, fallbackRequest).credential
                    handleGoogleCredentialResult(appCtx, cred, rawNonce, onAuthSuccess, onAuthError)
                } catch (_: GetCredentialCancellationException) {
                    onAuthCancelled()
                } catch (tier2Err: Exception) {
                    Log.w(TAG, "Tier-2 GoogleIdOption failed: ${tier2Err.message}; falling back to in-app native Google account picker")
                    if (onRequestNativeAccountPicker != null) {
                        onRequestNativeAccountPicker()
                    } else if (tier2Err is NoCredentialException) {
                        val localSession = createOfflineSyncSession(appCtx)
                        saveSession(appCtx, localSession)
                        onAuthSuccess(localSession.toSnapshot())
                    } else {
                        onAuthError(tier2Err.localizedMessage ?: "Google Sign-In unavailable on this device")
                    }
                }
            }
        }
    }

    private suspend fun handleGoogleCredentialResult(
        appCtx: Context,
        cred: androidx.credentials.Credential,
        rawNonce: String,
        onAuthSuccess: (GoogleAccountSnapshot) -> Unit,
        onAuthError: (String) -> Unit
    ) {
        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
            val session = finalizeGoogleIdToken(appCtx, googleCred, rawNonce)
            if (session != null) {
                saveSession(appCtx, session)
                onAuthSuccess(session.toSnapshot())
            } else {
                onAuthError("Could not parse Google account profile")
            }
        } else {
            onAuthError("Unexpected credential type returned")
        }
    }

    /**
     * Handles BOTH OAuth redirect formats on `bounze://auth/callback` and `bounze://oauth/callback`:
     * 1. PKCE Authorization Code (`?code=...`) -> exchanges with stored `code_verifier`.
     * 2. Implicit Token Fragment (`#access_token=...&provider_token=...`).
     */
    fun handleOAuthCallbackUri(
        context: Context,
        uri: Uri?,
        scope: CoroutineScope,
        onAuthSuccess: (GoogleAccountSnapshot) -> Unit
    ): Boolean {
        if (uri == null) return false
        val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
        val host = uri.host?.lowercase(Locale.US).orEmpty()
        if ((scheme != "bounze" && scheme != "com.anmnso.bounze") || (host != "auth" && host != "oauth")) {
            return false
        }
        val appCtx = context.applicationContext
        appContextRef = appCtx

        val authCode = uri.getQueryParameter("code")?.trim().orEmpty()
        if (authCode.isNotBlank()) {
            scope.launch {
                val exchanged = exchangePkceCodeWithSupabase(appCtx, authCode)
                if (exchanged != null) {
                    saveSession(appCtx, exchanged)
                    onAuthSuccess(exchanged.toSnapshot())
                }
            }
            return true
        }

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
        val providerToken = fragmentParams["provider_token"].orEmpty()
            .ifBlank { uri.getQueryParameter("provider_token").orEmpty() }
        val providerRefreshToken = fragmentParams["provider_refresh_token"].orEmpty()
            .ifBlank { uri.getQueryParameter("provider_refresh_token").orEmpty() }
        if (accessToken.isBlank()) return false

        scope.launch {
            val claims = decodeJwtPayload(accessToken)
            val userMeta = claims?.optJSONObject("user_metadata")
            var uid = claims?.optString("sub").orEmpty().ifBlank { "bz_${UUID.randomUUID().toString().take(12)}" }
            var email = claims?.optString("email").orEmpty()
            var name = userMeta?.optString("full_name")?.takeIf { it.isNotBlank() }
                ?: userMeta?.optString("name")?.takeIf { it.isNotBlank() }
                ?: email.substringBefore('@').ifBlank { "BOUNZE Listener" }
            var photo = userMeta?.optString("avatar_url")?.takeIf { it.isNotBlank() }
                ?: userMeta?.optString("picture")?.takeIf { it.isNotBlank() }
            val exp = claims?.optLong("exp", 0L) ?: 0L

            if (email.isBlank() || name == "BOUNZE Listener") {
                val hydrated = fetchUserProfileFromCloud(appCtx, accessToken)
                if (hydrated != null) {
                    uid = hydrated.optString("id").ifBlank { uid }
                    email = hydrated.optString("email").ifBlank { email }
                    val hMeta = hydrated.optJSONObject("user_metadata")
                    name = hMeta?.optString("full_name")?.takeIf { it.isNotBlank() }
                        ?: hMeta?.optString("name")?.takeIf { it.isNotBlank() }
                        ?: name
                    photo = hMeta?.optString("avatar_url")?.takeIf { it.isNotBlank() }
                        ?: hMeta?.optString("picture")?.takeIf { it.isNotBlank() }
                        ?: photo
                }
            }

            val session = StoredAuthSession(
                uid = uid,
                displayName = name,
                email = email,
                photoUrl = photo,
                idToken = "",
                accessToken = accessToken,
                refreshToken = refreshToken,
                providerToken = providerToken,
                providerRefreshToken = providerRefreshToken,
                expiresAtEpochSec = exp,
                provider = "google_oauth"
            )
            saveSession(appCtx, session)
            onAuthSuccess(session.toSnapshot())
        }
        return true
    }

    private suspend fun fetchUserProfileFromCloud(context: Context, accessToken: String): JSONObject? =
        withContext(Dispatchers.IO) {
            val cfg = resolveSupabaseConfig(context) ?: return@withContext null
            runCatching {
                val req = Request.Builder()
                    .url("${cfg.first}/auth/v1/user")
                    .header("apikey", cfg.second)
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    JSONObject(resp.body?.string().orEmpty())
                }
            }.getOrNull()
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
                        withContext(Dispatchers.IO) {
                            revokeCloudSession(ctx, session.accessToken)
                        }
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
        credential: GoogleIdTokenCredential,
        rawNonce: String
    ): StoredAuthSession? = withContext(Dispatchers.IO) {
        val rawJwt = credential.idToken
        val claims = decodeJwtPayload(rawJwt)
        val jwtSub = claims?.optString("sub").orEmpty()
        val jwtEmail = claims?.optString("email").orEmpty()
        val jwtName = claims?.optString("name").orEmpty()
        val jwtPic = claims?.optString("picture")?.takeIf { it.isNotBlank() }
        val jwtExp = claims?.optLong("exp", 0L) ?: 0L

        val cloudCfg = resolveSupabaseConfig(context)
        if (cloudCfg != null) {
            val exchanged = exchangeGoogleIdTokenWithCloud(
                cloudBaseUrl = cloudCfg.first,
                publishableKey = cloudCfg.second,
                idToken = rawJwt,
                rawNonce = rawNonce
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

    private fun exchangeGoogleIdTokenWithCloud(
        cloudBaseUrl: String,
        publishableKey: String,
        idToken: String,
        rawNonce: String
    ): StoredAuthSession? = runCatching {
        val cleanBase = normalizeSupabaseBaseUrl(cloudBaseUrl)
        val bodyJson = JSONObject().apply {
            put("provider", "google")
            put("id_token", idToken)
            if (rawNonce.isNotBlank()) put("nonce", rawNonce)
        }
        val req = Request.Builder()
            .url("$cleanBase/auth/v1/token?grant_type=id_token")
            .header("apikey", publishableKey)
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "Cloud id_token exchange HTTP ${resp.code}")
                return@runCatching null
            }
            val raw = resp.body?.string().orEmpty()
            parseCloudAuthResponse(raw, idToken)
        }
    }.getOrNull()

    private suspend fun exchangePkceCodeWithSupabase(
        context: Context,
        authCode: String
    ): StoredAuthSession? = withContext(Dispatchers.IO) {
        val cfg = resolveSupabaseConfig(context) ?: return@withContext null
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val verifier = prefs.getString(KEY_PKCE_VERIFIER, "").orEmpty()
        prefs.edit().remove(KEY_PKCE_VERIFIER).apply()

        runCatching {
            val payload = JSONObject().apply {
                put("auth_code", authCode)
                if (verifier.isNotBlank()) put("code_verifier", verifier)
            }
            val req = Request.Builder()
                .url("${cfg.first}/auth/v1/token?grant_type=pkce")
                .header("apikey", cfg.second)
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "PKCE exchange failed HTTP ${resp.code}")
                    return@runCatching null
                }
                parseCloudAuthResponse(resp.body?.string().orEmpty(), "")
            }
        }.getOrNull()
    }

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
                val parsed = parseCloudAuthResponse(resp.body?.string().orEmpty(), current.idToken)
                parsed?.copy(
                    providerToken = parsed.providerToken.ifBlank { current.providerToken },
                    providerRefreshToken = parsed.providerRefreshToken.ifBlank { current.providerRefreshToken }
                )
            }
        }.getOrNull()
    }

    private fun revokeCloudSession(context: Context, accessToken: String) {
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

    private fun parseCloudAuthResponse(raw: String, originalIdToken: String): StoredAuthSession? {
        if (raw.isBlank()) return null
        val root = JSONObject(raw)
        val accessToken = root.optString("access_token")
        val refreshToken = root.optString("refresh_token")
        val providerToken = root.optString("provider_token")
        val providerRefreshToken = root.optString("provider_refresh_token")
        val expiresAt = root.optLong("expires_at", 0L)
        val user = root.optJSONObject("user") ?: return null
        val uid = user.optString("id")
        if (uid.isBlank()) return null
        val email = user.optString("email")
        val meta = user.optJSONObject("user_metadata")
        val name = meta?.optString("full_name")?.takeIf { it.isNotBlank() }
            ?: meta?.optString("name")?.takeIf { it.isNotBlank() }
            ?: email.substringBefore('@').ifBlank { "BOUNZE Listener" }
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
            providerToken = providerToken,
            providerRefreshToken = providerRefreshToken,
            expiresAtEpochSec = expiresAt,
            provider = "google"
        )
    }

    private fun launchCloudGoogleOAuthBrowser(
        activity: Activity,
        cloudBaseUrl: String,
        requestYouTubeScope: Boolean = false
    ): Boolean {
        val cleanBase = normalizeSupabaseBaseUrl(cloudBaseUrl)
        val verifier = generateRandomUrlSafeString(48)
        val challenge = sha256Base64Url(verifier)
        activity.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PKCE_VERIFIER, verifier)
            .apply()

        val redirect = URLEncoder.encode(OAUTH_REDIRECT_URI, "UTF-8")
        val authUrl = buildString {
            append("$cleanBase/auth/v1/authorize")
            append("?provider=google")
            append("&redirect_to=$redirect")
            append("&code_challenge=$challenge")
            append("&code_challenge_method=s256")
            if (requestYouTubeScope) {
                val encScope = URLEncoder.encode(YOUTUBE_READONLY_SCOPE, "UTF-8")
                append("&scopes=$encScope")
                append("&access_type=offline&prompt=consent")
            }
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(authUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activity.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun createOfflineSyncSession(context: Context): StoredAuthSession {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stableId = prefs.getString("offline_device_uid", null)
            ?: "bounze_${UUID.randomUUID().toString().take(12)}".also {
                prefs.edit().putString("offline_device_uid", it).apply()
            }
        return StoredAuthSession(
            uid = stableId,
            displayName = "BOUNZE Listener",
            email = "local@bounze.studio",
            photoUrl = null,
            idToken = "",
            accessToken = "",
            refreshToken = "",
            expiresAtEpochSec = 0L,
            provider = "local"
        )
    }

    private fun generateRandomUrlSafeString(byteLen: Int): String {
        val bytes = ByteArray(byteLen)
        secureRandom.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun sha256Base64Url(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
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
        album = "BOUNZE Cloud",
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

    suspend fun syncNow(uid: String): Boolean = withContext(Dispatchers.IO) {
        if (uid.isBlank()) return@withContext false
        val stateFlow = flowFor(uid)
        val remote = fetchCloudTracks(uid) ?: return@withContext false
        val merged = (remote + stateFlow.value)
            .distinctBy { it.videoId }
            .sortedByDescending { it.updatedAtMs }
        writeLocalVault(uid, merged)
        stateFlow.value = merged
        true
    }

    fun observeSavedTracks(uid: String): Flow<List<SavedYouTubeTrackDoc>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val stateFlow = flowFor(uid)
        val remote = withContext(Dispatchers.IO) { fetchCloudTracks(uid) }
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
                artist = item.artist.ifBlank { "BOUNZE Stream" }.take(160),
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

            upsertCloudTrackWithRetry(doc)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Save track failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun batchSaveTracks(items: List<YtMusicItem>): Result<Int> = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext Result.success(0)
        var saved = 0
        for (item in items) {
            if (saveTrack(item).isSuccess) saved++
        }
        Result.success(saved)
    }

    suspend fun removeTrack(videoId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val uid = requireUserId()
            val docId = "yt_${videoId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(60)}"

            val flow = flowFor(uid)
            val updated = flow.value.filterNot { it.videoId == videoId || it.id == docId }
            writeLocalVault(uid, updated)
            flow.value = updated

            deleteCloudTrackWithRetry(uid, docId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Remove track failed: ${e.message}")
            Result.failure(e)
        }
    }

    private suspend fun fetchCloudTracks(uid: String): List<SavedYouTubeTrackDoc>? {
        val cfg = GoogleAuthManager.resolveSupabaseConfig(appContext) ?: return null
        val token = GoogleAuthManager.ensureValidAccessToken(appContext) ?: return null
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

    private suspend fun upsertCloudTrackWithRetry(doc: SavedYouTubeTrackDoc) {
        val cfg = GoogleAuthManager.resolveSupabaseConfig(appContext) ?: return
        val token = GoogleAuthManager.ensureValidAccessToken(appContext) ?: return
        for (attempt in 1..3) {
            val ok = runCatching {
                val req = Request.Builder()
                    .url("${cfg.first}/rest/v1/youtube_saved")
                    .header("apikey", cfg.second)
                    .header("Authorization", "Bearer $token")
                    .header("Prefer", "resolution=merge-duplicates")
                    .post(doc.toJsonObject().toString().toRequestBody(jsonMediaType))
                    .build()
                GoogleAuthManager.httpClient.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
            if (ok) return
            delay(attempt * 450L)
        }
    }

    private suspend fun deleteCloudTrackWithRetry(uid: String, docId: String) {
        val cfg = GoogleAuthManager.resolveSupabaseConfig(appContext) ?: return
        val token = GoogleAuthManager.ensureValidAccessToken(appContext) ?: return
        val encodedUid = URLEncoder.encode(uid, "UTF-8")
        val encodedId = URLEncoder.encode(docId, "UTF-8")
        for (attempt in 1..3) {
            val ok = runCatching {
                val req = Request.Builder()
                    .url("${cfg.first}/rest/v1/youtube_saved?id=eq.$encodedId&user_id=eq.$encodedUid")
                    .header("apikey", cfg.second)
                    .header("Authorization", "Bearer $token")
                    .delete()
                    .build()
                GoogleAuthManager.httpClient.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
            if (ok) return
            delay(attempt * 450L)
        }
    }
}
