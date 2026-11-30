package com.example.orng.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.orng.auth.GoogleAccountSnapshot
import com.example.orng.auth.GoogleAuthManager
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Locale

/**
 * Full-bleed Neo-Brutalist Sign-In, Create Account, and Signed-In Profile Dialog.
 * Supports:
 * 1. Google Sign-In (Jetpack Credential Manager + microG + Supabase Browser OAuth fallback)
 * 2. Supabase Email & Password Sign-In / Sign-Up (/auth/v1/token?grant_type=password & /auth/v1/signup)
 * 3. Instant Offline / Local Listener Mode
 */
@Composable
fun AuthSignInDialog(
    account: GoogleAccountSnapshot,
    onDismiss: () -> Unit,
    onAccountChanged: (GoogleAccountSnapshot) -> Unit,
    onShowToast: (String) -> Unit = {}
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var authTab by remember { mutableStateOf("SIGN_IN") } // SIGN_IN, SIGN_UP
    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    BounzeFullBleedDialog(onDismissRequest = onDismiss) {
        BackHandler(enabled = true) { onDismiss() }

        OrngBackdrop(
            modifier = Modifier
                .fillMaxSize()
                .testTag("auth_signin_fullscreen")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 620.dp)
                ) {
                    // Solid Opaque Top Header
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (account.isSignedIn) Color(0xFFCCFF00) else Color(0xFFFFD84D))
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NeoBrutalCircleButton(
                                onClick = onDismiss,
                                bgColor = Color(0xFF111111),
                                size = 42.dp,
                                modifier = Modifier.testTag("auth_close_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = Color(0xFFCCFF00),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (account.isSignedIn) "BOUNZE! ACCOUNT" else "SIGN IN TO BOUNZE!",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = Color(0xFF111111),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (account.isSignedIn) "CLOUD SYNC & SAVED STREAMS ACTIVE" else "SYNC SAVED TRACKS · GOOGLE OR EMAIL",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFF282433),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(2.6.dp).background(Color(0xFF111111)))
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .brutalElasticOverscroll()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                            .padding(bottom = navBottomInset + 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (account.isSignedIn) {
                            // SIGNED-IN ACCOUNT PROFILE VIEW
                            OrngCard(containerColor = tokens.palette.surface) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFCCFF00))
                                            .border(2.6.dp, Color(0xFF111111), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!account.photoUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = account.photoUrl,
                                                contentDescription = account.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            NeoBrutalWinkingMascot(size = 54.dp, isWinking = true, beatPulse = 0.2f)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OrngPillBadge(
                                            text = account.authProvider.uppercase(Locale.US),
                                            bgColor = Color(0xFF7CD4FF),
                                            contentColor = Color(0xFF111111),
                                            useMono = true
                                        )
                                        Text(
                                            text = account.displayName.ifBlank { "Bounze Listener" },
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = tokens.palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = account.email.ifBlank { account.uid },
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                            color = tokens.palette.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            OrngCard(containerColor = Color(0xFF14151D)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(24.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "SUPABASE CLOUD VAULT CONNECTED",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = Color(0xFFCCFF00)
                                        )
                                        Text(
                                            text = "Saved streams and playlists sync automatically to your account.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }

                            BrutalMechanicalButton(
                                onClick = {
                                    isBusy = true
                                    GoogleAuthManager.signOut(credentialManager, scope) {
                                        isBusy = false
                                        onAccountChanged(GoogleAccountSnapshot())
                                        onShowToast("Signed out of BOUNZE!")
                                        onDismiss()
                                    }
                                },
                                containerColor = Color(0xFFFF6B6B),
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("auth_signout_btn")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Logout, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                    Text(
                                        text = if (isBusy) "SIGNING OUT..." else "SIGN OUT",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = Color(0xFF111111)
                                    )
                                }
                            }
                        } else {
                            // HERO MASCOT BANNER
                            OrngCard(containerColor = Color(0xFF14151D)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    NeoBrutalWinkingMascot(size = 64.dp, isWinking = true, beatPulse = 0.25f)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = "SYNC YOUR SOUND VAULT",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = Color(0xFFCCFF00)
                                        )
                                        Text(
                                            text = "Sign in with Google or Email to back up saved streams across your phone and tablet.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }

                            // 1. GOOGLE SIGN-IN (Credential Manager + microG + Supabase OAuth)
                            BrutalMechanicalButton(
                                onClick = {
                                    if (isBusy) return@BrutalMechanicalButton
                                    isBusy = true
                                    statusMessage = null
                                    isError = false
                                    GoogleAuthManager.onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = { snap ->
                                            isBusy = false
                                            onAccountChanged(snap)
                                            onShowToast("Welcome, ${snap.displayName}!")
                                            onDismiss()
                                        },
                                        onAuthError = { err ->
                                            isBusy = false
                                            isError = true
                                            statusMessage = err
                                        },
                                        onAuthCancelled = {
                                            isBusy = false
                                            isError = false
                                            statusMessage = "Sign-in cancelled"
                                        },
                                        scope = scope
                                    )
                                },
                                containerColor = Color(0xFFCCFF00),
                                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("auth_google_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.4.dp,
                                            color = Color(0xFF111111)
                                        )
                                    } else {
                                        Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                                    }
                                    Text(
                                        text = "CONTINUE WITH GOOGLE",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = Color(0xFF111111)
                                    )
                                }
                            }

                            // Divider
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(Modifier.weight(1f).height(2.dp).background(tokens.palette.ink.copy(alpha = 0.25f)))
                                Text(
                                    text = "OR EMAIL & PASSWORD",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.inkMuted
                                )
                                Box(Modifier.weight(1f).height(2.dp).background(tokens.palette.ink.copy(alpha = 0.25f)))
                            }

                            // 2. EMAIL / PASSWORD SIGN IN OR CREATE ACCOUNT
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NeoBrutalOptionPill(
                                    label = "SIGN IN",
                                    selected = authTab == "SIGN_IN",
                                    selectedColor = Color(0xFF7CD4FF),
                                    onClick = { authTab = "SIGN_IN"; statusMessage = null },
                                    modifier = Modifier.weight(1f)
                                )
                                NeoBrutalOptionPill(
                                    label = "CREATE ACCOUNT",
                                    selected = authTab == "SIGN_UP",
                                    selectedColor = Color(0xFFFF9DE2),
                                    onClick = { authTab = "SIGN_UP"; statusMessage = null },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            OrngCard(containerColor = tokens.palette.surface) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AnimatedContent(
                                        targetState = authTab,
                                        transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(110)) },
                                        label = "auth_mode_fields"
                                    ) { tab ->
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            if (tab == "SIGN_UP") {
                                                AuthInputBox(
                                                    label = "DISPLAY NAME",
                                                    value = displayName,
                                                    onValueChange = { displayName = it },
                                                    placeholder = "Your name or handle...",
                                                    leadingIcon = Icons.Rounded.Person
                                                )
                                            }
                                            AuthInputBox(
                                                label = "EMAIL ADDRESS",
                                                value = email,
                                                onValueChange = { email = it },
                                                placeholder = "you@example.com",
                                                leadingIcon = Icons.Rounded.Email,
                                                keyboardType = KeyboardType.Email
                                            )
                                            AuthInputBox(
                                                label = "PASSWORD",
                                                value = password,
                                                onValueChange = { password = it },
                                                placeholder = "At least 6 characters",
                                                leadingIcon = Icons.Rounded.Lock,
                                                keyboardType = KeyboardType.Password,
                                                isPassword = true,
                                                passwordVisible = passwordVisible,
                                                onTogglePasswordVisible = { passwordVisible = !passwordVisible }
                                            )
                                        }
                                    }

                                    if (!statusMessage.isNullOrBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isError) Color(0xFFFF6B6B) else Color(0xFFCCFF00))
                                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = statusMessage.orEmpty(),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = Color(0xFF111111)
                                            )
                                        }
                                    }

                                    BrutalMechanicalButton(
                                        onClick = {
                                            if (isBusy) return@BrutalMechanicalButton
                                            val cleanEmail = email.trim()
                                            if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
                                                isError = true
                                                statusMessage = "Enter a valid email address"
                                                return@BrutalMechanicalButton
                                            }
                                            if (password.length < 6) {
                                                isError = true
                                                statusMessage = "Password must be at least 6 characters"
                                                return@BrutalMechanicalButton
                                            }
                                            isBusy = true
                                            statusMessage = null
                                            isError = false
                                            scope.launch {
                                                val result = if (authTab == "SIGN_UP") {
                                                    SupabaseEmailAuthHelper.signUp(
                                                        context = context,
                                                        email = cleanEmail,
                                                        password = password,
                                                        displayName = displayName.trim()
                                                    )
                                                } else {
                                                    SupabaseEmailAuthHelper.signIn(
                                                        context = context,
                                                        email = cleanEmail,
                                                        password = password
                                                    )
                                                }
                                                isBusy = false
                                                result.onSuccess { outcome ->
                                                    if (outcome.snapshot != null) {
                                                        onAccountChanged(outcome.snapshot)
                                                        onShowToast("Signed in as ${outcome.snapshot.displayName}!")
                                                        onDismiss()
                                                    } else {
                                                        isError = false
                                                        statusMessage = outcome.infoMessage
                                                    }
                                                }.onFailure { err ->
                                                    isError = true
                                                    statusMessage = err.message ?: "Authentication failed"
                                                }
                                            }
                                        },
                                        containerColor = if (authTab == "SIGN_UP") Color(0xFFFF9DE2) else Color(0xFF7CD4FF),
                                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("auth_email_submit_btn")
                                    ) {
                                        Text(
                                            text = if (authTab == "SIGN_UP") "CREATE SUPABASE ACCOUNT" else "SIGN IN WITH EMAIL",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = tokens.displayFont,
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
    }
}

