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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.ui.auth.GoogleSignInHelper
import com.example.ui.auth.OAuthProviderHelper
import com.example.ui.auth.OAuthProviderType
import com.example.ui.auth.OfficialAppleSignInButton
import com.example.ui.auth.OfficialGitHubSignInButton
import com.example.ui.auth.OfficialGoogleSignInButton
import com.example.ui.auth.OfficialMicrosoftSignInButton
import com.example.ui.auth.PhoneAuthHelper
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
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopWhite
import com.example.ui.theme.PopYellow
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay

private enum class AuthLoadingProvider {
    NONE, GOOGLE, APPLE, GITHUB, MICROSOFT, PHONE
}

@Composable
fun AuthScreen(
    onGoogleSignInSuccess: (uid: String) -> Unit,
    onContinueAsGuest: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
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

    var phoneInput by rememberSaveable { mutableStateOf("") }
    var otpInput by rememberSaveable { mutableStateOf("") }
    var verificationId by rememberSaveable { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendSecondsRemaining by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(resendSecondsRemaining) {
        if (resendSecondsRemaining > 0) {
            delay(1000L)
            resendSecondsRemaining -= 1
        }
    }

    LaunchedEffect(Unit) {
        OAuthProviderHelper.checkPendingOAuthResult(
            onAuthSuccess = { uid ->
                if (acceptedTerms) onGoogleSignInSuccess(uid)
            },
            onAuthError = { msg -> errorMessage = msg }
        )
        if (acceptedTerms) {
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
    val normalizedPhonePreview = remember(phoneInput) {
        PhoneAuthHelper.normalizePhoneNumber(phoneInput)
    }
    val showPhoneValidationWarning = phoneInput.isNotBlank() &&
        !PhoneAuthHelper.isValidE164(normalizedPhonePreview)

    fun ensureTermsAccepted(): Boolean {
        if (!acceptedTerms) {
            errorMessage = "Please accept SUB0's Terms of Service & Privacy Policy to continue."
            return false
        }
        return true
    }

    fun launchOAuth(providerType: OAuthProviderType, loadingFlag: AuthLoadingProvider) {
        if (!ensureTermsAccepted()) return
        errorMessage = null
        loadingProvider = loadingFlag
        OAuthProviderHelper.launchOAuthSignIn(
            context = context,
            providerType = providerType,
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

    DotGridBackground {
        Scaffold(
            containerColor = Color.Transparent
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.padding(end = 5.dp, bottom = 5.dp)) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .offset(x = 5.dp, y = 5.dp)
                                .background(PopBlack)
                        )
                        Image(
                            painter = painterResource(id = R.drawable.img_sub0_logo),
                            contentDescription = "SUB0 Logo",
                            modifier = Modifier
                                .size(54.dp)
                                .border(PopBorderWidth, PopBlack, RectangleShape),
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
                                color = PopBlack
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
                            color = PopBlack.copy(alpha = 0.78f)
                        )
                    }
                }

                PopDashedDivider()

                PopRibbonHeader(title = "SIGN IN TO SYNC")

                Text(
                    text = "Back up subscriptions, UPI logs, budget caps, and Gemini AI insights inside your private cloud vault.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PopBlack
                )

                PopCard(
                    containerColor = PopWhite,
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
                    containerColor = PopWhite,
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
                                checkedColor = PopBlack,
                                checkmarkColor = PopYellow,
                                uncheckedColor = PopBlack
                            ),
                            modifier = Modifier.testTag("terms_checkbox")
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "I accept SUB0's Terms of Service & Privacy Policy",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PopBlack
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
                            Text("PRIVACY POLICY", style = MaterialTheme.typography.labelMedium, color = PopBlack)
                        }
                        TextButton(
                            onClick = { activeLegalSheet = LegalDocumentType.TERMS_OF_SERVICE },
                            modifier = Modifier.testTag("auth_view_terms_button")
                        ) {
                            Text("TERMS OF SERVICE", style = MaterialTheme.typography.labelMedium, color = PopBlack)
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

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OfficialGoogleSignInButton(
                        isLoading = loadingProvider == AuthLoadingProvider.GOOGLE,
                        enabled = !anyLoading,
                        onClick = {
                            if (!ensureTermsAccepted()) return@OfficialGoogleSignInButton
                            errorMessage = null
                            loadingProvider = AuthLoadingProvider.GOOGLE
                            GoogleSignInHelper.launchInteractiveGoogleSignIn(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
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
                    )

                    OfficialAppleSignInButton(
                        isLoading = loadingProvider == AuthLoadingProvider.APPLE,
                        enabled = !anyLoading,
                        onClick = { launchOAuth(OAuthProviderType.APPLE, AuthLoadingProvider.APPLE) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OfficialGitHubSignInButton(
                            isLoading = loadingProvider == AuthLoadingProvider.GITHUB,
                            enabled = !anyLoading,
                            onClick = { launchOAuth(OAuthProviderType.GITHUB, AuthLoadingProvider.GITHUB) },
                            modifier = Modifier.weight(1f)
                        )
                        OfficialMicrosoftSignInButton(
                            isLoading = loadingProvider == AuthLoadingProvider.MICROSOFT,
                            enabled = !anyLoading,
                            onClick = { launchOAuth(OAuthProviderType.MICROSOFT, AuthLoadingProvider.MICROSOFT) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                AuthDivider(text = "OR CONTINUE WITH MOBILE OTP")

                PopCard(
                    containerColor = PopWhite,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PopIconSquare(
                                icon = Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                containerColor = PopLime,
                                size = 34.dp,
                                shadowOffset = 0.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "MOBILE NUMBER + OTP",
                                style = MaterialTheme.typography.labelLarge,
                                color = PopBlack
                            )
                        }

                        if (verificationId == null) {
                            PopTextField(
                                value = phoneInput,
                                onValueChange = { phoneInput = it },
                                label = "Mobile Number",
                                placeholder = "+91 98765 43210",
                                isError = showPhoneValidationWarning,
                                supportingText = if (showPhoneValidationWarning) {
                                    "Enter a valid 10-digit number or E.164 format (+country code)."
                                } else {
                                    "Enter 10-digit number or E.164 with country code"
                                },
                                enabled = !anyLoading,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                fieldTestTag = "phone_number_input"
                            )

                            PopButton(
                                text = "Send OTP",
                                leadingIcon = Icons.Rounded.Sms,
                                containerColor = PopLime,
                                isLoading = loadingProvider == AuthLoadingProvider.PHONE,
                                enabled = !anyLoading && phoneInput.isNotBlank() && !showPhoneValidationWarning,
                                onClick = {
                                    if (!ensureTermsAccepted()) return@PopButton
                                    errorMessage = null
                                    loadingProvider = AuthLoadingProvider.PHONE
                                    PhoneAuthHelper.startPhoneNumberVerification(
                                        context = context,
                                        rawPhoneNumber = phoneInput,
                                        onCodeSent = { verId, token ->
                                            loadingProvider = AuthLoadingProvider.NONE
                                            verificationId = verId
                                            resendToken = token
                                            resendSecondsRemaining = 60
                                        },
                                        onVerificationSuccess = { uid ->
                                            loadingProvider = AuthLoadingProvider.NONE
                                            onGoogleSignInSuccess(uid)
                                        },
                                        onVerificationFailed = { msg ->
                                            loadingProvider = AuthLoadingProvider.NONE
                                            errorMessage = msg
                                        }
                                    )
                                },
                                testTag = "send_otp_button"
                            )
                        } else {
                            Text(
                                text = "Enter the 6-digit OTP sent to $normalizedPhonePreview",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PopBlack
                            )

                            PopTextField(
                                value = otpInput,
                                onValueChange = { input ->
                                    otpInput = input.filter { it.isDigit() }.take(6)
                                },
                                label = "6-Digit OTP",
                                placeholder = "123456",
                                enabled = !anyLoading,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                fieldTestTag = "otp_code_input"
                            )

                            PopButton(
                                text = "Verify & Sign In",
                                containerColor = PopYellow,
                                isLoading = loadingProvider == AuthLoadingProvider.PHONE,
                                enabled = !anyLoading && otpInput.length == 6,
                                onClick = {
                                    val verId = verificationId ?: return@PopButton
                                    errorMessage = null
                                    loadingProvider = AuthLoadingProvider.PHONE
                                    PhoneAuthHelper.verifyOtpCode(
                                        context = context,
                                        verificationId = verId,
                                        code = otpInput,
                                        onVerificationSuccess = { uid ->
                                            loadingProvider = AuthLoadingProvider.NONE
                                            onGoogleSignInSuccess(uid)
                                        },
                                        onVerificationFailed = { msg ->
                                            loadingProvider = AuthLoadingProvider.NONE
                                            errorMessage = msg
                                        }
                                    )
                                },
                                testTag = "verify_otp_button"
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        verificationId = null
                                        otpInput = ""
                                        resendSecondsRemaining = 0
                                        errorMessage = null
                                    },
                                    enabled = !anyLoading
                                ) {
                                    Text("CHANGE NUMBER", style = MaterialTheme.typography.labelMedium, color = PopBlack)
                                }
                                TextButton(
                                    onClick = {
                                        errorMessage = null
                                        loadingProvider = AuthLoadingProvider.PHONE
                                        PhoneAuthHelper.startPhoneNumberVerification(
                                            context = context,
                                            rawPhoneNumber = phoneInput,
                                            resendToken = resendToken,
                                            onCodeSent = { verId, token ->
                                                loadingProvider = AuthLoadingProvider.NONE
                                                verificationId = verId
                                                resendToken = token
                                                resendSecondsRemaining = 60
                                            },
                                            onVerificationSuccess = { uid ->
                                                loadingProvider = AuthLoadingProvider.NONE
                                                onGoogleSignInSuccess(uid)
                                            },
                                            onVerificationFailed = { msg ->
                                                loadingProvider = AuthLoadingProvider.NONE
                                                errorMessage = msg
                                            }
                                        )
                                    },
                                    enabled = !anyLoading && resendSecondsRemaining == 0,
                                    modifier = Modifier.testTag("resend_otp_button")
                                ) {
                                    Text(
                                        if (resendSecondsRemaining > 0) {
                                            "RESEND IN ${resendSecondsRemaining}S"
                                        } else {
                                            "RESEND OTP"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PopBlack
                                    )
                                }
                            }
                        }
                    }
                }

                AuthDivider(text = "OR")

                PopButton(
                    text = "Continue as Guest (Local)",
                    leadingIcon = Icons.Rounded.PersonOutline,
                    containerColor = PopWhite,
                    enabled = !anyLoading,
                    onClick = {
                        if (!ensureTermsAccepted()) return@PopButton
                        onContinueAsGuest()
                    },
                    testTag = "guest_continue_button"
                )

                Text(
                    text = "YOU CAN UPGRADE A GUEST SESSION TO CLOUD SYNC ANYTIME IN SETTINGS.",
                    style = MaterialTheme.typography.labelSmall,
                    color = PopBlack.copy(alpha = 0.72f)
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun AuthDivider(text: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PopDashedDivider()
        PopTag(
            text = text,
            containerColor = PopBlack,
            contentColor = PopYellow
        )
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    text: String
) {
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
            color = PopBlack
        )
    }
}
