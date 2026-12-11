package com.example.ui.components

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.CachePolicy
import coil.request.ImageRequest
import androidx.compose.ui.res.painterResource
import com.example.data.repository.OfficialBrandCatalog
import com.example.data.repository.ServiceCatalogRepository
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionStatus
import com.example.ui.theme.PopBlack
import com.example.ui.theme.PopCreamMuted
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopTheme
import com.example.ui.theme.PopWhite
import com.example.ui.theme.PopYellow
import com.example.util.DateAndCurrencyUtils

@Composable
fun BrandLogoBox(
    name: String,
    logoUrl: String,
    domain: String,
    brandColor: Color,
    size: Dp = 46.dp,
    logoKey: String = "",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val popColors = PopTheme.colors
    val brandDrawableRes = OfficialBrandCatalog.brandDrawableFor(
        logoKey = logoKey,
        name = name,
        domain = domain
    )
    val sanitizedLogoUrl = when {
        logoUrl.contains("cdn.simpleicons.org/", ignoreCase = true) &&
            logoUrl.endsWith("/FFFFFF", ignoreCase = true) ->
            logoUrl.removeSuffix("FFFFFF") + "111111"
        else -> logoUrl
    }
    val faviconFallback = if (domain.isNotBlank()) ServiceCatalogRepository.faviconLogoUrl(domain) else ""
    val primaryUrl = sanitizedLogoUrl.ifBlank { faviconFallback }
    val initial = name.trim().take(1).uppercase().ifBlank { "S" }

    Box(
        modifier = modifier
            .size(size)
            .background(PopWhite, RectangleShape)
            .border(PopBorderWidth, popColors.border, RectangleShape),
        contentAlignment = Alignment.Center
    ) {
        if (brandDrawableRes != null) {
            Image(
                painter = painterResource(id = brandDrawableRes),
                contentDescription = "$name original logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding((size * 0.13f).coerceAtLeast(4.dp))
            )
        } else if (primaryUrl.isBlank()) {
            LetterBrandFallback(initial = initial, brandColor = brandColor, size = size)
        } else {
            val painter = rememberAsyncImagePainter(
                model = ImageRequest.Builder(context)
                    .data(primaryUrl)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .crossfade(true)
                    .build()
            )
            when (painter.state) {
                is AsyncImagePainter.State.Error -> {
                    if (faviconFallback.isNotBlank() && faviconFallback != primaryUrl) {
                        val fallbackPainter = rememberAsyncImagePainter(
                            model = ImageRequest.Builder(context)
                                .data(faviconFallback)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .crossfade(true)
                                .build()
                        )
                        if (fallbackPainter.state is AsyncImagePainter.State.Success) {
                            Image(
                                painter = fallbackPainter,
                                contentDescription = "$name logo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                            )
                        } else {
                            LetterBrandFallback(initial = initial, brandColor = brandColor, size = size)
                        }
                    } else {
                        LetterBrandFallback(initial = initial, brandColor = brandColor, size = size)
                    }
                }
                is AsyncImagePainter.State.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(PopCreamMuted)
                    ) {
                        LetterBrandFallback(initial = initial, brandColor = brandColor, size = size)
                    }
                }
                else -> {
                    Image(
                        painter = painter,
                        contentDescription = "$name logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LetterBrandFallback(
    initial: String,
    brandColor: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val fillColor = if (brandColor == PopBlack) PopYellow else brandColor
    val textColor = popContrastInk(fillColor)
    Box(
        modifier = modifier
            .size(size)
            .background(fillColor, RectangleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            color = textColor
        )
    }
}

@Composable
fun ServiceAvatar(
    subscription: Subscription,
    size: Dp = 46.dp
) {
    val catalogMatch = OfficialBrandCatalog.findBySubscription(subscription)
    val badgeColor = catalogMatch?.brandColor ?: OfficialBrandCatalog.badgeColorFor(subscription)
    val resolvedLogoUrl = subscription.logoUrl.ifBlank { catalogMatch?.logoUrl.orEmpty() }
    val resolvedDomain = subscription.domain.ifBlank { catalogMatch?.domain.orEmpty() }
    val resolvedKey = subscription.logoKey.ifBlank { catalogMatch?.id.orEmpty() }

    BrandLogoBox(
        name = subscription.name,
        logoUrl = resolvedLogoUrl,
        domain = resolvedDomain,
        brandColor = badgeColor,
        size = size,
        logoKey = resolvedKey
    )
}

@Composable
fun SubscriptionRowCard(
    subscription: Subscription,
    onClick: () -> Unit,
    onPayNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val popColors = PopTheme.colors
    val targetMillis = if (subscription.isTrial && (subscription.trialEndDateMillis ?: 0L) > 0L) {
        subscription.trialEndDateMillis!!
    } else {
        subscription.nextRenewalDateMillis
    }
    val daysLeft = DateAndCurrencyUtils.daysUntil(targetMillis)
    val badgeText = when {
        subscription.statusEnum != SubscriptionStatus.ACTIVE -> subscription.statusEnum.label
        subscription.isTrial -> "TRIAL · ${DateAndCurrencyUtils.formatDaysLeftBadge(subscription)}"
        else -> DateAndCurrencyUtils.formatDaysLeftBadge(subscription)
    }

    val isInactive = subscription.statusEnum != SubscriptionStatus.ACTIVE
    val badgeBg = when {
        isInactive -> popColors.surfaceMuted
        daysLeft <= 0L -> PopPink
        daysLeft <= 3L || subscription.isTrial -> PopOrange
        else -> PopLime
    }
    val badgeFg = if (isInactive) popColors.ink else popContrastInk(badgeBg)

    PopCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("subscription_card_${subscription.id}"),
        containerColor = popColors.surface,
        contentPadding = PaddingValues(14.dp),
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
                    style = MaterialTheme.typography.titleMedium,
                    color = popColors.ink,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PopTag(
                        text = badgeText,
                        containerColor = badgeBg,
                        contentColor = badgeFg
                    )
                    if (subscription.isUnused) {
                        PopTag(
                            text = "UNUSED",
                            containerColor = PopYellow,
                            contentColor = PopBlack
                        )
                    }
                }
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
            Spacer(modifier = Modifier.width(8.dp))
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
            if (subscription.statusEnum == SubscriptionStatus.ACTIVE) {
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.padding(end = 3.dp, bottom = 3.dp)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .offset(x = 3.dp, y = 3.dp)
                            .background(popColors.shadow)
                    )
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .minimumInteractiveComponentSize()
                            .background(PopYellow, RectangleShape)
                            .border(PopBorderWidth, popColors.border, RectangleShape)
                            .testTag("quick_pay_${subscription.id}")
                            .clickable(onClick = onPayNow),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Pay ${subscription.name}",
                            tint = PopBlack,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptySubscriptionsCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val popColors = PopTheme.colors
    PopCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = popColors.surface,
        contentPadding = PaddingValues(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PopIconSquare(
                icon = Icons.Rounded.Subscriptions,
                contentDescription = null,
                containerColor = PopYellow,
                size = 56.dp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = popColors.ink
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = popColors.inkMuted
            )
            Spacer(modifier = Modifier.height(18.dp))
            PopButton(
                text = actionLabel,
                onClick = onAction,
                containerColor = PopLime,
                testTag = "empty_state_action_button"
            )
        }
    }
}

@Composable
fun ErrorStateCard(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    PopCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = PopPink,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PopIconSquare(
                icon = Icons.Rounded.ErrorOutline,
                contentDescription = "Error",
                containerColor = PopWhite,
                iconTint = PopBlack,
                size = 36.dp,
                shadowOffset = 0.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "SOMETHING WENT WRONG",
                style = MaterialTheme.typography.labelLarge,
                color = PopBlack
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = PopBlack
        )
        if (onRetry != null) {
            Spacer(modifier = Modifier.height(14.dp))
            PopButton(
                text = "Retry",
                onClick = onRetry,
                containerColor = PopYellow
            )
        }
    }
}
