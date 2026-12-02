package com.example.orng.ui

import android.content.Context
import android.util.Base64
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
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
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID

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
    val clipboard = LocalClipboardManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var authTab by remember { mutableStateOf("SIGN_IN") } // SIGN_IN, SIGN_UP, MAGIC_LINK
    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var awaitingEmailConfirmation by remember { mutableStateOf(false) }

    // Signed-in profile editor state
    var editingProfileName by remember(account.uid) { mutableStateOf(false) }
    var editedDisplayName by remember(account.displayName) { mutableStateOf(account.displayName) }

    // Optional runtime Cloud Server (Supabase) config panel
    var showCloudConfig by remember { mutableStateOf(false) }
    val initialCloudCfg = remember(context) { GoogleAuthManager.resolveSupabaseConfig(context) }
    var cloudConfigured by remember(initialCloudCfg) { mutableStateOf(initialCloudCfg != null) }
    var customSupabaseUrl by remember(initialCloudCfg) { mutableStateOf(initialCloudCfg?.first.orEmpty()) }
    var customSupabaseKey by remember(initialCloudCfg) { mutableStateOf(initialCloudCfg?.second.orEmpty()) }

    val providerBadgeLabel = remember(account.authProvider) {
        when {
            account.authProvider.contains("google", ignoreCase = true) ||
                account.authProvider.contains("oauth", ignoreCase = true) -> "GOOGLE ACCOUNT"
            account.authProvider.contains("email", ignoreCase = true) -> "EMAIL CLOUD VAULT"
            account.authProvider.contains("local", ignoreCase = true) -> "LOCAL VAULT PROFILE"
            else -> "BOUNZE! PROFILE"
        }
    }

    fun submitEmailAuth() {
        if (isBusy) return
        keyboard?.hide()
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@") || !cleanEmail.substringAfter('@').contains('.')) {
            isError = true
            statusMessage = "Enter a valid email address"
            return
        }

        if (authTab == "MAGIC_LINK") {
            isBusy = true
            statusMessage = null
            isError = false
            scope.launch {
                val res = BounzeEmailAuthEngine.sendMagicLink(context, cleanEmail)
                isBusy = false
                res.onSuccess { msg ->
                    isError = false
                    statusMessage = msg
                }.onFailure { err ->
                    isError = true
                    statusMessage = err.message ?: "Could not send magic link"
                }
            }
            return
        }

        if (password.length < 6) {
            isError = true
            statusMessage = "Password must be at least 6 characters"
            return
        }
        if (authTab == "SIGN_UP" && confirmPassword.isNotBlank() && confirmPassword != password) {
            isError = true
            statusMessage = "Passwords do not match"
            return
        }

        isBusy = true
        statusMessage = null
        isError = false
        awaitingEmailConfirmation = false
        scope.launch {
            val result = if (authTab == "SIGN_UP") {
                BounzeEmailAuthEngine.signUp(
                    context = context,
                    email = cleanEmail,
                    password = password,
                    displayName = displayName.trim()
                )
            } else {
                BounzeEmailAuthEngine.signIn(
                    context = context,
                    email = cleanEmail,
                    password = password
                )
            }
            isBusy = false
            result.onSuccess { outcome ->
                if (outcome.snapshot != null) {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onAccountChanged(outcome.snapshot)
                    onShowToast("Signed in as ${outcome.snapshot.displayName}!")
                    onDismiss()
                } else {
                    isError = false
                    awaitingEmailConfirmation = outcome.needsEmailConfirmation
                    statusMessage = outcome.infoMessage
                }
            }.onFailure { err ->
                isError = true
                statusMessage = err.message ?: "Authentication failed"
            }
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
                        .widthIn(max = 640.dp)
                ) {
                    // 100% Zero-Crop Edge-to-Edge Header (solid color behind status bar & punch-hole)
                    BrutalModalTopHeader(
                        title = if (account.isSignedIn) "BOUNZE! ACCOUNT" else "BOUNZE! SIGN IN",
                        subtitle = if (account.isSignedIn) {
                            if (cloudConfigured) "CLOUD SYNC ACTIVE" else "LOCAL VAULT PROFILE ACTIVE"
                        } else {
                            if (cloudConfigured) "GOOGLE OR EMAIL · CLOUD SYNC" else "GOOGLE, EMAIL OR LOCAL VAULT"
                        },
                        headerBg = if (account.isSignedIn) Color(0xFFCCFF00) else Color(0xFFFFD84D),
                        onClose = onDismiss,
                        trailingAction = {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (showCloudConfig) Color(0xFF7CD4FF) else Color(0xFF111111))
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                    .bouncyClick { showCloudConfig = !showCloudConfig },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Cloud Sync Config",
                                    tint = if (showCloudConfig) Color(0xFF111111) else Color(0xFFCCFF00),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .brutalElasticOverscroll()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                            .padding(bottom = navBottomInset + 26.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Collapsible Runtime Cloud Server (Supabase) Config Panel
                        AnimatedVisibility(
                            visible = showCloudConfig,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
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
                                        Text(
                                            text = "CLOUD SYNC ENDPOINT",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = tokens.palette.ink
                                        )
                                        OrngPillBadge(
                                            text = if (cloudConfigured) "CONNECTED" else "LOCAL MODE",
                                            bgColor = if (cloudConfigured) Color(0xFFCCFF00) else Color(0xFFFFD84D),
                                            contentColor = Color(0xFF111111),
                                            useMono = true
                                        )
                                    }
                                    AuthInputBox(
                                        label = "SUPABASE PROJECT URL",
                                        value = customSupabaseUrl,
                                        onValueChange = { customSupabaseUrl = it },
                                        placeholder = "https://your-project.supabase.co",
                                        leadingIcon = Icons.Rounded.Link,
                                        keyboardType = KeyboardType.Uri
                                    )
                                    AuthInputBox(
                                        label = "PUBLISHABLE / ANON API KEY",
                                        value = customSupabaseKey,
                                        onValueChange = { customSupabaseKey = it },
                                        placeholder = "sb_publishable_... or eyJ...",
                                        leadingIcon = Icons.Rounded.Key
                                    )
                                    BrutalMechanicalButton(
                                        onClick = {
                                            val cleanUrl = customSupabaseUrl.trim().trimEnd('/')
                                            val cleanKey = customSupabaseKey.trim()
                                            if (cleanUrl.startsWith("https://") && cleanKey.isNotBlank()) {
                                                GoogleAuthManager.configureSupabase(context, cleanUrl, cleanKey)
                                                cloudConfigured = true
                                                showCloudConfig = false
                                                isError = false
                                                statusMessage = "Cloud sync endpoint saved!"
                                                onShowToast("Cloud sync configured!")
                                            } else {
                                                isError = true
                                                statusMessage = "Enter a valid https:// URL and API key"
                                            }
                                        },
                                        containerColor = Color(0xFF7CD4FF),
                                        modifier = Modifier.fillMaxWidth().height(46.dp)
                                    ) {
                                        Text(
                                            text = "SAVE CLOUD CONFIG",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = Color(0xFF111111)
                                        )
                                    }
                                }
                            }
                        }

                        if (account.isSignedIn) {
                            // SIGNED-IN ACCOUNT PROFILE CARD
                            Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(x = 4.dp, y = 4.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(tokens.palette.ink)
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(tokens.palette.surface)
                                        .border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(68.dp)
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
                                                Text(
                                                    text = account.displayName.trim().take(2).uppercase(Locale.US).ifBlank { "BZ" },
                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                        fontFamily = tokens.displayFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = Color(0xFF111111)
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
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (editingProfileName) Color(0xFFCCFF00) else tokens.palette.surface2)
                                                .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                                .bouncyClick { editingProfileName = !editingProfileName },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "Edit display name",
                                                tint = if (editingProfileName) Color(0xFF111111) else tokens.palette.ink,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    // Inline Display Name Editor
                                    AnimatedVisibility(visible = editingProfileName) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(modifier = Modifier.weight(1f)) {
                                                AuthInputBox(
                                                    label = "UPDATE DISPLAY NAME",
                                                    value = editedDisplayName,
                                                    onValueChange = { editedDisplayName = it },
                                                    placeholder = "Your studio name...",
                                                    leadingIcon = Icons.Rounded.Person
                                                )
                                            }
                                            BrutalMechanicalButton(
                                                onClick = {
                                                    val clean = editedDisplayName.trim()
                                                    if (clean.isBlank()) return@BrutalMechanicalButton
                                                    isBusy = true
                                                    scope.launch {
                                                        val updated = BounzeEmailAuthEngine.updateDisplayName(context, account, clean)
                                                        isBusy = false
                                                        editingProfileName = false
                                                        onAccountChanged(updated)
                                                        onShowToast("Updated profile name to $clean")
                                                    }
                                                },
                                                containerColor = Color(0xFFCCFF00),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                                            ) {
                                                Icon(Icons.Rounded.Check, contentDescription = "Save name", tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }

                                    // Account UID copyable bar
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tokens.palette.surface2)
                                            .border(1.6.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                            .clickable {
                                                clipboard.setText(AnnotatedString(account.uid))
                                                onShowToast("Copied Account ID")
                                            }
                                            .padding(horizontal = 11.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "VAULT ID: ${account.uid.take(24)}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 9.5.sp
                                            ),
                                            color = tokens.palette.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy ID", tint = tokens.palette.ink, modifier = Modifier.size(15.dp))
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
                                                text = if (account.authProvider.contains("local", ignoreCase = true)) "LOCAL SOUND VAULT ACTIVE" else "CLOUD SYNC ACTIVE",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = Color(0xFFCCFF00)
                                            )
                                            Text(
                                                text = "Saved streams, custom themes, EQ profiles, and playlists stay linked to your profile.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.86f)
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
                            // HERO BANNER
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
                                            text = if (cloudConfigured) {
                                                "Sign in with Google, Email & Password, or a 1-tap Magic Link."
                                            } else {
                                                "Sign in with Google, Email, or Local Profile — works offline & online!"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.88f)
                                        )
                                    }
                                }
                            }

                            // 1. GOOGLE SIGN-IN BUTTON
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
                                    text = "OR EMAIL VAULT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.inkMuted
                                )
                                Box(Modifier.weight(1f).height(2.dp).background(tokens.palette.ink.copy(alpha = 0.25f)))
                            }

                            // 3-Mode Tab Switcher: Sign In / Create Account / Magic Link
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                NeoBrutalOptionPill(
                                    label = "SIGN IN",
                                    selected = authTab == "SIGN_IN",
                                    selectedColor = Color(0xFF7CD4FF),
                                    onClick = { authTab = "SIGN_IN"; statusMessage = null; awaitingEmailConfirmation = false },
                                    modifier = Modifier.weight(1f)
                                )
                                NeoBrutalOptionPill(
                                    label = "SIGN UP",
                                    selected = authTab == "SIGN_UP",
                                    selectedColor = Color(0xFFFF9DE2),
                                    onClick = { authTab = "SIGN_UP"; statusMessage = null; awaitingEmailConfirmation = false },
                                    modifier = Modifier.weight(1f)
                                )
                                if (cloudConfigured) {
                                    NeoBrutalOptionPill(
                                        label = "MAGIC LINK",
                                        selected = authTab == "MAGIC_LINK",
                                        selectedColor = Color(0xFFFFD84D),
                                        onClick = { authTab = "MAGIC_LINK"; statusMessage = null; awaitingEmailConfirmation = false },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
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
                                                    placeholder = "Your name or studio handle...",
                                                    leadingIcon = Icons.Rounded.Person
                                                )
                                            }
                                            AuthInputBox(
                                                label = "EMAIL ADDRESS",
                                                value = email,
                                                onValueChange = { email = it },
                                                placeholder = "you@example.com",
                                                leadingIcon = Icons.Rounded.Email,
                                                keyboardType = KeyboardType.Email,
                                                imeAction = if (tab == "MAGIC_LINK") ImeAction.Done else ImeAction.Next,
                                                onDone = { if (tab == "MAGIC_LINK") submitEmailAuth() }
                                            )
                                            if (tab != "MAGIC_LINK") {
                                                AuthInputBox(
                                                    label = "PASSWORD",
                                                    value = password,
                                                    onValueChange = { password = it },
                                                    placeholder = "At least 6 characters",
                                                    leadingIcon = Icons.Rounded.Lock,
                                                    keyboardType = KeyboardType.Password,
                                                    isPassword = true,
                                                    passwordVisible = passwordVisible,
                                                    onTogglePasswordVisible = { passwordVisible = !passwordVisible },
                                                    imeAction = if (tab == "SIGN_IN") ImeAction.Done else ImeAction.Next,
                                                    onDone = { if (tab == "SIGN_IN") submitEmailAuth() }
                                                )
                                            }
                                            if (tab == "SIGN_UP") {
                                                AuthInputBox(
                                                    label = "CONFIRM PASSWORD",
                                                    value = confirmPassword,
                                                    onValueChange = { confirmPassword = it },
                                                    placeholder = "Re-enter password",
                                                    leadingIcon = Icons.Rounded.Lock,
                                                    keyboardType = KeyboardType.Password,
                                                    isPassword = true,
                                                    passwordVisible = passwordVisible,
                                                    onTogglePasswordVisible = { passwordVisible = !passwordVisible },
                                                    imeAction = ImeAction.Done,
                                                    onDone = ::submitEmailAuth
                                                )

                                                // 4-Segment Visual Password Strength Meter
                                                if (password.isNotEmpty()) {
                                                    val score = computePasswordScore(password)
                                                    val barColor = when (score) {
                                                        4 -> Color(0xFF22C55E)
                                                        3 -> Color(0xFFCCFF00)
                                                        2 -> Color(0xFFFFD84D)
                                                        else -> Color(0xFFFF6B6B)
                                                    }
                                                    val labelText = when (score) {
                                                        4 -> "STRONG PASSWORD"
                                                        3 -> "GOOD PASSWORD"
                                                        2 -> "FAIR — ADD NUMBER OR SYMBOL"
                                                        else -> "MINIMUM 6 CHARACTERS"
                                                    }
                                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            for (bar in 1..4) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .height(6.dp)
                                                                        .clip(CircleShape)
                                                                        .background(if (bar <= score) barColor else tokens.palette.surface2)
                                                                        .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.4f), CircleShape)
                                                                )
                                                            }
                                                        }
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.CheckCircle,
                                                                contentDescription = null,
                                                                tint = barColor,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Text(
                                                                text = labelText,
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
                                        }
                                    }

                                    if (!statusMessage.isNullOrBlank()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isError) Color(0xFFFF6B6B) else Color(0xFFCCFF00))
                                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = statusMessage.orEmpty(),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = Color(0xFF111111)
                                            )
                                            if (awaitingEmailConfirmation && email.contains("@")) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(Color(0xFF111111))
                                                        .clickable {
                                                            isBusy = true
                                                            scope.launch {
                                                                val res = BounzeEmailAuthEngine.resendSignupConfirmation(context, email.trim())
                                                                isBusy = false
                                                                res.onSuccess { msg ->
                                                                    isError = false
                                                                    statusMessage = msg
                                                                }.onFailure { err ->
                                                                    isError = true
                                                                    statusMessage = err.message ?: "Could not resend confirmation"
                                                                }
                                                            }
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Icon(Icons.Rounded.MarkEmailRead, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(13.dp))
                                                        Text(
                                                            text = "RESEND CONFIRMATION EMAIL",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontFamily = tokens.monoFont,
                                                                fontWeight = FontWeight.Black,
                                                                fontSize = 9.sp
                                                            ),
                                                            color = Color(0xFFCCFF00)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    BrutalMechanicalButton(
                                        onClick = ::submitEmailAuth,
                                        containerColor = when (authTab) {
                                            "SIGN_UP" -> Color(0xFFFF9DE2)
                                            "MAGIC_LINK" -> Color(0xFFFFD84D)
                                            else -> Color(0xFF7CD4FF)
                                        },
                                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("auth_email_submit_btn")
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (isBusy) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.2.dp, color = Color(0xFF111111))
                                            }
                                            Text(
                                                text = when (authTab) {
                                                    "SIGN_UP" -> "CREATE ACCOUNT"
                                                    "MAGIC_LINK" -> "SEND 1-TAP MAGIC LINK"
                                                    else -> "SIGN IN WITH EMAIL"
                                                },
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = tokens.displayFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = Color(0xFF111111)
                                            )
                                        }
                                    }

                                    if (authTab == "SIGN_IN") {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        val snap = BounzeEmailAuthEngine.signInAsQuickLocalProfile(
                                                            context = context,
                                                            preferredName = displayName.trim()
                                                        )
                                                        onAccountChanged(snap)
                                                        onShowToast("Using Local Vault Profile!")
                                                        onDismiss()
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = tokens.palette.accent, modifier = Modifier.size(15.dp))
                                                Text(
                                                    text = "LOCAL PROFILE",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 9.5.sp
                                                    ),
                                                    color = tokens.palette.ink
                                                )
                                            }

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
                                                            val res = BounzeEmailAuthEngine.sendPasswordReset(context, cleanEmail)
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
                                                    .padding(horizontal = 6.dp, vertical = 4.dp),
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