@Composable
private fun AuthInputBox(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePasswordVisible: (() -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 9.5.sp
            ),
            color = tokens.palette.inkMuted
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.palette.surface2)
                .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(leadingIcon, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(18.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.palette.inkMuted.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = tokens.palette.ink,
                        fontWeight = FontWeight.Bold
                    ),
                    cursorBrush = SolidColor(tokens.palette.accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (isPassword && onTogglePasswordVisible != null) {
                Icon(
                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = "Toggle password visibility",
                    tint = tokens.palette.ink,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { onTogglePasswordVisible() }
                )
            }
        }
    }
}

private data class EmailAuthOutcome(
    val snapshot: GoogleAccountSnapshot?,
    val infoMessage: String = ""
)

/**
 * Direct Supabase Auth REST client for Email/Password Sign-In & Sign-Up.
 * Uses the exact same SharedPreferences session store as GoogleAuthManager.
 */
private object SupabaseEmailAuthHelper {
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private const val PREFS_NAME = "bounze_oidc_supabase_auth"

    suspend fun signIn(
        context: Context,
        email: String,
        password: String
    ): Result<EmailAuthOutcome> = withContext(Dispatchers.IO) {
        val cfg = GoogleAuthManager.resolveSupabaseConfig(context)
            ?: return@withContext Result.failure(IllegalStateException("Supabase URL/key missing in strings.xml"))
        runCatching {
            val payload = JSONObject().apply {
                put("email", email)
                put("password", password)
            }
            val req = Request.Builder()
                .url("${cfg.first}/auth/v1/token?grant_type=password")
                .header("apikey", cfg.second)
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonType))
                .build()
            GoogleAuthManager.httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = runCatching {
                        val obj = JSONObject(raw)
                        obj.optString("error_description").ifBlank { obj.optString("msg", "Invalid email or password") }
                    }.getOrDefault("Sign in failed (HTTP ${resp.code})")
                    throw IllegalStateException(msg)
                }
                val snap = persistSupabaseSessionJson(context, raw, email)
                EmailAuthOutcome(snapshot = snap)
            }
        }
    }

    suspend fun signUp(
        context: Context,
        email: String,
        password: String,
        displayName: String
    ): Result<EmailAuthOutcome> = withContext(Dispatchers.IO) {
        val cfg = GoogleAuthManager.resolveSupabaseConfig(context)
            ?: return@withContext Result.failure(IllegalStateException("Supabase URL/key missing in strings.xml"))
        runCatching {
            val payload = JSONObject().apply {
                put("email", email)
                put("password", password)
                if (displayName.isNotBlank()) {
                    put("data", JSONObject().apply { put("full_name", displayName) })
                }
            }
            val req = Request.Builder()
                .url("${cfg.first}/auth/v1/signup")
                .header("apikey", cfg.second)
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonType))
                .build()
            GoogleAuthManager.httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = runCatching {
                        val obj = JSONObject(raw)
                        obj.optString("msg").ifBlank { obj.optString("error_description", "Sign up failed") }
                    }.getOrDefault("Sign up failed (HTTP ${resp.code})")
                    throw IllegalStateException(msg)
                }
                val root = JSONObject(raw)
                val accessToken = root.optString("access_token")
                if (accessToken.isNotBlank()) {
                    val snap = persistSupabaseSessionJson(context, raw, email)
                    EmailAuthOutcome(snapshot = snap)
                } else {
                    EmailAuthOutcome(
                        snapshot = null,
                        infoMessage = "Account created! Check your email to confirm, then sign in."
                    )
                }
            }
        }
    }

    private fun persistSupabaseSessionJson(
        context: Context,
        raw: String,
        fallbackEmail: String
    ): GoogleAccountSnapshot {
        val root = JSONObject(raw)
        val accessToken = root.optString("access_token")
        val refreshToken = root.optString("refresh_token")
        val expiresAt = root.optLong("expires_at", 0L)
        val user = root.optJSONObject("user") ?: root
        val uid = user.optString("id")
        val email = user.optString("email", fallbackEmail)
        val meta = user.optJSONObject("user_metadata")
        val name = meta?.optString("full_name")?.takeIf { it.isNotBlank() }
            ?: email.substringBefore('@').ifBlank { "Bounze Listener" }
        val photo = meta?.optString("avatar_url")?.takeIf { it.isNotBlank() }

        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString("uid", uid)
            .putString("display_name", name)
            .putString("email", email)
            .putString("photo_url", photo)
            .putString("id_token", "")
            .putString("access_token", accessToken)
            .putString("refresh_token", refreshToken)
            .putLong("expires_at", expiresAt)
            .putString("provider", "supabase_email")
            .apply()

        return GoogleAccountSnapshot(
            uid = uid,
            displayName = name,
            email = email,
            photoUrl = photo,
            authProvider = "supabase_email"
        )
    }
}
