package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.Sub0Application
import com.example.domain.model.ThemeMode
import com.example.ui.auth.EmailLinkAuthHelper
import com.example.ui.auth.GoogleSignInHelper
import com.example.ui.auth.OfficialGoogleSignInButton
import com.example.ui.components.DotGridBackground
import com.example.ui.components.PopBorderWidth
import com.example.ui.components.PopButton
import com.example.ui.components.PopCard
import com.example.ui.components.PopDashedDivider
import com.example.ui.components.PopIconSquare
import com.example.ui.components.PopRibbonHeader
import com.example.ui.components.PopTag
import com.example.ui.components.PopTextField
import com.example.ui.theme.PopBlack
import com.example.ui.theme.PopCyan
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopTheme
import com.example.ui.theme.PopYellow
import com.example.util.FirebaseGuard
import kotlinx.coroutines.launch

private enum class AuthLoadingProvider {
    NONE, GOOGLE, EMAIL_LINK
}

@Composable
fun AuthScreen(
    onGoogleSignInSuccess: (uid: String) -> Unit,
    allowAutoSignIn: Boolean = true,
    autoOpenAccountPicker: Boolean = false,
    onAutoOpenAccountPickerConsumed: () -> Unit = {},
    pendingEmailSignInLink: String? = null,
    onConsumePendingEmailLink: () -> Unit = {}
) {
    val context = LocalContext.current
    val app = context.applicationContext as Sub0Application
    val prefsStore = app.container.localPrefsStore
    val scope = rememberCoroutineScope()
    val isFirebaseReady = remember { FirebaseGuard.isAvailable(context) }
    val credentialManager = remember { CredentialManager.create(context) }

    var loadingProvider by remember { mutableStateOf(AuthLoadingProvider.NONE) }
    var acceptedTerms by rememberSaveable { mutableStateOf(true) }
    var activeLegalSheet by rememberSaveable { mutableStateOf<LegalDocumentType?>(null) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    activeLegalSheet?.let { docType ->
        LegalDocumentSheet(
            initialDocumentType = docType,
            onDismiss = { activeLegalSheet = null }
        )
    }

    var emailLinkAddress by rememberSaveable { mutableStateOf("") }
    var emailLinkSentTo by rememberSaveable { mutableStateOf<String?>(null) }
    var emailLinkUrlInput by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(pendingEmailSignInLink) {
        val incomingLink = pendingEmailSignInLink ?: return@LaunchedEffect
        emailLinkUrlInput = incomingLink
        val savedEmail = prefsStore.getPendingSignInEmailSnapshot()
        if (!savedEmail.isNullOrBlank() && emailLinkAddress.isBlank()) {
            emailLinkAddress = savedEmail
        }
        if (acceptedTerms && !savedEmail.isNullOrBlank()) {
            loadingProvider = AuthLoadingProvider.EMAIL_LINK
            EmailLinkAuthHelper.completeSignInWithLink(
                context = context,
                rawEmail = savedEmail,
                rawLink = incomingLink,
                onAuthSuccess = { uid ->
                    loadingProvider = AuthLoadingProvider.NONE
                    onConsumePendingEmailLink()
                    onGoogleSignInSuccess(uid)
                },
                onError = { msg ->
                    loadingProvider = AuthLoadingProvider.NONE
                    errorMessage = msg
                    onConsumePendingEmailLink()
                }
            )
        } else {
            onConsumePendingEmailLink()
        }
    }

    fun launchGoogleSignIn(clearSession: Boolean) {
        if (!acceptedTerms) {
            errorMessage = "Please accept SUB0's Terms of Service & Privacy Policy to continue."
            return
        }
        errorMessage = null
        loadingProvider = AuthLoadingProvider.GOOGLE
        GoogleSignInHelper.launchInteractiveGoogleSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            clearCredentialSession = clearSession,
            onAuthSuccess = { uid ->
                loadingProvider = AuthLoadingProvider.NONE
                onGoogleSignInSuccess(uid)
            },
            onAuthError = { msg ->
                loadingProvider = AuthLoadingProvider.NONE
                errorMessage = msg
            },
            onAuthCancelled = {
                loadingProvider = AuthLoadingProvider.NONE
            }
        )
    }

    LaunchedEffect(Unit) {
        val savedEmail = prefsStore.getPendingSignInEmailSnapshot()
        if (!savedEmail.isNullOrBlank() && emailLinkAddress.isBlank()) {
            emailLinkAddress = savedEmail
            emailLinkSentTo = savedEmail
        }
        if (isFirebaseReady && autoOpenAccountPicker && acceptedTerms) {
            onAutoOpenAccountPickerConsumed()
            launchGoogleSignIn(clearSession = true)
        } else if (isFirebaseReady && allowAutoSignIn && acceptedTerms) {
            GoogleSignInHelper.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { uid -> onGoogleSignInSuccess(uid) },
                onUnauthenticated = { /* Stay on AuthScreen */ }
            )
        }
    }

    val anyLoading = loadingProvider != AuthLoadingProvider.NONE

    fun ensureTermsAccepted(): Boolean {
        if (!acceptedTerms) {
            errorMessage = "Please accept SUB0's Terms of Service & Privacy Policy to continue."
            return false
        }
        return true
    }

    val popColors = PopTheme.colors
    DotGridBackground {
        Scaffold(
            containerColor = Color.Transparent
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(modifier = Modifier.padding(end = 5.dp, bottom = 5.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .offset(x = 5.dp, y = 5.dp)
                                    .background(popColors.shadow)
                            )
                            Image(
                                painter = painterResource(id = R.drawable.img_sub0_logo),
                                contentDescription = "SUB0 Logo",
                                modifier = Modifier
                                    .size(54.dp)
                                    .border(PopBorderWidth, popColors.border, RectangleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "SUB0",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = popColors.ink
                                )
                                PopTag(
                                    text = "VAULT",
                                    containerColor = PopOrange,
                                    contentColor = PopBlack
                                )
                            }
                            Text(
                                text = "ALL YOUR SUBSCRIPTIONS. ONE CONTROL.",
                                style = MaterialTheme.typography.labelSmall,
                                color = popColors.inkMuted
                            )
                        }
                    }
                    PopIconSquare(
                        icon = if (popColors.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (popColors.isDark) "Switch to Light Theme" else "Switch to Dark Theme",
                        containerColor = popColors.surface,
                        iconTint = popColors.ink,
                        size = 44.dp,
                        onClick = {
                            val next = if (popColors.isDark) ThemeMode.LIGHT else ThemeMode.DARK
                            scope.launch { prefsStore.setAppThemeMode(next) }
                        },
                        modifier = Modifier.testTag("auth_theme_toggle_button")
                    )
                }

                PopDashedDivider()

                PopRibbonHeader(title = "SIGN IN TO SYNC")

                Text(
                    text = "Sign in with Google or Email to sync subscriptions, UPI logs, and Gemini AI insights.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = popColors.ink
                )

                PopCard(
                    containerColor = popColors.surface,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AuthFeatureRow(
                            icon = Icons.Rounded.Shield,
                            text = "Zero-custody UPI redirects — SUB0 never touches bank passwords or funds."
                        )
                        AuthFeatureRow(
                            icon = Icons.Rounded.Lock,
                            text = "Private per-user Firestore vault with offline cache & persistent session."
                        )
                    }
                }

                PopCard(
                    containerColor = popColors.surface,
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = acceptedTerms,
                            onCheckedChange = {
                                acceptedTerms = it
                                if (it) errorMessage = null
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = popColors.ink,
                                checkmarkColor = popColors.canvas,
                                uncheckedColor = popColors.ink
                            ),
                            modifier = Modifier.testTag("terms_checkbox")
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "I accept SUB0's Terms of Service & Privacy Policy",
                            style = MaterialTheme.typography.bodyMedium,
                            color = popColors.ink
                        )
                    }
                    Row(
                        modifier = Modifier.padding(start = 44.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = { activeLegalSheet = LegalDocumentType.PRIVACY_POLICY },
                            modifier = Modifier.testTag("auth_view_privacy_button")
                        ) {
                            Text("PRIVACY POLICY", style = MaterialTheme.typography.labelMedium, color = popColors.ink)
                        }
                        TextButton(
                            onClick = { activeLegalSheet = LegalDocumentType.TERMS_OF_SERVICE },
                            modifier = Modifier.testTag("auth_view_terms_button")
                        ) {
                            Text("TERMS OF SERVICE", style = MaterialTheme.typography.labelMedium, color = popColors.ink)
                        }
                    }
                }

                if (errorMessage != null) {
                    PopCard(
                        containerColor = PopPink,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_error_banner")
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PopBlack
                        )
                    }
                }

                if (!isFirebaseReady) {
                    PopCard(
                        containerColor = PopYellow,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_offline_vault_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "LOCAL OFFLINE MODE",
                                style = MaterialTheme.typography.labelLarge,
                                color = PopBlack
                            )
                            Text(
                                text = "Firebase cloud config (google-services.json) is not included in this build. You can still track subscriptions, UPI logs, budgets, and alerts locally on your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = PopBlack
                            )
                            PopButton(
                                text = "Continue in Offline Vault",
                                containerColor = PopLime,
                                enabled = !anyLoading,
                                onClick = {
                                    if (!ensureTermsAccepted()) return@PopButton
                                    scope.launch { prefsStore.setGuestMode(true) }
                                },
                                testTag = "continue_offline_vault_button"
                            )
                        }
                    }
                }

                // 1. Google Sign-In
                OfficialGoogleSignInButton(
                    isLoading = loadingProvider == AuthLoadingProvider.GOOGLE,
                    enabled = !anyLoading && isFirebaseReady,
                    onClick = {
                        launchGoogleSignIn(clearSession = !allowAutoSignIn)
                    }
                )

                AuthDivider(text = "OR SIGN IN WITH EMAIL")

                // 2. Email Sign-In (Passwordless Email Link)
                val emailFormatValid = emailLinkAddress.isBlank() ||
                    EmailLinkAuthHelper.isValidEmail(emailLinkAddress)
                val linkFormatValid = emailLinkUrlInput.isBlank() ||
                    EmailLinkAuthHelper.isPlausibleAuthLink(emailLinkUrlInput)

                PopCard(
                    containerColor = popColors.surface,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PopIconSquare(
                                icon = Icons.Rounded.Email,
                                contentDescription = null,
                                containerColor = PopCyan,
                                size = 34.dp,
                                shadowOffset = 0.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "EMAIL SIGN-IN",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = popColors.ink
                                )
                                Text(
                                    text = "PASSWORDLESS MAGIC LINK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = popColors.inkMuted
                                )
                            }
                        }

                        PopTextField(
                            value = emailLinkAddress,
                            onValueChange = { emailLinkAddress = it },
                            label = "Email Address",
                            placeholder = "you@example.com",
                            isError = !emailFormatValid,
                            supportingText = if (!emailFormatValid) {
                                "Enter a valid email address."
                            } else {
                                "We'll send a one-time sign-in link to your inbox"
                            },
                            enabled = !anyLoading,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            fieldTestTag = "email_link_address_input"
                        )

                        PopButton(
                            text = if (emailLinkSentTo == null) "Send Email Sign-In Link" else "Resend Sign-In Link",
                            leadingIcon = Icons.Rounded.MarkEmailRead,
                            containerColor = PopCyan,
                            isLoading = loadingProvider == AuthLoadingProvider.EMAIL_LINK && emailLinkUrlInput.isBlank(),
                            enabled = !anyLoading && isFirebaseReady && EmailLinkAuthHelper.isValidEmail(emailLinkAddress),
                            onClick = {
                                if (!ensureTermsAccepted()) return@PopButton
                                errorMessage = null
                                loadingProvider = AuthLoadingProvider.EMAIL_LINK
                                EmailLinkAuthHelper.sendSignInLink(
                                    context = context,
                                    rawEmail = emailLinkAddress,
                                    onLinkSent = { normalizedEmail ->
                                        loadingProvider = AuthLoadingProvider.NONE
                                        emailLinkSentTo = normalizedEmail
                                        scope.launch { prefsStore.setPendingSignInEmail(normalizedEmail) }
                                    },
                                    onError = { msg ->
                                        loadingProvider = AuthLoadingProvider.NONE
                                        errorMessage = msg
                                    }
                                )
                            },
                            testTag = "send_email_link_button"
                        )

                        if (emailLinkSentTo != null || emailLinkUrlInput.isNotBlank()) {
                            if (emailLinkSentTo != null) {
                                Text(
                                    text = "Link sent to $emailLinkSentTo. Open it on this device or paste the link URL below:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = popColors.ink
                                )
                            }

                            PopTextField(
                                value = emailLinkUrlInput,
                                onValueChange = { emailLinkUrlInput = it },
                                label = "Sign-In Link URL",
                                placeholder = "https://.../auth/action?oobCode=...",
                                isError = !linkFormatValid,
                                supportingText = if (!linkFormatValid) {
                                    "Paste the full https:// sign-in URL containing oobCode."
                                } else {
                                    null
                                },
                                enabled = !anyLoading,
                                fieldTestTag = "email_link_url_input"
                            )

                            PopButton(
                                text = "Verify Email Link & Sign In",
                                leadingIcon = Icons.Rounded.MarkEmailRead,
                                containerColor = PopLime,
                                isLoading = loadingProvider == AuthLoadingProvider.EMAIL_LINK && emailLinkUrlInput.isNotBlank(),
                                enabled = !anyLoading &&
                                    EmailLinkAuthHelper.isValidEmail(emailLinkAddress) &&
                                    EmailLinkAuthHelper.isPlausibleAuthLink(emailLinkUrlInput),
                                onClick = {
                                    if (!ensureTermsAccepted()) return@PopButton
                                    errorMessage = null
                                    loadingProvider = AuthLoadingProvider.EMAIL_LINK
                                    EmailLinkAuthHelper.completeSignInWithLink(
                                        context = context,
                                        rawEmail = emailLinkAddress,
                                        rawLink = emailLinkUrlInput,
                                        onAuthSuccess = { uid ->
                                            loadingProvider = AuthLoadingProvider.NONE
                                            emailLinkUrlInput = ""
                                            onGoogleSignInSuccess(uid)
                                        },
                                        onError = { msg ->
                                            loadingProvider = AuthLoadingProvider.NONE
                                            errorMessage = msg
                                        }
                                    )
                                },
                                testTag = "complete_email_link_button"
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun AuthDivider(text: String) {
    val popColors = PopTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PopDashedDivider()
        PopTag(
            text = text,
            containerColor = popColors.ribbonBg,
            contentColor = popColors.ribbonText
        )
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    text: String
) {
    val popColors = PopTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        PopIconSquare(
            icon = icon,
            contentDescription = null,
            containerColor = PopYellow,
            size = 32.dp,
            shadowOffset = 0.dp
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = popColors.ink
        )
    }
}
