package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.domain.model.CurrencyCode
import com.example.domain.model.Payment
import com.example.domain.model.Subscription
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserSettings
import com.example.ui.auth.OAuthProviderType
import com.example.ui.components.PopButton
import com.example.ui.components.PopCard
import com.example.ui.components.PopChip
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
import com.example.util.CsvExporter
import com.example.util.UpiIntentHelper

@Composable
fun SettingsScreen(
    settings: UserSettings,
    subscriptions: List<Subscription>,
    payments: List<Payment>,
    isGuest: Boolean,
    userEmail: String?,
    linkedProviderIds: List<String> = emptyList(),
    isLinkingProvider: Boolean = false,
    isSigningOut: Boolean = false,
    isDeletingAccount: Boolean = false,
    onSaveSettings: (UserSettings) -> Unit,
    onOpenBudget: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
    onUpgradeGuest: () -> Unit,
    onOpenAllSignInOptions: () -> Unit = onUpgradeGuest,
    onLinkGoogle: () -> Unit = {},
    onLinkOAuthProvider: (OAuthProviderType) -> Unit = {},
    onSendEmailLink: (email: String, onSent: () -> Unit, onError: (String) -> Unit) -> Unit = { _, _, _ -> },
    onCompleteEmailLink: (email: String, link: String, isReauth: Boolean, onDone: () -> Unit, onError: (String) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onUnlinkProvider: (String) -> Unit = {},
    onSwitchGoogleAccount: () -> Unit = {},
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val installedUpiApps = remember(context) { UpiIntentHelper.queryInstalledUpiApps(context) }

    var displayName by rememberSaveable(settings.displayName) { mutableStateOf(settings.displayName) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showEmailLinkDialog by rememberSaveable { mutableStateOf(false) }
    var emailLinkDialogIsReauth by rememberSaveable { mutableStateOf(false) }
    var dialogEmailInput by rememberSaveable { mutableStateOf("") }
    var dialogLinkInput by rememberSaveable { mutableStateOf("") }
    var dialogLinkSent by rememberSaveable { mutableStateOf(false) }
    var dialogError by rememberSaveable { mutableStateOf<String?>(null) }
    var dialogBusy by rememberSaveable { mutableStateOf(false) }

    val popColors = PopTheme.colors

    if (showEmailLinkDialog) {
        AlertDialog(
            onDismissRequest = { if (!dialogBusy) showEmailLinkDialog = false },
            shape = RectangleShape,
            containerColor = popColors.surface,
            titleContentColor = popColors.ink,
            textContentColor = popColors.ink,
            title = {
                Text(
                    text = if (emailLinkDialogIsReauth) "RE-AUTHENTICATE EMAIL" else "LINK EMAIL SIGN-IN",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (emailLinkDialogIsReauth) {
                            "Send and verify a fresh email link to confirm your identity."
                        } else {
                            "Send a passwordless sign-in link and open or paste it below to link Email to your vault."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (dialogError != null) {
                        Text(
                            text = dialogError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = popColors.errorText
                        )
                    }
                    PopTextField(
                        value = dialogEmailInput,
                        onValueChange = { dialogEmailInput = it },
                        label = "Email Address",
                        placeholder = "you@example.com",
                        enabled = !dialogBusy,
                        fieldTestTag = "settings_email_link_address_input"
                    )
                    PopButton(
                        text = if (dialogLinkSent) "Resend Email Link" else "Send Email Link",
                        containerColor = PopCyan,
                        isLoading = dialogBusy && dialogLinkInput.isBlank(),
                        enabled = !dialogBusy && dialogEmailInput.isNotBlank(),
                        onClick = {
                            dialogError = null
                            dialogBusy = true
                            onSendEmailLink(
                                dialogEmailInput,
                                {
                                    dialogBusy = false
                                    dialogLinkSent = true
                                },
                                { err ->
                                    dialogBusy = false
                                    dialogError = err
                                }
                            )
                        },
                        testTag = "settings_send_email_link_button"
                    )
                    if (dialogLinkSent || dialogLinkInput.isNotBlank()) {
                        PopTextField(
                            value = dialogLinkInput,
                            onValueChange = { dialogLinkInput = it },
                            label = "Email Sign-In Link URL",
                            placeholder = "https://.../auth/action?oobCode=...",
                            enabled = !dialogBusy,
                            fieldTestTag = "settings_email_link_url_input"
                        )
                    }
                }
            },
            confirmButton = {
                if (dialogLinkSent || dialogLinkInput.isNotBlank()) {
                    TextButton(
                        enabled = !dialogBusy && dialogLinkInput.isNotBlank(),
                        onClick = {
                            dialogError = null
                            dialogBusy = true
                            onCompleteEmailLink(
                                dialogEmailInput,
                                dialogLinkInput,
                                emailLinkDialogIsReauth,
                                {
                                    dialogBusy = false
                                    showEmailLinkDialog = false
                                    dialogLinkInput = ""
                                },
                                { err ->
                                    dialogBusy = false
                                    dialogError = err
                                }
                            )
                        },
                        modifier = Modifier
                            .border(2.dp, popColors.border, RectangleShape)
                            .background(PopLime, RectangleShape)
                            .testTag("settings_confirm_email_link_button")
                    ) {
                        Text(
                            if (emailLinkDialogIsReauth) "VERIFY" else "LINK EMAIL",
                            color = PopBlack,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !dialogBusy,
                    onClick = { showEmailLinkDialog = false }
                ) {
                    Text("CLOSE", color = popColors.ink, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            shape = RectangleShape,
            containerColor = popColors.surface,
            titleContentColor = popColors.ink,
            textContentColor = popColors.ink,
            title = {
                Text(
                    text = "DELETE ACCOUNT & DATA?",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Text(
                    text = "This permanently deletes all subscriptions, payments, and preferences stored in SUB0.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    modifier = Modifier
                        .border(2.dp, popColors.border, RectangleShape)
                        .background(PopPink, RectangleShape)
                        .testTag("confirm_delete_account_button")
                ) {
                    Text("DELETE FOREVER", color = PopBlack, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("CANCEL", color = popColors.ink, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "settings_ribbon") {
            PopRibbonHeader(
                title = "SETTINGS & VAULT",
                trailing = {
                    PopTag(
                        text = if (isGuest) "GUEST" else "SYNCED",
                        containerColor = if (isGuest) PopOrange else PopLime,
                        contentColor = PopBlack
                    )
                }
            )
        }

        item(key = "profile_card") {
            PopCard(containerColor = popColors.surface, contentPadding = PaddingValues(16.dp)) {
                Text("PROFILE", style = MaterialTheme.typography.labelLarge, color = popColors.ink)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isGuest) "Guest Session (Local Device Storage)" else userEmail.orEmpty().ifBlank { "Account Linked" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = popColors.inkMuted
                )
                Spacer(modifier = Modifier.height(12.dp))
                PopTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(80) },
                    label = "Display Name",
                    placeholder = "Your name"
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PopButton(
                        text = "Save Profile",
                        containerColor = PopYellow,
                        onClick = { onSaveSettings(settings.copy(displayName = displayName.trim().take(80))) },
                        modifier = Modifier.weight(1f),
                        testTag = "save_profile_button"
                    )
                    if (isGuest) {
                        PopButton(
                            text = "Sync Google",
                            containerColor = PopLime,
                            onClick = onUpgradeGuest,
                            modifier = Modifier.weight(1f),
                            testTag = "settings_sync_google_button"
                        )
                    }
                }
                if (isGuest) {
                    Spacer(modifier = Modifier.height(10.dp))
                    PopButton(
                        text = "All Real-Time Sign-In Options",
                        containerColor = PopCyan,
                        onClick = onOpenAllSignInOptions,
                        testTag = "settings_all_signin_options_button"
                    )
                } else {
                    Spacer(modifier = Modifier.height(14.dp))
                    PopDashedDivider()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "CONNECTED SIGN-IN METHODS",
                        style = MaterialTheme.typography.labelSmall,
                        color = popColors.inkMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val activeDistinctCount = remember(linkedProviderIds) {
                        linkedProviderIds.filter { it != "firebase" }.distinct().size
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "link_google") {
                            val linked = "google.com" in linkedProviderIds
                            PopChip(
                                label = if (linked) "Google ✓" else "+ Link Google",
                                selected = linked,
                                selectedColor = PopLime,
                                onClick = {
                                    if (!isLinkingProvider) {
                                        if (linked && activeDistinctCount > 1) {
                                            onUnlinkProvider("google.com")
                                        } else if (!linked) {
                                            onLinkGoogle()
                                        }
                                    }
                                }
                            )
                        }
                        item(key = "status_email") {
                            val linked = ("password" in linkedProviderIds) || ("emailLink" in linkedProviderIds)
                            PopChip(
                                label = if (linked) "Email ✓" else "+ Link Email",
                                selected = linked,
                                selectedColor = PopCyan,
                                onClick = {
                                    if (!isLinkingProvider) {
                                        if (linked && activeDistinctCount > 1) {
                                            val id = if ("emailLink" in linkedProviderIds) "emailLink" else "password"
                                            onUnlinkProvider(id)
                                        } else if (!linked) {
                                            emailLinkDialogIsReauth = false
                                            dialogError = null
                                            dialogLinkSent = false
                                            dialogLinkInput = ""
                                            showEmailLinkDialog = true
                                        } else {
                                            emailLinkDialogIsReauth = true
                                            dialogError = null
                                            dialogLinkSent = false
                                            dialogLinkInput = ""
                                            showEmailLinkDialog = true
                                        }
                                    }
                                }
                            )
                        }
                        item(key = "switch_google_account") {
                            PopChip(
                                label = "Switch Google",
                                selected = false,
                                selectedColor = PopYellow,
                                onClick = {
                                    if (!isSigningOut && !isDeletingAccount) {
                                        onSwitchGoogleAccount()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        item(key = "appearance_currency_card") {
            PopCard(containerColor = popColors.surface, contentPadding = PaddingValues(16.dp)) {
                Text("PREFERENCES & CURRENCY", style = MaterialTheme.typography.labelLarge, color = popColors.ink)
                Spacer(modifier = Modifier.height(10.dp))
                Text("THEME MODE", style = MaterialTheme.typography.labelSmall, color = popColors.inkMuted)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ThemeMode.entries, key = { it.name }) { mode ->
                        PopChip(
                            label = mode.label,
                            selected = settings.themeModeEnum == mode,
                            selectedColor = PopYellow,
                            onClick = { onSaveSettings(settings.copy(themeMode = mode.name)) },
                            modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                PopDashedDivider()
                Spacer(modifier = Modifier.height(12.dp))
                Text("DEFAULT CURRENCY", style = MaterialTheme.typography.labelSmall, color = popColors.inkMuted)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CurrencyCode.entries, key = { it.name }) { cur ->
                        PopChip(
                            label = cur.label,
                            selected = settings.currencyEnum == cur,
                            selectedColor = PopCyan,
                            onClick = { onSaveSettings(settings.copy(currency = cur.name)) }
                        )
                    }
                }
            }
        }

        item(key = "upi_app_card") {
            PopCard(containerColor = popColors.surface, contentPadding = PaddingValues(16.dp)) {
                Text("PREFERRED UPI PAYMENT APP", style = MaterialTheme.typography.labelLarge, color = popColors.ink)
                Spacer(modifier = Modifier.height(8.dp))
                if (installedUpiApps.isEmpty()) {
                    Text(
                        text = "No UPI apps detected on this device. Install Google Pay, PhonePe, or Paytm to pin a default.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = popColors.inkMuted
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "upi_ask_every_time") {
                            PopChip(
                                label = "Ask Every Time",
                                selected = settings.preferredPayAppPackage.isBlank(),
                                selectedColor = PopLime,
                                onClick = {
                                    onSaveSettings(
                                        settings.copy(
                                            preferredPayAppPackage = "",
                                            preferredPayAppName = ""
                                        )
                                    )
                                }
                            )
                        }
                        items(installedUpiApps, key = { it.packageName }) { app ->
                            PopChip(
                                label = app.appName,
                                selected = settings.preferredPayAppPackage == app.packageName,
                                selectedColor = PopLime,
                                onClick = {
                                    onSaveSettings(
                                        settings.copy(
                                            preferredPayAppPackage = app.packageName,
                                            preferredPayAppName = app.appName
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        item(key = "settings_budget") {
            SettingsActionCard(
                icon = Icons.Rounded.Savings,
                accentColor = PopYellow,
                title = "Monthly Budget Cap",
                subtitle = "Current cap: ${settings.currencyEnum.symbol}${settings.monthlyBudget.toLong()}",
                onClick = onOpenBudget,
                testTag = "settings_budget_row"
            )
        }

        item(key = "settings_notifications") {
            SettingsActionCard(
                icon = Icons.Rounded.Notifications,
                accentColor = PopCyan,
                title = "Smart Renewal Reminders",
                subtitle = "${settings.reminderDays} day(s) before · Quiet hours ${if (settings.quietHoursEnabled) "On" else "Off"}",
                onClick = onOpenNotifications,
                testTag = "settings_notifications_row"
            )
        }

        item(key = "settings_export") {
            SettingsActionCard(
                icon = Icons.Rounded.Download,
                accentColor = PopLime,
                title = "Export Data as CSV",
                subtitle = "Share ${subscriptions.size} subscriptions & ${payments.size} payments",
                onClick = {
                    val exported = CsvExporter.exportAndShare(context, subscriptions, payments)
                    if (!exported) {
                        Toast.makeText(
                            context,
                            "Unable to export CSV. Please check share apps and try again.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                testTag = "settings_export_csv_row"
            )
        }

        item(key = "settings_privacy") {
            SettingsActionCard(
                icon = Icons.Rounded.PrivacyTip,
                accentColor = PopOrange,
                title = "Privacy Policy",
                subtitle = "How SUB0 protects your vault, AI prompts & UPI links",
                onClick = onOpenPrivacyPolicy,
                testTag = "settings_privacy_policy_row"
            )
        }

        item(key = "settings_terms") {
            SettingsActionCard(
                icon = Icons.Rounded.Description,
                accentColor = popColors.surfaceMuted,
                title = "Terms of Service",
                subtitle = "Zero-custody disclaimer, reminders & account deletion",
                onClick = onOpenTerms,
                testTag = "settings_terms_row"
            )
        }

        item(key = "settings_sign_out") {
            PopButton(
                text = when {
                    isSigningOut && isGuest -> "Exiting Guest Session..."
                    isSigningOut -> "Signing Out..."
                    isGuest -> "Exit Guest Session"
                    else -> "Sign Out"
                },
                leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                containerColor = popColors.surface,
                contentColor = popColors.ink,
                enabled = !isDeletingAccount && !isSigningOut,
                isLoading = isSigningOut,
                onClick = onSignOut,
                testTag = "settings_logout_button"
            )
        }

        item(key = "settings_delete_account") {
            PopButton(
                text = if (isDeletingAccount) "Deleting Account & Data..." else "Delete Account & Data",
                leadingIcon = Icons.Rounded.DeleteForever,
                containerColor = PopPink,
                enabled = !isDeletingAccount,
                isLoading = isDeletingAccount,
                onClick = { showDeleteConfirm = true },
                testTag = "settings_delete_account_button"
            )
        }

        item(key = "settings_footer") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(popColors.ribbonBg, RectangleShape)
                    .border(2.dp, popColors.ribbonBorder, RectangleShape)
                    .padding(10.dp)
            ) {
                Text(
                    text = "SUB0 v${BuildConfig.VERSION_NAME} · FIREBASE APP CHECK & CRASHLYTICS",
                    style = MaterialTheme.typography.labelSmall,
                    color = popColors.ribbonText
                )
            }
        }
    }
}

@Composable
private fun SettingsActionCard(
    icon: ImageVector,
    accentColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val popColors = PopTheme.colors
    PopCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        containerColor = popColors.surface,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PopIconSquare(
                icon = icon,
                contentDescription = title,
                containerColor = accentColor,
                size = 42.dp,
                shadowOffset = 0.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = popColors.ink)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = popColors.inkMuted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            PopIconSquare(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                containerColor = PopYellow,
                size = 32.dp,
                shadowOffset = 0.dp
            )
        }
    }
}
