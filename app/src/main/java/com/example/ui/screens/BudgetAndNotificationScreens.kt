package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.UserSettings
import com.example.ui.components.DotGridBackground
import com.example.ui.components.PopBorderWidth
import com.example.ui.components.PopButton
import com.example.ui.components.PopCard
import com.example.ui.components.PopChip
import com.example.ui.components.PopDashedDivider
import com.example.ui.components.PopIconSquare
import com.example.ui.components.PopRibbonHeader
import com.example.ui.components.PopTextField
import com.example.ui.theme.PopBlack
import com.example.ui.theme.PopCyan
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopTheme
import com.example.ui.theme.PopWhite
import com.example.ui.theme.PopYellow
import com.example.util.DateAndCurrencyUtils
import com.example.util.NotificationHelper

@Composable
fun BudgetScreen(
    subscriptions: List<Subscription>,
    settings: UserSettings,
    onSaveBudget: (Double) -> Unit,
    onBack: () -> Unit
) {
    val targetCurrency = settings.currencyEnum
    val monthlySpend = remember(subscriptions, targetCurrency) {
        subscriptions
            .filter { it.statusEnum == SubscriptionStatus.ACTIVE }
            .sumOf { DateAndCurrencyUtils.monthlyEquivalentIn(it, targetCurrency) }
    }
    var budgetText by rememberSaveable(settings.monthlyBudget) {
        mutableStateOf(DateAndCurrencyUtils.formatEditablePrice(settings.monthlyBudget))
    }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    val parsedCap = budgetText.trim().replace(",", "").toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
        ?: settings.monthlyBudget
    val ratio = if (parsedCap > 0.0) (monthlySpend / parsedCap).toFloat() else 0f
    val isOver = parsedCap > 0.0 && monthlySpend > parsedCap

    val popColors = PopTheme.colors

    Scaffold(
        containerColor = popColors.canvas,
        topBar = {
            PopSubPageHeader(
                title = "MONTHLY BUDGET",
                onBack = onBack,
                backTestTag = "budget_back_button"
            )
        }
    ) { innerPadding ->
        DotGridBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PopRibbonHeader(title = "SPEND PACE")

                PopCard(
                    containerColor = if (isOver) PopPink else PopYellow,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PopIconSquare(
                            icon = if (isOver) Icons.Rounded.WarningAmber else Icons.Rounded.Savings,
                            contentDescription = "Budget status",
                            containerColor = PopWhite,
                            iconTint = PopBlack,
                            size = 38.dp,
                            shadowOffset = 0.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isOver) "BUDGET CAP CROSSED!" else "CURRENT MONTHLY PACE",
                            style = MaterialTheme.typography.labelLarge,
                            color = PopBlack
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "${DateAndCurrencyUtils.formatMoney(monthlySpend, settings.currency)} / ${DateAndCurrencyUtils.formatMoney(parsedCap, settings.currency)}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PopBlack
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp)
                            .background(popColors.surfaceMuted, RectangleShape)
                            .border(PopBorderWidth, popColors.border, RectangleShape)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio.coerceIn(0f, 1f).coerceAtLeast(0.02f))
                                .fillMaxHeight()
                                .background(if (isOver) PopOrange else if (ratio > 0.85f) PopCyan else PopLime)
                        )
                    }
                }

                if (validationError != null) {
                    PopCard(containerColor = PopPink, contentPadding = PaddingValues(12.dp)) {
                        Text(validationError!!, style = MaterialTheme.typography.titleSmall, color = PopBlack)
                    }
                }

                PopTextField(
                    value = budgetText,
                    onValueChange = {
                        budgetText = it
                        validationError = null
                    },
                    label = "Monthly Cap (${settings.currency})",
                    placeholder = "e.g., 2500",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    fieldTestTag = "budget_cap_input"
                )

                PopButton(
                    text = "Save Monthly Budget",
                    containerColor = PopLime,
                    onClick = {
                        val value = budgetText.trim().replace(",", "").toDoubleOrNull()
                        if (value == null || !value.isFinite() || value < 0.0 || value > 100_000_000.0) {
                            validationError = "Enter a valid monthly budget cap (0 to 100,000,000)."
                            return@PopButton
                        }
                        validationError = null
                        onSaveBudget(value)
                    },
                    testTag = "budget_save_button"
                )
            }
        }
    }
}

