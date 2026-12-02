package com.example.orng.ui

import android.content.Context
import android.view.HapticFeedbackConstants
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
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

@Composable
fun AuthSignInDialog(
    account: GoogleAccountSnapshot,
    onDismiss: () -> Unit,
    onAccountChanged: (GoogleAccountSnapshot) -> Unit,
    onShowToast: (String) -> Unit = {}
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var authTab by remember { mutableStateOf("SIGN_IN") }
    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val providerBadgeLabel = remember(account.authProvider) {
        when {
            account.authProvider.contains("google", ignoreCase = true) ||
                account.authProvider.contains("oauth", ignoreCase = true) -> "GOOGLE ACCOUNT"
            account.authProvider.contains("email", ignoreCase = true) -> "EMAIL VAULT"
            else -> "LOCAL PROFILE"
        }
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = true) {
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
                    // Edge-to-edge zero-crop header extending cleanly behind status bar & display cutout
                    BrutalModalTopHeader(
                        title = if (account.isSignedIn) "BOUNZE! ACCOUNT" else "BOUNZE! SIGN IN",
                        subtitle = if (account.isSignedIn) "CLOUD SYNC ACTIVE" else "GOOGLE OR EMAIL · SYNC SOUND VAULT",
                        headerBg = if (account.isSignedIn) Color(0xFFCCFF00) else Color(0xFFFFD84D),
                        onClose = onDismiss
                    )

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
                                            .size(66.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFCCFF00))
                                            .border(2.4.dp, Color(0xFF111111), CircleShape),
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
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = Color(0xFF111111),
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OrngPillBadge(
                                            text = providerBadgeLabel,
                                            bgColor = Color(0xFF7CD4FF),
                                            contentColor = Color(0xFF111111),
                                            useMono = true
                                        )
                                        Text(
                                            text = account.displayName.ifBlank { "BOUNZE Listener" },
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
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(24.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "CLOUD SYNC ACTIVE",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = Color(0xFFCCFF00)
                                            )
                                            Text(
                                                text = "Saved streams, custom themes, EQ profiles, and playlists stay linked to your account.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.82f)
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OrngPillBadge(text = "ENCRYPTED SESSION", bgColor = Color(0xFF7CD4FF), contentColor = Color(0xFF111111), useMono = true)
                                        OrngPillBadge(text = "VERIFIED", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                                    }
                                }
                            }

                            BrutalMechanicalButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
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
                            OrngCard(containerColor = Color(0xFF14151D)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFCCFF00))
                                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VerifiedUser,
                                            contentDescription = null,
                                            tint = Color(0xFF111111),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = "BOUNZE! SOUND VAULT",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = Color(0xFFCCFF00)
                                        )
                                        Text(
                                            text = "One-tap native Google Sign-In or Email & Password to sync your music hub.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }

                            BrutalMechanicalButton(
                                onClick = {
                                    if (isBusy) return@BrutalMechanicalButton
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    isBusy = true
                                    statusMessage = null
                                    isError = false
                                    GoogleAuthManager.onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = { snap ->
                                            isBusy = false
                                            onAccountChanged(snap)
                                            onShowToast("Welcome to BOUNZE!, ${snap.displayName}!")
                                            onDismiss()
                                        },
                                        onAuthError = { err ->
                                            isBusy = false
                                            isError = !err.contains("browser", ignoreCase = true)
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

                                            if (tab == "SIGN_UP" && password.isNotEmpty()) {
                                                val strong = password.length >= 8 && password.any { it.isDigit() }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        tint = if (strong) Color(0xFF16A34A) else Color(0xFFD97706),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = if (strong) "STRONG PASSWORD" else if (password.length >= 6) "GOOD (ADD A NUMBER FOR STRONG)" else "MINIMUM 6 CHARACTERS",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = tokens.monoFont,
                                                            fontWeight = FontWeight.Black,
                                                            fontSize = 9.sp
                                                        ),
                                                        color = tokens.palette.inkMuted
                                                    )
                                                }
                                            }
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
                                            text = if (authTab == "SIGN_UP") "CREATE ACCOUNT" else "SIGN IN WITH EMAIL",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = Color(0xFF111111)
                                        )
                                    }

                                    if (authTab == "SIGN_IN") {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        val cleanEmail = email.trim()
                                                        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
                                                            isError = true
                                                            statusMessage = "Enter your email above first to send a reset link"
                                                            return@clickable
                                                        }
                                                        isBusy = true
                                                        scope.launch {
                                                            val res = SupabaseEmailAuthHelper.sendPasswordReset(context, cleanEmail)
                                                            isBusy = false
                                                            res.onSuccess { msg ->
                                                                isError = false
                                                                statusMessage = msg
                                                            }.onFailure { err ->
                                                                isError = true
                                                                statusMessage = err.message ?: "Could not send reset email"
                                                            }
                                                        }
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Rounded.LockReset, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(15.dp))
                                                Text(
                                                    text = "FORGOT PASSWORD?",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 9.5.sp
                                                    ),
                                                    color = tokens.palette.inkMuted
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
    }
}

@Composable
private fun AuthInputBox(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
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

private object SupabaseEmailAuthHelper {
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    suspend fun signIn(
        context: Context,
        email: String,
        password: String
    ): Result<EmailAuthOutcome> = withContext(Dispatchers.IO) {
        val cfg = GoogleAuthManager.resolveSupabaseConfig(context)
            ?: return@withContext Result.failure(IllegalStateException("Cloud sync is not configured"))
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
                val snap = persistSessionFromJson(context, raw, email)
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
            ?: return@withContext Result.failure(IllegalStateException("Cloud sync is not configured"))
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
                    val snap = persistSessionFromJson(context, raw, email)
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

    suspend fun sendPasswordReset(
        context: Context,
        email: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val cfg = GoogleAuthManager.resolveSupabaseConfig(context)
            ?: return@withContext Result.failure(IllegalStateException("Cloud sync is not configured"))
        runCatching {
            val payload = JSONObject().apply { put("email", email) }
            val req = Request.Builder()
                .url("${cfg.first}/auth/v1/recover")
                .header("apikey", cfg.second)
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonType))
                .build()
            GoogleAuthManager.httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Unable to send password reset email (HTTP ${resp.code})")
                }
                "Password reset link sent to $email!"
            }
        }
    }

    private fun persistSessionFromJson(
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
            ?: email.substringBefore('@').ifBlank { "BOUNZE Listener" }
        val photo = meta?.optString("avatar_url")?.takeIf { it.isNotBlank() }

        return GoogleAuthManager.persistExternalSession(
            context = context,
            uid = uid,
            displayName = name,
            email = email,
            photoUrl = photo,
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresAtEpochSec = expiresAt,
            provider = "email"
        )
    }
}
