package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionCategory
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.UiState
import com.example.domain.model.UserSettings
import com.example.ui.components.EmptySubscriptionsCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.PopBorderWidth
import com.example.ui.components.PopButton
import com.example.ui.components.PopCard
import com.example.ui.components.PopChip
import com.example.ui.components.PopDashedDivider
import com.example.ui.components.PopIconSquare
import com.example.ui.components.PopRibbonHeader
import com.example.ui.components.PopTag
import com.example.ui.components.PopTextField
import com.example.ui.components.ServiceAvatar
import com.example.ui.components.StatCard
import com.example.ui.components.SubscriptionRowCard
import com.example.ui.theme.PopBlack
import com.example.ui.theme.PopBlue
import com.example.ui.theme.PopCream
import com.example.ui.theme.PopCyan
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopTheme
import com.example.ui.theme.PopWhite
import com.example.ui.theme.PopYellow
import com.example.ui.viewmodel.SubscriptionSortOption
import com.example.util.DateAndCurrencyUtils
import com.example.util.NotificationHelper

@Composable
fun HomeScreen(
    subscriptionsState: UiState<List<Subscription>>,
    filteredSubscriptions: List<Subscription>,
    settings: UserSettings,
    isGuest: Boolean,
    searchQuery: String,
    selectedCategory: SubscriptionCategory?,
    sortOption: SubscriptionSortOption,
    onSearchChange: (String) -> Unit,
    onCategorySelected: (SubscriptionCategory?) -> Unit,
    onSortSelected: (SubscriptionSortOption) -> Unit,
    onSubscriptionClick: (String) -> Unit,
    onPayNow: (Subscription) -> Unit,
    onAddClick: () -> Unit,
    onBudgetClick: () -> Unit,
    onActiveSubscriptionsClick: () -> Unit = {},
    onUpgradeGuestClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showSortMenu by remember { mutableStateOf(false) }
    var hasNotifPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var dismissedNotifBanner by remember { mutableStateOf(false) }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = NotificationHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    when (subscriptionsState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                PopCard(
                    containerColor = PopYellow,
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = PopBlack, strokeWidth = 3.dp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "LOADING SUBSCRIPTIONS...",
                            style = MaterialTheme.typography.labelLarge,
                            color = PopBlack
                        )
                    }
                }
            }
        }
        is UiState.Error -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                ErrorStateCard(message = subscriptionsState.message)
            }
        }
        is UiState.Success -> {
            val allSubs = subscriptionsState.data
            val targetCurrency = settings.currencyEnum
            val activeSubs = remember(allSubs) {
                allSubs.filter { it.statusEnum == SubscriptionStatus.ACTIVE }
            }
            val monthlyTotal = remember(activeSubs, targetCurrency) {
                activeSubs.sumOf { DateAndCurrencyUtils.monthlyEquivalentIn(it, targetCurrency) }
            }
            val yearlyTotal = remember(activeSubs, targetCurrency) {
                activeSubs.sumOf { DateAndCurrencyUtils.yearlyEquivalentIn(it, targetCurrency) }
            }
            val mostExpensiveSub = remember(activeSubs, targetCurrency) {
                activeSubs.maxByOrNull { DateAndCurrencyUtils.monthlyEquivalentIn(it, targetCurrency) }
            }
            val unusedSubs = remember(activeSubs) {
                activeSubs.filter { it.isUnused }
            }
            val unusedMonthlyTotal = remember(unusedSubs, targetCurrency) {
                unusedSubs.sumOf { DateAndCurrencyUtils.monthlyEquivalentIn(it, targetCurrency) }
            }
            val categoryTotals = remember(activeSubs, targetCurrency) {
                activeSubs
                    .groupBy { it.categoryEnum }
                    .mapValues { (_, list) ->
                        list.sumOf { DateAndCurrencyUtils.monthlyEquivalentIn(it, targetCurrency) }
                    }
                    .entries
                    .sortedByDescending { it.value }
                    .take(4)
            }
            val upcoming7Days = remember(activeSubs) {
                activeSubs.filter { sub ->
                    val target = if (sub.isTrial && (sub.trialEndDateMillis ?: 0L) > 0L) {
                        sub.trialEndDateMillis!!
                    } else {
                        sub.nextRenewalDateMillis
                    }
                    DateAndCurrencyUtils.daysUntil(target) in -1L..7L
                }
            }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isGuest) {
                    item(key = "guest_banner") {
                        GuestUpgradeBanner(onUpgradeClick = onUpgradeGuestClick)
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission && !dismissedNotifBanner) {
                    item(key = "notif_banner") {
                        NotificationPermissionBanner(
                            onEnable = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            onDismiss = { dismissedNotifBanner = true }
                        )
                    }
                }

                item(key = "dashboard_ribbon") {
                    val popColors = PopTheme.colors
                    PopRibbonHeader(
                        title = "DASHBOARD OVERVIEW",
                        trailing = {
                            PopTag(
                                text = settings.currency,
                                containerColor = popColors.surface,
                                contentColor = popColors.ink
                            )
                        }
                    )
                }

                item(key = "stats_2x2_grid") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatCard(
                                label = "Monthly Burn",
                                value = DateAndCurrencyUtils.formatMoney(monthlyTotal, settings.currency),
                                subtitle = if (settings.monthlyBudget > 0.0) {
                                    "Cap ${DateAndCurrencyUtils.formatMoney(settings.monthlyBudget, settings.currency)}"
                                } else {
                                    "Tap to set cap"
                                },
                                containerColor = PopYellow,
                                icon = Icons.Rounded.Payments,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_spend_hero_card"),
                                onClick = onBudgetClick
                            )
                            StatCard(
                                label = "Yearly Run",
                                value = DateAndCurrencyUtils.formatMoney(yearlyTotal, settings.currency),
                                subtitle = "12-Month Run Rate",
                                containerColor = PopCyan,
                                icon = Icons.Rounded.CalendarMonth,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatCard(
                                label = "Active Plans",
                                value = activeSubs.size.toString(),
                                subtitle = "Tap to view cards",
                                containerColor = PopLime,
                                icon = Icons.Rounded.Subscriptions,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_active_plans_card"),
                                onClick = onActiveSubscriptionsClick
                            )
                            StatCard(
                                label = "Due in 7d",
                                value = upcoming7Days.size.toString(),
                                subtitle = if (upcoming7Days.isEmpty()) "All clear" else "Needs attention",
                                containerColor = PopPink,
                                icon = Icons.Rounded.Bolt,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (settings.monthlyBudget > 0.0) {
                    item(key = "budget_meter") {
                        BudgetProgressCard(
                            monthlyTotal = monthlyTotal,
                            budget = settings.monthlyBudget,
                            currency = settings.currency,
                            onBudgetClick = onBudgetClick
                        )
                    }
                }

                if (activeSubs.isNotEmpty()) {
                    item(key = "highlights_row") {
                        DashboardHighlightsRow(
                            mostExpensiveSub = mostExpensiveSub,
                            unusedSubs = unusedSubs,
                            unusedMonthlyTotal = unusedMonthlyTotal,
                            currency = settings.currency,
                            targetCurrency = targetCurrency,
                            onMostExpensiveClick = { sub -> onSubscriptionClick(sub.id) },
                            onUnusedClick = {
                                unusedSubs.firstOrNull()?.let { onSubscriptionClick(it.id) }
                            }
                        )
                    }

                    if (categoryTotals.isNotEmpty()) {
                        item(key = "category_mini_card") {
                            CategoryBreakdownMiniCard(
                                categoryTotals = categoryTotals,
                                monthlyTotal = monthlyTotal,
                                currency = settings.currency,
                                selectedCategory = selectedCategory,
                                onCategorySelected = onCategorySelected
                            )
                        }
                    }
                }

                if (upcoming7Days.isNotEmpty()) {
                    item(key = "upcoming_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PopRibbonHeader(
                                title = "UPCOMING RENEWALS",
                                trailing = {
                                    PopTag(
                                        text = "${upcoming7Days.size} DUE",
                                        containerColor = PopOrange,
                                        contentColor = PopWhite
                                    )
                                }
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(upcoming7Days, key = { "up_${it.id}" }) { sub ->
                                    UpcomingRenewalCard(
                                        subscription = sub,
                                        onClick = { onSubscriptionClick(sub.id) },
                                        onPayNow = { onPayNow(sub) }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "divider_before_subs") {
                    PopDashedDivider()
                }

                item(key = "your_subs_header") {
                    val popColors = PopTheme.colors
                    PopRibbonHeader(
                        title = "YOUR SUBSCRIPTIONS",
                        trailing = {
                            PopTag(
                                text = sortOption.label,
                                containerColor = popColors.surface,
                                contentColor = popColors.ink
                            )
                        }
                    )
                }

                item(key = "search_and_sort") {
                    val popColors = PopTheme.colors
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PopTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = "Search Netflix, Spotify, Canva...",
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = popColors.ink)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search", tint = popColors.ink)
                                    }
                                }
                            },
                            fieldTestTag = "home_search_input",
                            modifier = Modifier.weight(1f)
                        )

                        Box {
                            PopIconSquare(
                                icon = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = "Sort subscriptions",
                                containerColor = PopYellow,
                                size = 54.dp,
                                onClick = { showSortMenu = true },
                                modifier = Modifier.testTag("home_sort_button")
                            )
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                                modifier = Modifier
                                    .background(popColors.surface, RectangleShape)
                                    .border(PopBorderWidth, popColors.border, RectangleShape)
                            ) {
                                SubscriptionSortOption.entries.forEach { option ->
                                    val isCurrent = option == sortOption
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = option.label.uppercase(),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (isCurrent) FontWeight.Black else FontWeight.Bold,
                                                color = if (isCurrent) PopBlack else popColors.ink
                                            )
                                        },
                                        modifier = Modifier.background(
                                            if (isCurrent) PopYellow else popColors.surface
                                        ),
                                        onClick = {
                                            onSortSelected(option)
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "category_chips") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "cat_all") {
                            PopChip(
                                label = "All",
                                selected = selectedCategory == null,
                                selectedColor = PopYellow,
                                onClick = { onCategorySelected(null) }
                            )
                        }
                        items(SubscriptionCategory.entries, key = { it.name }) { category ->
                            PopChip(
                                label = category.label,
                                selected = selectedCategory == category,
                                selectedColor = PopCyan,
                                onClick = {
                                    onCategorySelected(if (selectedCategory == category) null else category)
                                }
                            )
                        }
                    }
                }

                if (allSubs.isEmpty()) {
                    item(key = "empty_all") {
                        EmptySubscriptionsCard(
                            title = "No subscriptions tracked yet",
                            subtitle = "Tap + to add Netflix, Spotify, ChatGPT, gym memberships, or any recurring bill.",
                            actionLabel = "Add First Subscription",
                            onAction = onAddClick
                        )
                    }
                } else if (filteredSubscriptions.isEmpty()) {
                    item(key = "empty_filtered") {
                        EmptySubscriptionsCard(
                            title = "No matches found",
                            subtitle = "Try clearing your search or category filter.",
                            actionLabel = "Clear Filters",
                            onAction = {
                                onSearchChange("")
                                onCategorySelected(null)
                            }
                        )
                    }
                } else {
                    items(filteredSubscriptions, key = { it.id }) { subscription ->
                        SubscriptionRowCard(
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

@Composable
private fun GuestUpgradeBanner(onUpgradeClick: () -> Unit) {
    PopCard(
        containerColor = PopOrange,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PopIconSquare(
                icon = Icons.Rounded.AccountCircle,
                contentDescription = "Guest mode",
                containerColor = PopWhite,
                size = 40.dp,
                shadowOffset = 0.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "GUEST MODE (LOCAL ONLY)",
                    style = MaterialTheme.typography.labelLarge,
                    color = PopWhite
                )
                Text(
                    text = "Link Google or Email to sync across devices.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PopWhite
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            PopButton(
                text = "Sync",
                onClick = onUpgradeClick,
                containerColor = PopYellow,
                showArrow = true,
                shadowOffset = 3.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier.width(96.dp),
                testTag = "guest_upgrade_button"
            )
        }
    }
}

@Composable
private fun BudgetProgressCard(
    monthlyTotal: Double,
    budget: Double,
    currency: String,
    onBudgetClick: () -> Unit
) {
    val popColors = PopTheme.colors
    val ratio = if (budget > 0.0) (monthlyTotal / budget).toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = ratio.coerceIn(0f, 1f),
        animationSpec = tween(550),
        label = "budget_progress"
    )
    val overBudget = budget > 0.0 && monthlyTotal > budget
    val cardInk = if (overBudget) PopBlack else popColors.ink

    PopCard(
        containerColor = if (overBudget) PopPink else popColors.surface,
        contentPadding = PaddingValues(14.dp),
        onClick = onBudgetClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (overBudget) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = "Budget exceeded",
                        tint = PopBlack,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = if (overBudget) "OVER MONTHLY CAP!" else "MONTHLY BUDGET CAP",
                    style = MaterialTheme.typography.labelMedium,
                    color = cardInk
                )
            }
            Text(
                text = "${DateAndCurrencyUtils.formatMoney(monthlyTotal, currency)} / ${DateAndCurrencyUtils.formatMoney(budget, currency)}",
                style = MaterialTheme.typography.labelMedium,
                color = cardInk
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .background(if (overBudget) PopCream else popColors.surfaceMuted, RectangleShape)
                .border(PopBorderWidth, popColors.border, RectangleShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress.coerceAtLeast(0.02f))
                    .fillMaxHeight()
                    .background(if (overBudget) PopOrange else if (ratio > 0.85f) PopYellow else PopLime)
            )
        }
    }
}