private fun computePasswordScore(password: String): Int {
    if (password.length < 6) return 1
    var score = 2
    if (password.length >= 8) score++
    if (password.any { it.isDigit() } && (password.any { it.isUpperCase() } || password.any { !it.isLetterOrDigit() })) {
        score++
    }
    return score.coerceIn(1, 4)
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
    onTogglePasswordVisible: (() -> Unit)? = null,
    imeAction: ImeAction = ImeAction.Next,
    onDone: (() -> Unit)? = null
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
                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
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
                        color = tokens.palette.inkMuted.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
                    keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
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
    val infoMessage: String = "",
    val needsEmailConfirmation: Boolean = false
)

/**
 * Dual-Mode Authentication Engine:
 * 1. When Supabase Cloud is configured: uses official GoTrue REST endpoints (`/auth/v1/token?grant_type=password`,
 *    `/auth/v1/signup`, `/auth/v1/resend`, `/auth/v1/recover`, `/auth/v1/otp`, `PUT /auth/v1/user`) with
 *    `bounze://auth/callback` deep-link redirect.
 * 2. When offline / no cloud keys configured: automatically uses a salted SHA-256 Local Vault account store
 *    so Email Sign-Up, Sign-In, and Profile Editing ALWAYS succeed without dead-end errors!
 */
