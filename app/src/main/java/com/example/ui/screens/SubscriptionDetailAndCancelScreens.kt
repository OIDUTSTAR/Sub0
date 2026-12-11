package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.repository.OfficialBrandCatalog
import com.example.domain.model.Payment
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionStatus
import com.example.ui.components.DotGridBackground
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
import com.example.util.DateAndCurrencyUtils
import com.example.util.UpiIntentHelper

@Composable
fun SubscriptionDetailScreen(
    subscription: Subscription?,
    payments: List<Payment>,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPayNow: () -> Unit,
    onCancelGuide: () -> Unit,
    onToggleUnused: (Subscription) -> Unit = {},
    onAskAi: ((Subscription) -> Unit)? = null
) {
    val popColors = PopTheme.colors
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }

    if (subscription == null) {
        Scaffold(
            containerColor = popColors.canvas,
            topBar = {
                PopDetailHeader(
                    title = "SUBSCRIPTION",
                    onBack = onBack,
                    backTestTag = "detail_back_button"
                )
            }
        ) { innerPadding ->
            DotGridBackground(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    PopCard(containerColor = popColors.surface) {
                        Text("SUBSCRIPTION NOT FOUND", style = MaterialTheme.typography.titleMedium, color = popColors.ink)
                    }
                }
            }
        }
        return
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
                    text = "DELETE ${subscription.name.uppercase()}?",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Text(
                    text = "This removes ${subscription.name} from your tracked subscriptions.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    modifier = Modifier
                        .border(2.dp, popColors.border, RectangleShape)
                        .background(PopPink, RectangleShape)
                        .testTag("confirm_delete_subscription")
                ) {
                    Text("DELETE", color = PopBlack, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("CANCEL", color = popColors.ink, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    val relatedPayments = remember(payments, subscription.id) {
        payments.filter { it.subscriptionId == subscription.id }
    }

    Scaffold(
        containerColor = popColors.canvas,
        topBar = {
            PopDetailHeader(
                title = subscription.name.uppercase(),
                onBack = onBack,
                backTestTag = "detail_back_button",
                actions = {
                    PopIconSquare(
                        icon = Icons.Rounded.Edit,
                        contentDescription = "Edit subscription",
                        containerColor = popColors.surface,
                        iconTint = popColors.ink,
                        size = 42.dp,
                        onClick = onEdit,
                        modifier = Modifier.testTag("detail_edit_button")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    PopIconSquare(
                        icon = Icons.Rounded.Delete,
                        contentDescription = "Delete subscription",
                        containerColor = PopPink,
                        size = 42.dp,
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("detail_delete_button")
                    )
                }
            )
        }
    ) { innerPadding ->
        DotGridBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "detail_summary") {
                    PopCard(containerColor = popColors.surface, contentPadding = PaddingValues(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ServiceAvatar(subscription = subscription, size = 56.dp)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = subscription.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = popColors.ink
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PopTag(
                                        text = subscription.categoryEnum.label,
                                        containerColor = PopYellow,
                                        contentColor = PopBlack
                                    )
                                    val isActive = subscription.statusEnum == SubscriptionStatus.ACTIVE
                                    PopTag(
                                        text = subscription.statusEnum.label,
                                        containerColor = if (isActive) PopLime else popColors.surfaceMuted,
                                        contentColor = if (isActive) PopBlack else popColors.ink
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        PopDashedDivider()
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "${DateAndCurrencyUtils.formatMoney(subscription.price, subscription.currency)} ${subscription.billingCycleEnum.shortLabel}",
                            style = MaterialTheme.typography.displayLarge,
                            color = popColors.ink
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        PopDashedDivider()
                        Spacer(modifier = Modifier.height(10.dp))
                        DetailInfoRow("Next Renewal", DateAndCurrencyUtils.formatDate(subscription.nextRenewalDateMillis))
                        DetailInfoRow("Start Date", DateAndCurrencyUtils.formatDate(subscription.startDateMillis))
                        if (subscription.planName.isNotBlank()) {
                            DetailInfoRow("Plan", subscription.planName)
                        }
                        DetailInfoRow("Payment Method", subscription.paymentMethodEnum.label)
                        DetailInfoRow("Usage Status", if (subscription.isUnused) "Flagged Unused" else "Active Use")
                        if (subscription.isTrial && (subscription.trialEndDateMillis ?: 0L) > 0L) {
                            DetailInfoRow("Trial Ends", DateAndCurrencyUtils.formatDate(subscription.trialEndDateMillis!!))
                        }
                        if (subscription.upiId.isNotBlank()) {
                            DetailInfoRow("UPI ID", subscription.upiId)
                        }
                        if (subscription.notes.isNotBlank()) {
                            DetailInfoRow("Notes", subscription.notes)
                        }
                    }
                }

                item(key = "detail_primary_actions") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PopButton(
                            text = "Pay Now",
                            leadingIcon = Icons.Rounded.Bolt,
                            containerColor = PopLime,
                            onClick = onPayNow,
                            modifier = Modifier.weight(1f),
                            testTag = "detail_pay_now_button"
                        )
                        PopButton(
                            text = "Cancel Guide",
                            leadingIcon = Icons.Rounded.Cancel,
                            containerColor = PopYellow,
                            onClick = onCancelGuide,
                            modifier = Modifier.weight(1f),
                            testTag = "detail_cancel_guide_button"
                        )
                    }
                }

                item(key = "detail_toggle_unused") {
                    PopButton(
                        text = if (subscription.isUnused) "Mark as Actively Used" else "Flag as Unused / Review",
                        containerColor = if (subscription.isUnused) PopLime else popColors.surface,
                        contentColor = if (subscription.isUnused) PopBlack else popColors.ink,
                        onClick = { onToggleUnused(subscription.copy(isUnused = !subscription.isUnused)) },
                        testTag = "detail_toggle_unused_button"
                    )
                }

                if (onAskAi != null) {
                    item(key = "detail_ask_ai_chat") {
                        PopButton(
                            text = "Ask AI Chatbot About Plan",
                            leadingIcon = Icons.Rounded.Forum,
                            containerColor = PopCyan,
                            onClick = { onAskAi(subscription) },
                            testTag = "detail_ask_ai_button"
                        )
                    }
                }

                item(key = "payment_history_header") {
                    PopRibbonHeader(
                        title = "PAYMENT HISTORY",
                        trailing = {
                            PopTag(
                                text = "${relatedPayments.size} LOGS",
                                containerColor = popColors.surface,
                                contentColor = popColors.ink
                            )
                        }
                    )
                }

                if (relatedPayments.isEmpty()) {
                    item(key = "payment_history_empty") {
                        PopCard(containerColor = popColors.surface, contentPadding = PaddingValues(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PopIconSquare(
                                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                                    contentDescription = "Receipt",
                                    containerColor = PopYellow,
                                    size = 40.dp,
                                    shadowOffset = 0.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "No payments logged yet. Use Pay Now to record renewals automatically.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = popColors.ink
                                )
                            }
                        }
                    }
                } else {
                    items(relatedPayments, key = { it.id }) { payment ->
                        PopCard(containerColor = popColors.surface, contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = DateAndCurrencyUtils.formatDate(payment.paidOnMillis),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = popColors.ink
                                    )
                                    Text(
                                        text = "Paid via ${payment.paymentAppName.ifBlank { "UPI" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = popColors.inkMuted
                                    )
                                }
                                PopTag(
                                    text = DateAndCurrencyUtils.formatMoney(payment.amount, payment.currency),
                                    containerColor = PopLime,
                                    contentColor = PopBlack
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PopDetailHeader(
    title: String,
    onBack: () -> Unit,
    backTestTag: String,
    actions: @Composable () -> Unit = {}
) {
    val popColors = PopTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(popColors.canvas)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PopIconSquare(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                containerColor = PopYellow,
                size = 42.dp,
                onClick = onBack,
                modifier = Modifier.testTag(backTestTag)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = popColors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            actions()
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(PopBorderWidth)
                .background(popColors.border)
        )
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    val popColors = PopTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = popColors.inkMuted
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = popColors.ink
        )
    }
}

@Composable
fun CancelGuideScreen(
    subscription: Subscription?,
    onBack: () -> Unit,
    onMarkCancelled: (Subscription) -> Unit
) {
    val context = LocalContext.current
    val steps = remember(subscription) {
        if (subscription != null) OfficialBrandCatalog.cancelStepsFor(subscription)
        else emptyList()
    }
    val cancelUrl = remember(subscription) {
        subscription?.cancelUrl?.ifBlank {
            subscription.let { OfficialBrandCatalog.findBySubscription(it)?.cancelUrl.orEmpty() }
        }.orEmpty()
    }

    val popColors = PopTheme.colors

    Scaffold(
        containerColor = popColors.canvas,
        topBar = {
            PopDetailHeader(
                title = "CANCEL GUIDE",
                onBack = onBack,
                backTestTag = "cancel_guide_back"
            )
        }
    ) { innerPadding ->
        DotGridBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (subscription == null) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    PopCard(containerColor = popColors.surface) {
                        Text("SUBSCRIPTION NOT FOUND", style = MaterialTheme.typography.titleMedium, color = popColors.ink)
                    }
                }
                return@DotGridBackground
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "cancel_hero") {
                    PopCard(containerColor = PopYellow, contentPadding = PaddingValues(16.dp)) {
                        Text(
                            text = "HOW TO CANCEL ${subscription.name.uppercase()}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PopBlack
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Follow these steps before ${DateAndCurrencyUtils.formatDate(subscription.nextRenewalDateMillis)} to avoid the next charge.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PopBlack
                        )
                    }
                }

                items(steps.indices.toList(), key = { "step_$it" }) { idx ->
                    PopCard(containerColor = popColors.surface, contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(PopOrange, RectangleShape)
                                    .border(BorderStroke(PopBorderWidth, popColors.border), RectangleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PopWhite
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = steps[idx],
                                style = MaterialTheme.typography.bodyLarge,
                                color = popColors.ink,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (cancelUrl.isNotBlank()) {
                    item(key = "open_cancel_url") {
                        PopButton(
                            text = "Open Cancellation Page",
                            leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                            containerColor = PopLime,
                            onClick = {
                                val launched = UpiIntentHelper.launchBrowserBillingFallback(context, cancelUrl)
                                if (!launched) {
                                    Toast.makeText(
                                        context,
                                        "No web browser app found or URL is invalid.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            testTag = "open_cancel_url_button"
                        )
                    }
                }

                if (subscription.statusEnum != SubscriptionStatus.CANCELLED) {
                    item(key = "mark_cancelled") {
                        PopButton(
                            text = "Mark as Cancelled in SUB0",
                            containerColor = PopPink,
                            contentColor = PopBlack,
                            onClick = {
                                onMarkCancelled(subscription)
                                onBack()
                            },
                            testTag = "mark_cancelled_button"
                        )
                    }
                }
            }
        }
    }
}
