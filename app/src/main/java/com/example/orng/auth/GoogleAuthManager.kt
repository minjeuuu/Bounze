package com.example.orng.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.annotation.Keep
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.orng.online.YtMusicItem
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class GoogleAccountSnapshot(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null
) {
    val isSignedIn: Boolean get() = uid.isNotBlank()
}

fun FirebaseUser.toAccountSnapshot(): GoogleAccountSnapshot = GoogleAccountSnapshot(
    uid = uid,
    displayName = displayName?.takeIf { it.isNotBlank() } ?: email?.substringBefore('@') ?: "Google Listener",
    email = email.orEmpty(),
    photoUrl = photoUrl?.toString()
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Official Jetpack Credential Manager Google Sign-In flow for Bounze YouTube Music.
 * Uses GetSignInWithGoogleOption (1 option per request) for interactive sign-in,
 * GetGoogleIdOption (1 option per request) for silent startup sign-in,
 * and NonCancellable teardown on sign-out.
 */
object GoogleAuthManager {

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: (GoogleAccountSnapshot) -> Unit,
        onUnauthenticated: () -> Unit,
        scope: CoroutineScope
    ) {
        Firebase.auth.currentUser?.let {
            onAuthSuccess(it.toAccountSnapshot())
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onUnauthenticated()
            return
        }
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
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    Firebase.auth.currentUser?.let { onAuthSuccess(it.toAccountSnapshot()) } ?: onUnauthenticated()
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
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
            return
        }
        val activity = context.findActivity()
        if (activity == null) {
            onAuthError("Unable to launch Google Sign-In sheet from current context")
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
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    val user = Firebase.auth.currentUser
                    if (user != null) {
                        onAuthSuccess(user.toAccountSnapshot())
                    } else {
                        onAuthError("Signed in but user profile unavailable")
                    }
                } else {
                    onAuthError("Unexpected credential type")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                onAuthCancelled()
            } catch (e: Exception) {
                Log.e("Auth", "Google Sign-In failed", e)
                onAuthError(e.localizedMessage ?: "Google Sign-In failed")
            }
        }
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w("Auth", "Failed to clear credential state: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                    onSignOutComplete()
                }
            }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class SavedYouTubeTrackDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    val title: String = "",
    val artist: String = "",
    val thumbnailUrl: String = "",
    val durationSec: Long = 0L,
    val videoFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toYtItem(): YtMusicItem = YtMusicItem(
        videoId = videoId,
        title = title,
        artist = artist,
        album = "YouTube Cloud",
        durationSec = durationSec,
        thumbnailUrl = thumbnailUrl,
        isVideo = videoFlag
    )
}

/**
 * Per-user Cloud Sync Repository for YouTube Music saved songs/videos using the provisioned named database.
 * Strictly gated behind authenticated Firebase Google Sign-In UID.
 */
class YouTubeCloudRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth: FirebaseAuth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Sign in with Google to sync YouTube Music tracks.")

    fun observeSavedTracks(uid: String): Flow<List<SavedYouTubeTrackDoc>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/youtube_saved"
        emitAll(
            db.collection("users").document(uid).collection("youtube_saved")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedYouTubeTrackDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        Log.e("Firestore", "{\"op\":\"LIST\",\"path\":\"$path\",\"err\":\"${(firestoreError ?: error).message}\"}")
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun saveTrack(item: YtMusicItem): Result<Unit> {
        val docId = "yt_${item.videoId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(60)}"
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/youtube_saved/$docId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "videoId" to item.videoId.take(64),
                "title" to item.title.ifBlank { "Untitled" }.take(240),
                "artist" to item.artist.ifBlank { "YouTube Music" }.take(160),
                "thumbnailUrl" to item.thumbnailUrl.take(600),
                "durationSec" to item.durationSec.coerceIn(0L, 86400L),
                "videoFlag" to item.isVideo,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("youtube_saved")
                .document(docId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Firestore", "{\"op\":\"CREATE\",\"path\":\"$path\",\"err\":\"${e.message}\"}")
            Result.failure(e)
        }
    }

    suspend fun removeTrack(videoId: String): Result<Unit> {
        val docId = "yt_${videoId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(60)}"
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/youtube_saved/$docId"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("youtube_saved")
                .document(docId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Firestore", "{\"op\":\"DELETE\",\"path\":\"$path\",\"err\":\"${e.message}\"}")
            Result.failure(e)
        }
    }
}