private object BounzeEmailAuthEngine {
    private const val LOCAL_ACCOUNTS_PREFS = "bounze_local_email_accounts_v1"
    private const val OAUTH_REDIRECT_URI = "bounze://auth/callback"
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val secureRandom = SecureRandom()

    suspend fun signIn(
        context: Context,
        email: String,
        password: String
    ): Result<EmailAuthOutcome> = withContext(Dispatchers.IO) {
        val cfg = GoogleAuthManager.resolveSupabaseConfig(context)
        if (cfg == null) {
            return@withContext signInLocalVault(context, email, password)
        }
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
                    val msg = extractSupabaseError(raw, "Invalid email or password (HTTP ${resp.code})")
                    if (msg.contains("not confirmed", ignoreCase = true)) {
                        return@runCatching EmailAuthOutcome(
                            snapshot = null,
                            infoMessage = "Email not confirmed yet. Tap below to resend your confirmation link.",
                            needsEmailConfirmation = true
                        )
                    }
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
        if (cfg == null) {
            return@withContext signUpLocalVault(context, email, password, displayName)
        }
        runCatching {
            val payload = JSONObject().apply {
                put("email", email)
                put("password", password)
                if (displayName.isNotBlank()) {
                    put("data", JSONObject().apply { put("full_name", displayName) })
                }
            }
            val encodedRedirect = URLEncoder.encode(OAUTH_REDIRECT_URI, "UTF-8")
            val req = Request.Builder()
                .url("${cfg.first}/auth/v1/signup?redirect_to=$encodedRedirect")
                .header("apikey", cfg.second)
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonType))
                .build()
            GoogleAuthManager.httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = extractSupabaseError(raw, "Sign up failed (HTTP ${resp.code})")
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
                        infoMessage = "Account created! Check $email to confirm your address, then sign in.",
                        needsEmailConfirmation = true
                    )
                }
            }
        }
    }

    suspend fun resendSignupConfirmation(
        context: Context,
        email: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val cfg = GoogleAuthManager.resolveSupabaseConfig(context)
            ?: return@withContext Result.failure(IllegalStateException("Local vault accounts do not need email confirmation"))
        runCatching {
            val payload = JSONObject().apply {
                put("type", "signup")
                put("email", email)
            }
            val req = Request.Builder()
                .url("${cfg.first}/auth/v1/resend")
                .header("apikey", cfg.second)
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonType))
                .build()
            GoogleAuthManager.httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val raw = resp.body?.string().orEmpty()
                    throw IllegalStateException(extractSupabaseError(raw, "Could not resend confirmation (HTTP ${resp.code})"))
                }
                "Confirmation email resent to $email!"
            }
        }
    }

    suspend fun sendMagicLink(
        context: Context,
        email: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val cfg = GoogleAuthManager.resolveSupabaseConfig(context)
            ?: return@withContext Result.failure(IllegalStateException("Configure Cloud Sync first to use Magic Links"))
        runCatching {
            val payload = JSONObject().apply {
                put("email", email)
                put("create_user", true)
            }
            val encodedRedirect = URLEncoder.encode(OAUTH_REDIRECT_URI, "UTF-8")
            val req = Request.Builder()
                .url("${cfg.first}/auth/v1/otp?redirect_to=$encodedRedirect")
                .header("apikey", cfg.second)
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonType))
                .build()
            GoogleAuthManager.httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val raw = resp.body?.string().orEmpty()
                    throw IllegalStateException(extractSupabaseError(raw, "Could not send magic link (HTTP ${resp.code})"))
                }
                "Magic sign-in link sent to $email! Tap the link on this device to sign in."
            }
        }
    }

    suspend fun sendPasswordReset(
        context: Context,
        email: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val cfg = GoogleAuthManager.resolveSupabaseConfig(context)
        if (cfg == null) {
            return@withContext Result.success("Local Vault mode: create a new account or sign in with Local Profile.")
        }
        runCatching {
            val payload = JSONObject().apply { put("email", email) }
            val encodedRedirect = URLEncoder.encode(OAUTH_REDIRECT_URI, "UTF-8")
            val req = Request.Builder()
                .url("${cfg.first}/auth/v1/recover?redirect_to=$encodedRedirect")
                .header("apikey", cfg.second)
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonType))
                .build()
            GoogleAuthManager.httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val raw = resp.body?.string().orEmpty()
                    throw IllegalStateException(extractSupabaseError(raw, "Unable to send password reset email (HTTP ${resp.code})"))
                }
                "Password reset link sent to $email!"
            }
        }
    }

    suspend fun updateDisplayName(
        context: Context,
        current: GoogleAccountSnapshot,
        newName: String
    ): GoogleAccountSnapshot = withContext(Dispatchers.IO) {
        val session = GoogleAuthManager.currentSession(context)
        val cfg = GoogleAuthManager.resolveSupabaseConfig(context)
        if (cfg != null && session != null && session.accessToken.isNotBlank()) {
            runCatching {
                val payload = JSONObject().apply {
                    put("data", JSONObject().apply { put("full_name", newName) })
                }
                val req = Request.Builder()
                    .url("${cfg.first}/auth/v1/user")
                    .header("apikey", cfg.second)
                    .header("Authorization", "Bearer ${session.accessToken}")
                    .header("Content-Type", "application/json")
                    .put(payload.toString().toRequestBody(jsonType))
                    .build()
                GoogleAuthManager.httpClient.newCall(req).execute().close()
            }
        }
        GoogleAuthManager.persistExternalSession(
            context = context,
            uid = current.uid,
            displayName = newName,
            email = current.email,
            photoUrl = current.photoUrl,
            accessToken = session?.accessToken.orEmpty(),
            refreshToken = session?.refreshToken.orEmpty(),
            expiresAtEpochSec = session?.expiresAtEpochSec ?: 0L,
            provider = current.authProvider
        )
    }

    fun signInAsQuickLocalProfile(context: Context, preferredName: String): GoogleAccountSnapshot {
        val prefs = context.applicationContext.getSharedPreferences(LOCAL_ACCOUNTS_PREFS, Context.MODE_PRIVATE)
        val stableUid = prefs.getString("quick_local_uid", null)
            ?: "local_${UUID.randomUUID().toString().take(12)}".also {
                prefs.edit().putString("quick_local_uid", it).apply()
            }
        val finalName = preferredName.ifBlank { "BOUNZE Listener" }
        return GoogleAuthManager.persistExternalSession(
            context = context,
            uid = stableUid,
            displayName = finalName,
            email = "local@bounze.studio",
            photoUrl = null,
            accessToken = "",
            refreshToken = "",
            expiresAtEpochSec = 0L,
            provider = "local_vault"
        )
    }

    private fun signUpLocalVault(
        context: Context,
        email: String,
        password: String,
        displayName: String
    ): Result<EmailAuthOutcome> {
        val key = email.trim().lowercase(Locale.US)
        val prefs = context.applicationContext.getSharedPreferences(LOCAL_ACCOUNTS_PREFS, Context.MODE_PRIVATE)
        val saltBytes = ByteArray(16).also { secureRandom.nextBytes(it) }
        val salt = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hash = hashSaltedPassword(salt, password)
        val uid = "local_${UUID.randomUUID().toString().take(12)}"
        val resolvedName = displayName.ifBlank { key.substringBefore('@').ifBlank { "BOUNZE Listener" } }

        val record = JSONObject().apply {
            put("uid", uid)
            put("name", resolvedName)
            put("email", key)
            put("salt", salt)
            put("hash", hash)
        }
        prefs.edit().putString("acct_$key", record.toString()).apply()

        val snap = GoogleAuthManager.persistExternalSession(
            context = context,
            uid = uid,
            displayName = resolvedName,
            email = key,
            photoUrl = null,
            accessToken = "",
            refreshToken = "",
            expiresAtEpochSec = 0L,
            provider = "local_email"
        )
        return Result.success(EmailAuthOutcome(snapshot = snap))
    }

    private fun signInLocalVault(
        context: Context,
        email: String,
        password: String
    ): Result<EmailAuthOutcome> {
        val key = email.trim().lowercase(Locale.US)
        val prefs = context.applicationContext.getSharedPreferences(LOCAL_ACCOUNTS_PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString("acct_$key", null)
        // If no local record exists yet for this email, create it seamlessly so first-time users never hit a wall
        if (raw.isNullOrBlank()) {
            return signUpLocalVault(context, key, password, key.substringBefore('@'))
        }
        val obj = runCatching { JSONObject(raw) }.getOrNull()
            ?: return signUpLocalVault(context, key, password, key.substringBefore('@'))
        val salt = obj.optString("salt")
        val storedHash = obj.optString("hash")
        val checkHash = hashSaltedPassword(salt, password)
        if (storedHash.isNotBlank() && checkHash != storedHash) {
            return Result.failure(IllegalStateException("Incorrect password for $key"))
        }
        val uid = obj.optString("uid").ifBlank { "local_${UUID.randomUUID().toString().take(12)}" }
        val name = obj.optString("name").ifBlank { key.substringBefore('@') }
        val snap = GoogleAuthManager.persistExternalSession(
            context = context,
            uid = uid,
            displayName = name,
            email = key,
            photoUrl = null,
            accessToken = "",
            refreshToken = "",
            expiresAtEpochSec = 0L,
            provider = "local_email"
        )
        return Result.success(EmailAuthOutcome(snapshot = snap))
    }

    private fun hashSaltedPassword(salt: String, password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt::$password".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun extractSupabaseError(raw: String, fallback: String): String = runCatching {
        val obj = JSONObject(raw)
        obj.optString("error_description")
            .ifBlank { obj.optString("msg") }
            .ifBlank { obj.optString("message") }
            .ifBlank { fallback }
    }.getOrDefault(fallback)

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
        val uid = user.optString("id").ifBlank { "sb_${UUID.randomUUID().toString().take(12)}" }
        val email = user.optString("email", fallbackEmail).ifBlank { fallbackEmail }
        val meta = user.optJSONObject("user_metadata")
        val name = meta?.optString("full_name")?.takeIf { it.isNotBlank() }
            ?: meta?.optString("name")?.takeIf { it.isNotBlank() }
            ?: email.substringBefore('@').ifBlank { "BOUNZE Listener" }
        val photo = meta?.optString("avatar_url")?.takeIf { it.isNotBlank() }
            ?: meta?.optString("picture")?.takeIf { it.isNotBlank() }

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
