package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.Payment
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionCategory
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.UiState
import com.example.domain.model.UserSettings
import com.example.ui.components.EmptySubscriptionsCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.PopBorderWidth
import com.example.ui.components.PopCard
import com.example.ui.components.PopDashedDivider
import com.example.ui.components.PopIconSquare
import com.example.ui.components.PopRibbonHeader
import com.example.ui.components.PopTag
import com.example.ui.components.ServiceAvatar
import com.example.ui.components.StatCard
import com.example.ui.theme.PopBlack
import com.example.ui.theme.PopBlue
import com.example.ui.theme.PopCyan
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopTeal
import com.example.ui.theme.PopTheme
import com.example.ui.theme.PopWhite
import com.example.ui.theme.PopYellow
import com.example.util.DateAndCurrencyUtils

@Composable
fun AnalyticsScreen(
    subscriptionsState: UiState<List<Subscription>>,
    paymentsState: UiState<List<Payment>>,
    settings: UserSettings,
    onAddClick: () -> Unit,
    onSubscriptionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    when (subscriptionsState) {
        is UiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            PopCard(containerColor = PopYellow, contentPadding = PaddingValues(24.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = PopBlack, strokeWidth = 3.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("COMPUTING ANALYTICS...", style = MaterialTheme.typography.labelLarge, color = PopBlack)
                }
            }
        }
        is UiState.Error -> Column(modifier.fillMaxSize().padding(16.dp)) {
            ErrorStateCard(message = subscriptionsState.message)
        }
        is UiState.Success -> {
            val targetCurrency = settings.currencyEnum
            val activeSubs = remember(subscriptionsState.data) {
                subscriptionsState.data.filter { it.statusEnum == SubscriptionStatus.ACTIVE }
            }
            val payments = (paymentsState as? UiState.Success)?.data.orEmpty()

            if (activeSubs.isEmpty()) {
                Column(modifier.fillMaxSize().padding(16.dp)) {
                    EmptySubscriptionsCard(
                        title = "No spend data yet",
                        subtitle = "Add your active subscriptions to unlock category charts and 6-month spend trends.",
                        actionLabel = "Add Subscription",
                        onAction = onAddClick
                    )
                }
                return
            }

            val monthlyTotal = remember(activeSubs, targetCurrency) {
                activeSubs.sumOf { DateAndCurrencyUtils.monthlyEquivalentIn(it, targetCurrency) }
            }
            val yearlyTotal = remember(activeSubs, targetCurrency) {
                activeSubs.sumOf { DateAndCurrencyUtils.yearlyEquivalentIn(it, targetCurrency) }
            }
            val categoryBreakdown = remember(activeSubs, targetCurrency) {
                activeSubs.groupBy { it.categoryEnum }
                    .mapValues { (_, list) ->
                        list.sumOf { DateAndCurrencyUtils.monthlyEquivalentIn(it, targetCurrency) }
                    }
                    .entries
                    .filter { it.value > 0.0 }
                    .sortedByDescending { it.value }
            }
            val trendPoints = remember(activeSubs, payments, targetCurrency) {
                DateAndCurrencyUtils.computeSixMonthTrend(activeSubs, payments, targetCurrency)
            }
            val topExpensive = remember(activeSubs, targetCurrency) {
                activeSubs.sortedByDescending { DateAndCurrencyUtils.monthlyEquivalentIn(it, targetCurrency) }.take(5)
            }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "analytics_ribbon") {
                    val popColors = PopTheme.colors
                    PopRibbonHeader(
                        title = "SPEND ANALYTICS",
                        trailing = {
                            PopTag(
                                text = settings.currency,
                                containerColor = popColors.surface,
                                contentColor = popColors.ink
                            )
                        }
                    )
                }

                item(key = "analytics_summary_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            label = "Monthly Total",
                            value = DateAndCurrencyUtils.formatMoney(monthlyTotal, settings.currency),
                            subtitle = "${activeSubs.size} Active Plans",
                            containerColor = PopYellow,
                            icon = Icons.Rounded.Payments,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            label = "Yearly Run",
                            value = DateAndCurrencyUtils.formatMoney(yearlyTotal, settings.currency),
                            subtitle = "Annualized",
                            containerColor = PopCyan,
                            icon = Icons.Rounded.CalendarMonth,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (paymentsState is UiState.Loading || paymentsState is UiState.Error) {
                    item(key = "payments_status_notice") {
                        val popColors = PopTheme.colors
                        val isErr = paymentsState is UiState.Error
                        PopCard(
                            containerColor = if (isErr) PopPink else popColors.surfaceMuted,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PopIconSquare(
                                    icon = Icons.Rounded.Info,
                                    contentDescription = "Payment history notice",
                                    containerColor = PopWhite,
                                    iconTint = PopBlack,
                                    size = 32.dp,
                                    shadowOffset = 0.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (paymentsState is UiState.Error) {
                                        "Could not sync payment logs (${paymentsState.message}). Showing estimated baseline trend."
                                    } else {
                                        "Syncing payment logs for historical spend accuracy..."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isErr) PopBlack else popColors.ink
                                )
                            }
                        }
                    }
                }

                item(key = "donut_chart_card") {
                    CategoryDonutChartCard(
                        breakdown = categoryBreakdown,
                        totalMonthly = monthlyTotal,
                        currency = settings.currency
                    )
                }

                item(key = "six_month_trend_card") {
                    SixMonthTrendBarCard(
                        points = trendPoints,
                        currency = settings.currency
                    )
                }

                item(key = "most_expensive_ribbon") {
                    PopRibbonHeader(title = "MOST EXPENSIVE")
                }

                items(topExpensive, key = { "exp_${it.id}" }) { sub ->
                    val popColors = PopTheme.colors
                    val normalizedMonthly = DateAndCurrencyUtils.monthlyEquivalentIn(sub, targetCurrency)
                    PopCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = popColors.surface,
                        contentPadding = PaddingValues(14.dp),
                        onClick = { onSubscriptionClick(sub.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ServiceAvatar(subscription = sub, size = 42.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sub.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = popColors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${sub.categoryEnum.label.uppercase()} · ${sub.billingCycleEnum.label.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = popColors.inkMuted
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = DateAndCurrencyUtils.formatMoney(normalizedMonthly, settings.currency),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = popColors.ink
                                )
                                Text(
                                    text = "PER MONTH",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = popColors.inkMuted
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
private fun CategoryDonutChartCard(
    breakdown: List<Map.Entry<SubscriptionCategory, Double>>,
    totalMonthly: Double,
    currency: String
) {
    val popColors = PopTheme.colors
    val palette = listOf(
        PopYellow,
        PopCyan,
        PopLime,
        PopOrange,
        PopPink,
        PopBlue,
        PopTeal,
        popColors.surfaceMuted
    )
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val sweepScale by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(650),
        label = "donut_sweep"
    )

    PopCard(containerColor = popColors.surface, contentPadding = PaddingValues(16.dp)) {
        Text("SPEND BY CATEGORY", style = MaterialTheme.typography.labelLarge, color = popColors.ink)
        Spacer(modifier = Modifier.height(6.dp))
        PopDashedDivider()
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(152.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    val strokePx = 24.dp.toPx()
                    val ringStroke = 2.dp.toPx()
                    var startAngle = -90f
                    breakdown.forEachIndexed { index, entry ->
                        val fraction = if (totalMonthly > 0.0) (entry.value / totalMonthly).toFloat() else 0f
                        val sweep = fraction * 360f * sweepScale
                        if (sweep > 0.5f) {
                            drawArc(
                                color = popColors.border,
                                startAngle = startAngle,
                                sweepAngle = sweep.coerceAtLeast(1f),
                                useCenter = false,
                                style = Stroke(width = strokePx + ringStroke * 2f, cap = StrokeCap.Butt)
                            )
                            drawArc(
                                color = palette[index % palette.size],
                                startAngle = startAngle,
                                sweepAngle = (sweep - 2.5f).coerceAtLeast(1f),
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                            )
                        }
                        startAngle += sweep
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("MONTHLY", style = MaterialTheme.typography.labelSmall, color = popColors.inkMuted)
                    Text(
                        DateAndCurrencyUtils.formatMoney(totalMonthly, currency),
                        style = MaterialTheme.typography.titleSmall,
                        color = popColors.ink
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                breakdown.forEachIndexed { index, entry ->
                    val pct = if (totalMonthly > 0.0) ((entry.value / totalMonthly) * 100).toInt() else 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(palette[index % palette.size], RectangleShape)
                                .border(2.dp, popColors.border, RectangleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = entry.key.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = popColors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelMedium,
                            color = popColors.ink
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SixMonthTrendBarCard(
    points: List<DateAndCurrencyUtils.MonthlyTrendPoint>,
    currency: String
) {
    val popColors = PopTheme.colors
    var selectedIdx by remember(points) { mutableIntStateOf(points.lastIndex.coerceAtLeast(0)) }
    val maxVal = remember(points) { points.maxOfOrNull { it.amount }?.coerceAtLeast(1.0) ?: 1.0 }

    PopCard(containerColor = popColors.surface, contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("6-MONTH TREND", style = MaterialTheme.typography.labelLarge, color = popColors.ink)
            if (points.isNotEmpty()) {
                val safeIdx = selectedIdx.coerceIn(0, points.lastIndex)
                val active = points[safeIdx]
                PopTag(
                    text = "${active.monthLabel}: ${DateAndCurrencyUtils.formatMoney(active.amount, currency)}",
                    containerColor = PopYellow,
                    contentColor = PopBlack
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            if (points.isEmpty()) return@Canvas
            val baselineY = size.height - 2.dp.toPx()
            drawLine(
                color = popColors.border.copy(alpha = 0.4f),
                start = Offset(0f, baselineY / 2f),
                end = Offset(size.width, baselineY / 2f),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
            )
            drawLine(
                color = popColors.border,
                start = Offset(0f, baselineY),
                end = Offset(size.width, baselineY),
                strokeWidth = 2.5.dp.toPx()
            )
            val slotWidth = size.width / points.size
            val barWidth = slotWidth * 0.56f
            val chartHeight = baselineY - 4.dp.toPx()
            points.forEachIndexed { idx, pt ->
                val ratio = (pt.amount / maxVal).toFloat().coerceIn(0.08f, 1f)
                val barHeight = chartHeight * ratio
                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                val y = baselineY - barHeight
                val fill = if (idx == selectedIdx) PopOrange else PopYellow
                drawRect(
                    color = fill,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight)
                )
                drawRect(
                    color = popColors.border,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    style = Stroke(width = PopBorderWidth.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            points.forEachIndexed { idx, pt ->
                val isSelected = idx == selectedIdx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (isSelected) popColors.ribbonBg else popColors.surfaceMuted, RectangleShape)
                        .border(2.dp, if (isSelected) popColors.ribbonBorder else popColors.border, RectangleShape)
                        .clickable { selectedIdx = idx }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pt.monthLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) popColors.ribbonText else popColors.ink
                    )
                }
            }
        }
    }
}
