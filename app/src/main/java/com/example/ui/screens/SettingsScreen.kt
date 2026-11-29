package com.example.ui.screens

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
import com.example.ui.components.PopButton
import com.example.ui.components.PopCard
import com.example.ui.components.PopChip
import com.example.ui.components.PopDashedDivider
import com.example.ui.components.PopIconSquare
import com.example.ui.components.PopRibbonHeader
import com.example.ui.components.PopTag
import com.example.ui.components.PopTextField
import com.example.ui.theme.PopBlack
import com.example.ui.theme.PopCream
import com.example.ui.theme.PopCyan
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopWhite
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
    isDeletingAccount: Boolean = false,
    onSaveSettings: (UserSettings) -> Unit,
    onOpenBudget: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
    onUpgradeGuest: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val installedUpiApps = remember(context) { UpiIntentHelper.queryInstalledUpiApps(context) }

    var displayName by rememberSaveable(settings.displayName) { mutableStateOf(settings.displayName) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            shape = RectangleShape,
            containerColor = PopWhite,
            titleContentColor = PopBlack,
            textContentColor = PopBlack,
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
                        .border(2.dp, PopBlack, RectangleShape)
                        .background(PopPink, RectangleShape)
                        .testTag("confirm_delete_account_button")
                ) {
                    Text("DELETE FOREVER", color = PopBlack, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("CANCEL", color = PopBlack, fontWeight = FontWeight.Bold)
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
            PopCard(containerColor = PopWhite, contentPadding = PaddingValues(16.dp)) {
                Text("PROFILE", style = MaterialTheme.typography.labelLarge, color = PopBlack)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isGuest) "Guest Session (Local Device Storage)" else userEmail.orEmpty().ifBlank { "Account Linked" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = PopBlack.copy(alpha = 0.78f)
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
                            text = "Sync Account",
                            containerColor = PopLime,
                            onClick = onUpgradeGuest,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item(key = "appearance_currency_card") {
            PopCard(containerColor = PopWhite, contentPadding = PaddingValues(16.dp)) {
                Text("PREFERENCES & CURRENCY", style = MaterialTheme.typography.labelLarge, color = PopBlack)
                Spacer(modifier = Modifier.height(10.dp))
                Text("THEME MODE", style = MaterialTheme.typography.labelSmall, color = PopBlack.copy(alpha = 0.72f))
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ThemeMode.entries, key = { it.name }) { mode ->
                        PopChip(
                            label = mode.label,
                            selected = settings.themeModeEnum == mode,
                            selectedColor = PopYellow,
                            onClick = { onSaveSettings(settings.copy(themeMode = mode.name)) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                PopDashedDivider()
                Spacer(modifier = Modifier.height(12.dp))
                Text("DEFAULT CURRENCY", style = MaterialTheme.typography.labelSmall, color = PopBlack.copy(alpha = 0.72f))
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
            PopCard(containerColor = PopWhite, contentPadding = PaddingValues(16.dp)) {
                Text("PREFERRED UPI PAYMENT APP", style = MaterialTheme.typography.labelLarge, color = PopBlack)
                Spacer(modifier = Modifier.height(8.dp))
                if (installedUpiApps.isEmpty()) {
                    Text(
                        text = "No UPI apps detected on this device. Install Google Pay, PhonePe, or Paytm to pin a default.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PopBlack.copy(alpha = 0.76f)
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
                onClick = { CsvExporter.exportAndShare(context, subscriptions, payments) },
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
                accentColor = PopCream,
                title = "Terms of Service",
                subtitle = "Zero-custody disclaimer, reminders & account deletion",
                onClick = onOpenTerms,
                testTag = "settings_terms_row"
            )
        }

        item(key = "settings_sign_out") {
            PopButton(
                text = if (isGuest) "Exit Guest Session" else "Sign Out",
                leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                containerColor = PopWhite,
                enabled = !isDeletingAccount,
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
                    .background(PopBlack, RectangleShape)
                    .padding(10.dp)
            ) {
                Text(
                    text = "SUB0 v${BuildConfig.VERSION_NAME} · FIREBASE APP CHECK & CRASHLYTICS",
                    style = MaterialTheme.typography.labelSmall,
                    color = PopYellow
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
    PopCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        containerColor = PopWhite,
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
                Text(title, style = MaterialTheme.typography.titleMedium, color = PopBlack)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = PopBlack.copy(alpha = 0.76f)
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