@Composable
private fun UpcomingRenewalCard(
    subscription: Subscription,
    onClick: () -> Unit,
    onPayNow: () -> Unit
) {
    val popColors = PopTheme.colors
    PopCard(
        modifier = Modifier.width(198.dp),
        containerColor = popColors.surface,
        contentPadding = PaddingValues(12.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ServiceAvatar(subscription = subscription, size = 38.dp)
            PopTag(
                text = DateAndCurrencyUtils.formatDaysLeftBadge(subscription),
                containerColor = PopYellow,
                contentColor = PopBlack
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = subscription.name,
            style = MaterialTheme.typography.titleMedium,
            color = popColors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = DateAndCurrencyUtils.formatMoney(subscription.price, subscription.currency),
            style = MaterialTheme.typography.headlineMedium,
            color = popColors.ink
        )
        Spacer(modifier = Modifier.height(10.dp))
        PopButton(
            text = "Pay Now",
            onClick = onPayNow,
            containerColor = PopLime,
            shadowOffset = 3.dp,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun NotificationPermissionBanner(
    onEnable: () -> Unit,
    onDismiss: () -> Unit
) {
    val popColors = PopTheme.colors
    PopCard(
        containerColor = PopCyan,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PopIconSquare(
                icon = Icons.Rounded.NotificationsActive,
                contentDescription = "Notifications",
                containerColor = PopWhite,
                iconTint = PopBlack,
                size = 40.dp,
                shadowOffset = 0.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ENABLE RENEWAL ALERTS",
                    style = MaterialTheme.typography.labelLarge,
                    color = PopBlack
                )
                Text(
                    text = "Get 3-day, 1-day, and day-of reminders before charges hit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PopBlack
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PopButton(
                text = "Later",
                onClick = onDismiss,
                containerColor = popColors.surface,
                contentColor = popColors.ink,
                showArrow = false,
                shadowOffset = 3.dp,
                contentPadding = PaddingValues(vertical = 8.dp),
                modifier = Modifier.weight(1f)
            )
            PopButton(
                text = "Allow",
                onClick = onEnable,
                containerColor = PopYellow,
                shadowOffset = 3.dp,
                contentPadding = PaddingValues(vertical = 8.dp),
                modifier = Modifier.weight(1f),
                testTag = "home_enable_notifications_button"
            )
        }
    }
}

@Composable
private fun DashboardHighlightsRow(
    mostExpensiveSub: Subscription?,
    unusedSubs: List<Subscription>,
    unusedMonthlyTotal: Double,
    currency: String,
    targetCurrency: com.example.domain.model.CurrencyCode,
    onMostExpensiveClick: (Subscription) -> Unit,
    onUnusedClick: () -> Unit
) {
    val popColors = PopTheme.colors
    val hasUnused = unusedSubs.isNotEmpty()
    val unusedInk = if (hasUnused) PopBlack else popColors.ink

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PopCard(
            modifier = Modifier
                .weight(1f)
                .testTag("highlight_most_expensive"),
            containerColor = popColors.surface,
            contentPadding = PaddingValues(12.dp),
            onClick = if (mostExpensiveSub != null) {
                { onMostExpensiveClick(mostExpensiveSub) }
            } else null
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PopIconSquare(
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    contentDescription = "Most expensive",
                    containerColor = PopYellow,
                    size = 28.dp,
                    shadowOffset = 0.dp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "TOP BURN",
                    style = MaterialTheme.typography.labelSmall,
                    color = popColors.ink
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (mostExpensiveSub != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ServiceAvatar(subscription = mostExpensiveSub, size = 28.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = mostExpensiveSub.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = popColors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                val convertedMonthly = DateAndCurrencyUtils.monthlyEquivalentIn(mostExpensiveSub, targetCurrency)
                Text(
                    text = "${DateAndCurrencyUtils.formatMoney(convertedMonthly, currency)}/mo",
                    style = MaterialTheme.typography.titleMedium,
                    color = popColors.ink
                )
            }
        }

        PopCard(
            modifier = Modifier
                .weight(1f)
                .testTag("highlight_unused"),
            containerColor = if (hasUnused) PopPink else popColors.surfaceMuted,
            contentPadding = PaddingValues(12.dp),
            onClick = if (hasUnused) onUnusedClick else null
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PopIconSquare(
                    icon = Icons.Rounded.PauseCircleOutline,
                    contentDescription = "Unused plans",
                    containerColor = PopWhite,
                    iconTint = PopBlack,
                    size = 28.dp,
                    shadowOffset = 0.dp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "UNUSED PLANS",
                    style = MaterialTheme.typography.labelSmall,
                    color = unusedInk
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (hasUnused) {
                Text(
                    text = "${unusedSubs.size} FLAGGED",
                    style = MaterialTheme.typography.titleSmall,
                    color = PopBlack,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${DateAndCurrencyUtils.formatMoney(unusedMonthlyTotal, currency)}/mo idle",
                    style = MaterialTheme.typography.titleMedium,
                    color = PopBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = "0 FLAGGED",
                    style = MaterialTheme.typography.titleSmall,
                    color = unusedInk
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "All actively used",
                    style = MaterialTheme.typography.bodySmall,
                    color = unusedInk
                )
            }
        }
    }
}

@Composable
private fun CategoryBreakdownMiniCard(
    categoryTotals: List<Map.Entry<SubscriptionCategory, Double>>,
    monthlyTotal: Double,
    currency: String,
    selectedCategory: SubscriptionCategory?,
    onCategorySelected: (SubscriptionCategory?) -> Unit
) {
    val popColors = PopTheme.colors
    val palette = listOf(PopYellow, PopCyan, PopLime, PopOrange, PopPink, PopBlue)

    PopCard(
        modifier = Modifier.testTag("dashboard_category_breakdown"),
        containerColor = popColors.surface,
        contentPadding = PaddingValues(14.dp)
    ) {
        Text(
            text = "CATEGORY BREAKDOWN",
            style = MaterialTheme.typography.labelLarge,
            color = popColors.ink
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (monthlyTotal > 0.0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .border(PopBorderWidth, popColors.border, RectangleShape)
            ) {
                categoryTotals.forEachIndexed { index, entry ->
                    val weight = (entry.value / monthlyTotal).toFloat().coerceAtLeast(0.06f)
                    Box(
                        modifier = Modifier
                            .weight(weight)
                            .fillMaxHeight()
                            .background(palette[index % palette.size])
                    )
                    if (index < categoryTotals.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(popColors.border)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        categoryTotals.forEachIndexed { index, (cat, amount) ->
            val color = palette[index % palette.size]
            val pct = if (monthlyTotal > 0.0) ((amount / monthlyTotal) * 100).toInt() else 0
            val isSelected = selectedCategory == cat
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isSelected) PopYellow.copy(alpha = 0.28f) else popColors.surface)
                    .clickable { onCategorySelected(if (isSelected) null else cat) }
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(color, RectangleShape)
                        .border(2.dp, popColors.border, RectangleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = cat.label.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                    color = popColors.ink,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$pct% · ${DateAndCurrencyUtils.formatMoney(amount, currency)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = popColors.ink
                )
            }
        }
    }
}