@Composable
fun NotificationSettingsScreen(
    settings: UserSettings,
    onSaveSettings: (UserSettings) -> Unit,
    onTriggerCheckNow: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = NotificationHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var reminderDays by rememberSaveable(settings.reminderDays) {
        mutableLongStateOf(settings.reminderDays.coerceIn(1L, 3L))
    }
    var trialAlerts by rememberSaveable(settings.trialAlertsEnabled) {
        mutableStateOf(settings.trialAlertsEnabled)
    }
    var quietHours by rememberSaveable(settings.quietHoursEnabled) {
        mutableStateOf(settings.quietHoursEnabled)
    }

    val popColors = PopTheme.colors

    Scaffold(
        containerColor = popColors.canvas,
        topBar = {
            PopSubPageHeader(
                title = "SMART REMINDERS",
                onBack = onBack,
                backTestTag = "notifications_back_button"
            )
        }
    ) { innerPadding ->
        DotGridBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PopRibbonHeader(title = "ALERT SCHEDULE")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission) {
                    PopCard(containerColor = PopCyan, contentPadding = PaddingValues(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PopIconSquare(
                                icon = Icons.Rounded.NotificationsActive,
                                contentDescription = "Notifications",
                                containerColor = PopWhite,
                                iconTint = PopBlack,
                                size = 38.dp,
                                shadowOffset = 0.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "ENABLE NOTIFICATIONS",
                                style = MaterialTheme.typography.titleMedium,
                                color = PopBlack
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Allow notifications so SUB0 can alert you before renewals and trial conversions.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PopBlack
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        PopButton(
                            text = "Grant Notification Permission",
                            containerColor = PopYellow,
                            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            testTag = "grant_notifications_button"
                        )
                    }
                }

                PopCard(containerColor = popColors.surface, contentPadding = PaddingValues(16.dp)) {
                    Text("REMIND ME BEFORE RENEWAL", style = MaterialTheme.typography.labelLarge, color = popColors.ink)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1L, 2L, 3L).forEach { days ->
                            PopChip(
                                label = "$days day${if (days > 1) "s" else ""}",
                                selected = reminderDays == days,
                                selectedColor = PopYellow,
                                onClick = { reminderDays = days }
                            )
                        }
                    }
                }

                PopCard(containerColor = popColors.surface, contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Trial-Ending Alerts", style = MaterialTheme.typography.titleMedium, color = popColors.ink)
                            Text(
                                "Warn before free trials convert to paid plans",
                                style = MaterialTheme.typography.bodySmall,
                                color = popColors.inkMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = trialAlerts,
                            onCheckedChange = { trialAlerts = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PopBlack,
                                checkedTrackColor = PopLime,
                                uncheckedThumbColor = popColors.ink,
                                uncheckedTrackColor = popColors.surfaceMuted,
                                uncheckedBorderColor = popColors.border
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    PopDashedDivider()
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Quiet Hours (10 PM – 8 AM)", style = MaterialTheme.typography.titleMedium, color = popColors.ink)
                            Text(
                                "Reschedule overnight alerts to morning",
                                style = MaterialTheme.typography.bodySmall,
                                color = popColors.inkMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = quietHours,
                            onCheckedChange = { quietHours = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PopBlack,
                                checkedTrackColor = PopCyan,
                                uncheckedThumbColor = popColors.ink,
                                uncheckedTrackColor = popColors.surfaceMuted,
                                uncheckedBorderColor = popColors.border
                            )
                        )
                    }
                }

                PopButton(
                    text = "Save Reminder Preferences",
                    containerColor = PopLime,
                    onClick = {
                        onSaveSettings(
                            settings.copy(
                                reminderDays = reminderDays,
                                trialAlertsEnabled = trialAlerts,
                                quietHoursEnabled = quietHours
                            )
                        )
                    },
                    testTag = "notifications_save_button"
                )

                PopButton(
                    text = "Run Renewal Check Now",
                    containerColor = PopYellow,
                    onClick = onTriggerCheckNow,
                    testTag = "notifications_test_button"
                )
            }
        }
    }
}

@Composable
private fun PopSubPageHeader(
    title: String,
    onBack: () -> Unit,
    backTestTag: String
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
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(PopBorderWidth)
                .background(popColors.border)
        )
    }
}
