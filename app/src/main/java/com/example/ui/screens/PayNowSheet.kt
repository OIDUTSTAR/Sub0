package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.repository.OfficialBrandCatalog
import com.example.domain.model.UserSettings
import com.example.ui.components.PopBorderWidth
import com.example.ui.components.PopButton
import com.example.ui.components.PopCard
import com.example.ui.components.PopDashedDivider
import com.example.ui.components.PopIconSquare
import com.example.ui.components.PopRibbonHeader
import com.example.ui.components.PopTag
import com.example.ui.components.ServiceAvatar
import com.example.ui.theme.PopBlack
import com.example.ui.theme.PopCyan
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopTheme
import com.example.ui.theme.PopWhite
import com.example.ui.theme.PopYellow
import com.example.ui.viewmodel.PayNowSessionState
import com.example.util.DateAndCurrencyUtils
import com.example.util.UpiIntentHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayNowSheet(
    state: PayNowSessionState,
    settings: UserSettings,
    onLaunchedApp: (appName: String) -> Unit,
    onSaveDefaultApp: (packageName: String, appName: String) -> Unit,
    onConfirmPaid: () -> Unit,
    onDismiss: () -> Unit
) {
    val subscription = state.subscription ?: return
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val installedUpiApps = remember(context) { UpiIntentHelper.queryInstalledUpiApps(context) }
    var saveAsDefault by rememberSaveable { mutableStateOf(false) }
    var launchError by rememberSaveable { mutableStateOf<String?>(null) }

    val (upiReady, upiReason) = remember(subscription) {
        UpiIntentHelper.canLaunchUpiPayment(subscription)
    }

    val fallbackBillingUrl = remember(subscription) {
        val catalogMatch = OfficialBrandCatalog.findBySubscription(subscription)
        subscription.paymentUrl.ifBlank {
            catalogMatch?.paymentUrl.orEmpty().ifBlank {
                subscription.cancelUrl.ifBlank {
                    catalogMatch?.cancelUrl.orEmpty().ifBlank {
                        if (subscription.domain.isNotBlank()) "https://${subscription.domain}" else ""
                    }
                }
            }
        }
    }

    val popColors = PopTheme.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RectangleShape,
        containerColor = popColors.canvas,
        dragHandle = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(PopBorderWidth)
                        .background(popColors.border)
                )
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .width(48.dp)
                        .height(6.dp)
                        .align(Alignment.CenterHorizontally)
                        .background(popColors.border, RectangleShape)
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PopRibbonHeader(title = "PAY NOW")

            PopCard(containerColor = popColors.surface, contentPadding = PaddingValues(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ServiceAvatar(subscription = subscription, size = 48.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = subscription.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = popColors.ink
                        )
                        Text(
                            text = "${DateAndCurrencyUtils.formatMoney(subscription.price, subscription.currency)} · ${subscription.billingCycleEnum.label}",
                            style = MaterialTheme.typography.titleMedium,
                            color = popColors.ink
                        )
                    }
                }
            }

            if (state.showDidYouPayPrompt) {
                PopCard(containerColor = PopYellow, contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "DID YOU COMPLETE PAYMENT?",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PopBlack
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap Paid to log this payment and automatically advance the next renewal date.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PopBlack
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PopButton(
                            text = "Not Yet",
                            leadingIcon = Icons.Rounded.Close,
                            containerColor = popColors.surface,
                            contentColor = popColors.ink,
                            showArrow = false,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            testTag = "pay_now_not_yet_button"
                        )
                        PopButton(
                            text = "Paid",
                            leadingIcon = Icons.Rounded.CheckCircle,
                            containerColor = PopLime,
                            onClick = onConfirmPaid,
                            modifier = Modifier.weight(1f),
                            testTag = "pay_now_paid_button"
                        )
                    }
                }
            } else {
                if (launchError != null) {
                    PopCard(containerColor = PopPink, contentPadding = PaddingValues(12.dp)) {
                        Text(launchError!!, style = MaterialTheme.typography.titleSmall, color = PopBlack)
                    }
                }

                if (upiReady) {
                    PopTag(
                        text = "UPI PAYEE: ${subscription.upiId}",
                        containerColor = popColors.surface,
                        contentColor = popColors.ink
                    )

                    if (installedUpiApps.isNotEmpty()) {
                        if (settings.preferredPayAppPackage.isNotBlank()) {
                            val defaultApp = installedUpiApps.firstOrNull {
                                it.packageName == settings.preferredPayAppPackage
                            }
                            if (defaultApp != null) {
                                PopButton(
                                    text = "Pay Default (${defaultApp.appName})",
                                    containerColor = PopLime,
                                    onClick = {
                                        val ok = UpiIntentHelper.launchUpiPayment(
                                            context,
                                            subscription,
                                            defaultApp.packageName
                                        )
                                        if (ok) onLaunchedApp(defaultApp.appName)
                                        else launchError = "Could not open ${defaultApp.appName}. Choose another app or use the billing website."
                                    },
                                    testTag = "pay_with_default_upi_button"
                                )
                            } else {
                                Text(
                                    text = "Saved default (${settings.preferredPayAppName.ifBlank { "UPI App" }}) is not installed. Pick another app below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = popColors.ink
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = saveAsDefault,
                                onCheckedChange = { saveAsDefault = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = popColors.ink,
                                    checkmarkColor = popColors.canvas,
                                    uncheckedColor = popColors.ink
                                )
                            )
                            Text(
                                text = "Save selected app as my default UPI app",
                                style = MaterialTheme.typography.bodyMedium,
                                color = popColors.ink
                            )
                        }

                        Text(
                            text = "CHOOSE UPI APP",
                            style = MaterialTheme.typography.labelLarge,
                            color = popColors.ink
                        )

                        installedUpiApps.forEach { app ->
                            PopCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upi_app_${app.packageName}"),
                                containerColor = popColors.surface,
                                contentPadding = PaddingValues(12.dp),
                                onClick = {
                                    if (saveAsDefault) {
                                        onSaveDefaultApp(app.packageName, app.appName)
                                    }
                                    val ok = UpiIntentHelper.launchUpiPayment(
                                        context,
                                        subscription,
                                        app.packageName
                                    )
                                    if (ok) onLaunchedApp(app.appName)
                                    else launchError = "Unable to launch ${app.appName}."
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PopIconSquare(
                                        icon = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = app.appName,
                                        containerColor = PopYellow,
                                        size = 38.dp,
                                        shadowOffset = 0.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = popColors.ink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    PopTag(
                                        text = "PAY →",
                                        containerColor = PopLime,
                                        contentColor = PopBlack
                                    )
                                }
                            }
                        }
                    } else {
                        PopCard(containerColor = PopCyan, contentPadding = PaddingValues(14.dp)) {
                            Row(verticalAlignment = Alignment.Top) {
                                PopIconSquare(
                                    icon = Icons.Rounded.Info,
                                    contentDescription = "Info",
                                    containerColor = PopWhite,
                                    iconTint = PopBlack,
                                    size = 34.dp,
                                    shadowOffset = 0.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "No UPI app (Google Pay, PhonePe, Paytm, BHIM) detected. Open the service's billing page below.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PopBlack
                                )
                            }
                        }
                    }
                } else {
                    PopCard(containerColor = PopOrange, contentPadding = PaddingValues(14.dp)) {
                        Text(
                            text = if (subscription.upiId.isBlank()) {
                                "NO UPI ID SAVED FOR ${subscription.name.uppercase()}"
                            } else {
                                "UPI UNAVAILABLE FOR THIS PLAN"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = PopWhite
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = upiReason ?: "Open ${subscription.name}'s billing portal in your browser, or edit this subscription to configure INR + UPI ID.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PopWhite
                        )
                    }
                }

                if (fallbackBillingUrl.isNotBlank()) {
                    PopButton(
                        text = if (upiReady && installedUpiApps.isNotEmpty()) {
                            "Pay on ${subscription.name} Website"
                        } else {
                            "Open Service Billing Website"
                        },
                        leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                        containerColor = PopYellow,
                        onClick = {
                            val ok = UpiIntentHelper.launchBrowserBillingFallback(context, fallbackBillingUrl)
                            if (ok) onLaunchedApp("Browser Billing")
                            else launchError = "No web browser app found or billing URL is invalid."
                        },
                        testTag = "pay_now_browser_fallback_button"
                    )
                }

                PopDashedDivider()

                PopButton(
                    text = "I Already Paid — Mark Paid",
                    containerColor = popColors.surface,
                    contentColor = popColors.ink,
                    onClick = onConfirmPaid,
                    testTag = "pay_now_mark_paid_manual"
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
