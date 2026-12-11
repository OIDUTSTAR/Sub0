package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionCategory
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.UiState
import com.example.domain.model.UserSettings
import com.example.ui.components.DotGridBackground
import com.example.ui.components.EmptySubscriptionsCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.PopButton
import com.example.ui.components.PopCard
import com.example.ui.components.PopChip
import com.example.ui.components.PopDashedDivider
import com.example.ui.components.PopIconSquare
import com.example.ui.components.PopMeasuredTruncatedText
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

private enum class ActiveSubSort(val label: String) {
    SOONEST("Soonest"),
    HIGHEST_PRICE("Highest Cost"),
    NAME_AZ("A – Z")
}

@Composable
fun ActiveSubscriptionsScreen(
    subscriptionsState: UiState<List<Subscription>>,
    settings: UserSettings,
    onSubscriptionClick: (String) -> Unit,
    onPayNow: (Subscription) -> Unit,
    onAddClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedSortName by rememberSaveable { mutableStateOf(ActiveSubSort.SOONEST.name) }

    val selectedCategory = remember(selectedCategoryName) {
        selectedCategoryName?.let { raw ->
            SubscriptionCategory.entries.firstOrNull { it.name == raw }
        }
    }
    val selectedSort = remember(selectedSortName) {
        ActiveSubSort.entries.firstOrNull { it.name == selectedSortName } ?: ActiveSubSort.SOONEST
    }

    DotGridBackground(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            val popColors = PopTheme.colors
                            PopIconSquare(
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                containerColor = popColors.surface,
                                iconTint = popColors.ink,
                                size = 44.dp,
                                onClick = onBack,
                                modifier = Modifier.testTag("active_subs_back_button")
                            )
                            Text(
                                text = "ACTIVE PLANS",
                                style = MaterialTheme.typography.headlineMedium,
                                color = popColors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        PopIconSquare(
                            icon = Icons.Rounded.Add,
                            contentDescription = "Add Subscription",
                            containerColor = PopLime,
                            size = 44.dp,
                            onClick = onAddClick,
                            modifier = Modifier.testTag("active_subs_add_button")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    PopDashedDivider()
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                when (subscriptionsState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            PopCard(
                                containerColor = PopYellow,
                                contentPadding = PaddingValues(24.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = PopBlack, strokeWidth = 3.dp)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "LOADING ACTIVE PLANS...",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = PopBlack
                                    )
                                }
                            }
                        }
                    }

                    is UiState.Error -> {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            ErrorStateCard(message = subscriptionsState.message)
                        }
                    }

                    is UiState.Success -> {
                        val targetCurrency = settings.currencyEnum
                        val activeSubscriptions = remember(subscriptionsState.data) {
                            subscriptionsState.data.filter { it.statusEnum == SubscriptionStatus.ACTIVE }
                        }
                        val monthlyBurn = remember(activeSubscriptions, targetCurrency) {
                            activeSubscriptions.sumOf {
                                DateAndCurrencyUtils.monthlyEquivalentIn(it, targetCurrency)
                            }
                        }
                        val yearlyBurn = remember(activeSubscriptions, targetCurrency) {
                            activeSubscriptions.sumOf {
                                DateAndCurrencyUtils.yearlyEquivalentIn(it, targetCurrency)
                            }
                        }
                        val availableCategories = remember(activeSubscriptions) {
                            activeSubscriptions.map { it.categoryEnum }.distinct()
                        }
                        val displayedSubscriptions = remember(
                            activeSubscriptions,
                            selectedCategory,
                            selectedSort,
                            targetCurrency
                        ) {
                            val filtered = if (selectedCategory == null) {
                                activeSubscriptions
                            } else {
                                activeSubscriptions.filter { it.categoryEnum == selectedCategory }
                            }
                            when (selectedSort) {
                                ActiveSubSort.SOONEST -> filtered.sortedBy { sub ->
                                    if (sub.isTrial && (sub.trialEndDateMillis ?: 0L) > 0L) {
                                        sub.trialEndDateMillis!!
                                    } else {
                                        sub.nextRenewalDateMillis
                                    }
                                }
                                ActiveSubSort.HIGHEST_PRICE -> filtered.sortedByDescending { sub ->
                                    DateAndCurrencyUtils.monthlyEquivalentIn(sub, targetCurrency)
                                }
                                ActiveSubSort.NAME_AZ -> filtered.sortedBy { it.name.lowercase() }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxSize()
                                .testTag("active_subscriptions_list"),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = 32.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item(key = "active_summary_card") {
                                ActiveSubscriptionsSummaryCard(
                                    activeCount = activeSubscriptions.size,
                                    monthlyBurn = monthlyBurn,
                                    yearlyBurn = yearlyBurn,
                                    currency = settings.currency
                                )
                            }

                            if (activeSubscriptions.isNotEmpty()) {
                                item(key = "active_sort_row") {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(ActiveSubSort.entries, key = { it.name }) { sort ->
                                            PopChip(
                                                label = sort.label,
                                                selected = selectedSort == sort,
                                                selectedColor = PopYellow,
                                                onClick = { selectedSortName = sort.name }
                                            )
                                        }
                                    }
                                }

                                if (availableCategories.size > 1) {
                                    item(key = "active_category_row") {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            item(key = "cat_all") {
                                                PopChip(
                                                    label = "All (${activeSubscriptions.size})",
                                                    selected = selectedCategory == null,
                                                    selectedColor = PopLime,
                                                    onClick = { selectedCategoryName = null }
                                                )
                                            }
                                            items(availableCategories, key = { it.name }) { category ->
                                                PopChip(
                                                    label = category.label,
                                                    selected = selectedCategory == category,
                                                    selectedColor = PopCyan,
                                                    onClick = {
                                                        selectedCategoryName =
                                                            if (selectedCategory == category) null else category.name
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                item(key = "active_list_ribbon") {
                                    PopRibbonHeader(
                                        title = "ACTIVE SUBSCRIPTIONS",
                                        trailing = {
                                            PopTag(
                                                text = "${displayedSubscriptions.size} SHOWN",
                                                containerColor = PopLime,
                                                contentColor = PopBlack
                                            )
                                        }
                                    )
                                }
                            }

                            if (activeSubscriptions.isEmpty()) {
                                item(key = "empty_active") {
                                    EmptySubscriptionsCard(
                                        title = "No active subscriptions",
                                        subtitle = "Add a recurring plan or reactivate a paused subscription to track renewals here.",
                                        actionLabel = "Add Subscription",
                                        onAction = onAddClick
                                    )
                                }
                            } else if (displayedSubscriptions.isEmpty()) {
                                item(key = "empty_active_filtered") {
                                    EmptySubscriptionsCard(
                                        title = "No matching active plans",
                                        subtitle = "No active subscriptions match this category filter.",
                                        actionLabel = "Show All Active",
                                        onAction = { selectedCategoryName = null }
                                    )
                                }
                            } else {
                                items(displayedSubscriptions, key = { it.id }) { subscription ->
                                    ActiveSubscriptionCard(
                                        subscription = subscription,
                                        onClick = { onSubscriptionClick(subscription.id) },
                                        onPayNow = { onPayNow(subscription) }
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

@Composable
private fun ActiveSubscriptionsSummaryCard(
    activeCount: Int,
    monthlyBurn: Double,
    yearlyBurn: Double,
    currency: String
) {
    PopCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_summary_card"),
        containerColor = PopYellow,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MONTHLY ACTIVE SPEND",
                    style = MaterialTheme.typography.labelMedium,
                    color = PopBlack
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = DateAndCurrencyUtils.formatMoney(monthlyBurn, currency),
                    style = MaterialTheme.typography.displayMedium,
                    color = PopBlack
                )
            }
            PopTag(
                text = "$activeCount ACTIVE",
                containerColor = PopLime,
                contentColor = PopBlack
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        PopDashedDivider()
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PopIconSquare(
                    icon = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    containerColor = PopWhite,
                    size = 28.dp,
                    shadowOffset = 0.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "YEARLY RUN: ${DateAndCurrencyUtils.formatMoney(yearlyBurn, currency)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = PopBlack
                )
            }
            PopIconSquare(
                icon = Icons.Rounded.Payments,
                contentDescription = null,
                containerColor = PopWhite,
                size = 28.dp,
                shadowOffset = 0.dp
            )
        }
    }
}

@Composable
private fun ActiveSubscriptionCard(
    subscription: Subscription,
    onClick: () -> Unit,
    onPayNow: () -> Unit
) {
    val popColors = PopTheme.colors
    val targetMillis = if (subscription.isTrial && (subscription.trialEndDateMillis ?: 0L) > 0L) {
        subscription.trialEndDateMillis!!
    } else {
        subscription.nextRenewalDateMillis
    }
    val daysLeft = DateAndCurrencyUtils.daysUntil(targetMillis)
    val badgeBg = when {
        daysLeft <= 0L -> PopPink
        daysLeft <= 3L || subscription.isTrial -> PopOrange
        else -> PopLime
    }
    val badgeText = if (subscription.isTrial) {
        "TRIAL · ${DateAndCurrencyUtils.formatDaysLeftBadge(subscription)}"
    } else {
        DateAndCurrencyUtils.formatDaysLeftBadge(subscription)
    }

    PopCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_sub_card_${subscription.id}"),
        containerColor = popColors.surface,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ServiceAvatar(subscription = subscription, size = 48.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                PopMeasuredTruncatedText(
                    text = subscription.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = popColors.ink,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append(subscription.categoryEnum.label.uppercase())
                        if (subscription.planName.isNotBlank()) append(" · ${subscription.planName}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = popColors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = DateAndCurrencyUtils.formatMoney(subscription.price, subscription.currency),
                    style = MaterialTheme.typography.titleLarge,
                    color = popColors.ink
                )
                Text(
                    text = subscription.billingCycleEnum.shortLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = popColors.inkMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PopTag(
                text = badgeText,
                containerColor = badgeBg,
                contentColor = PopBlack
            )
            PopTag(
                text = subscription.paymentMethodEnum.label.uppercase(),
                containerColor = popColors.surfaceMuted,
                contentColor = popColors.ink
            )
            if (subscription.isUnused) {
                PopTag(
                    text = "UNUSED",
                    containerColor = PopYellow,
                    contentColor = PopBlack
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        PopDashedDivider()
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (subscription.isTrial) "TRIAL ENDS" else "NEXT RENEWAL",
                    style = MaterialTheme.typography.labelSmall,
                    color = popColors.inkMuted
                )
                Text(
                    text = DateAndCurrencyUtils.formatDate(targetMillis),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = popColors.ink
                )
            }
            PopButton(
                text = "Pay Now",
                leadingIcon = Icons.Rounded.Bolt,
                containerColor = PopLime,
                showArrow = false,
                shadowOffset = 3.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                onClick = onPayNow,
                modifier = Modifier.width(126.dp),
                testTag = "active_sub_pay_${subscription.id}"
            )
        }
    }
}
