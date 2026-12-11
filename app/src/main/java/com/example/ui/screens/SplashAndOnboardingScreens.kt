package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CatalogService
import com.example.domain.model.CurrencyCode
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionStatus
import com.example.ui.components.BrandLogoBox
import com.example.ui.components.DotGridBackground
import com.example.ui.components.PopBorderWidth
import com.example.ui.components.PopButton
import com.example.ui.components.PopCard
import com.example.ui.components.PopIconSquare
import com.example.ui.components.PopRibbonHeader
import com.example.ui.components.PopShadowOffset
import com.example.ui.components.PopTag
import com.example.ui.theme.PopBlack
import com.example.ui.theme.PopCyan
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopTheme
import com.example.ui.theme.PopYellow
import com.example.util.DateAndCurrencyUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val popColors = PopTheme.colors
    val scale = remember { Animatable(0.84f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, tween(550)) }
        launch { alpha.animateTo(1f, tween(550)) }
        delay(1250L)
        onFinished()
    }

    DotGridBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .scale(scale.value)
                    .alpha(alpha.value)
            ) {
                Box(modifier = Modifier.padding(end = PopShadowOffset, bottom = PopShadowOffset)) {
                    Box(
                        modifier = Modifier
                            .size(104.dp)
                            .offset(x = PopShadowOffset, y = PopShadowOffset)
                            .background(popColors.shadow)
                    )
                    Image(
                        painter = painterResource(id = R.drawable.img_sub0_logo),
                        contentDescription = "SUB0 Logo",
                        modifier = Modifier
                            .size(104.dp)
                            .border(PopBorderWidth, popColors.border, RectangleShape),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(modifier = Modifier.height(22.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "SUB0",
                        style = MaterialTheme.typography.displayLarge,
                        color = popColors.ink
                    )
                    PopTag(
                        text = "CTRL",
                        containerColor = PopOrange,
                        contentColor = PopBlack
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                PopTag(
                    text = "ALL YOUR SUBSCRIPTIONS. ONE CONTROL.",
                    containerColor = popColors.ribbonBg,
                    contentColor = popColors.ribbonText
                )
            }
        }
    }
}

private data class OnboardingSlide(
    val title: String,
    val subtitle: String,
    val imageRes: Int,
    val accent: Color
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val slides = remember {
        listOf(
            OnboardingSlide(
                title = "Track Every Renewal",
                subtitle = "See monthly & yearly spend, active trials, and upcoming charges across every app in one bold view.",
                imageRes = R.drawable.img_onboarding_track,
                accent = PopYellow
            ),
            OnboardingSlide(
                title = "Pay in One UPI Tap",
                subtitle = "SUB0 never touches your money. Launch GPay, PhonePe, or Paytm prefilled—and auto-log every renewal.",
                imageRes = R.drawable.img_onboarding_pay,
                accent = PopCyan
            ),
            OnboardingSlide(
                title = "Save With AI Control",
                subtitle = "Set monthly budget caps, receive 1–3 day smart reminders, and let Gemini spot unused plans to cut.",
                imageRes = R.drawable.img_onboarding_save,
                accent = PopLime
            )
        )
    }

    val popColors = PopTheme.colors
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()

    DotGridBackground {
        Scaffold(
            containerColor = Color.Transparent
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "SUB0",
                            style = MaterialTheme.typography.headlineLarge,
                            color = popColors.ink
                        )
                        PopTag(
                            text = "0${pagerState.currentPage + 1}/0${slides.size}",
                            containerColor = PopOrange,
                            contentColor = PopBlack
                        )
                    }
                    TextButton(
                        onClick = onFinish,
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text("SKIP", style = MaterialTheme.typography.labelLarge, color = popColors.ink)
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f)
                ) { page ->
                    val slide = slides[page]
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(modifier = Modifier.padding(end = PopShadowOffset, bottom = PopShadowOffset)) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = PopShadowOffset, y = PopShadowOffset)
                                    .background(popColors.shadow)
                            )
                            Image(
                                painter = painterResource(id = slide.imageRes),
                                contentDescription = slide.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(240.dp)
                                    .border(PopBorderWidth, popColors.border, RectangleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        PopCard(
                            containerColor = slide.accent,
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Text(
                                text = slide.title.uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = PopBlack,
                                textAlign = TextAlign.Start
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = slide.subtitle,
                                style = MaterialTheme.typography.bodyLarge,
                                color = PopBlack
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(slides.size) { index ->
                        val selected = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(10.dp)
                                .width(if (selected) 30.dp else 10.dp)
                                .background(if (selected) PopYellow else popColors.surface, RectangleShape)
                                .border(2.dp, popColors.border, RectangleShape)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                PopButton(
                    text = if (pagerState.currentPage == slides.lastIndex) "Get Started" else "Continue",
                    leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                    containerColor = slides[pagerState.currentPage].accent,
                    onClick = {
                        if (pagerState.currentPage < slides.lastIndex) {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        } else {
                            onFinish()
                        }
                    },
                    testTag = "onboarding_next_button"
                )
            }
        }
    }
}

@Composable
fun OnboardingQuickPickScreen(
    catalogServices: List<CatalogService>,
    onConfirmSelection: (List<Subscription>) -> Unit,
    onSkip: () -> Unit
) {
    val popColors = PopTheme.colors
    val selectedIds = remember { mutableStateListOf<String>() }
    var isSaving by remember { mutableStateOf(false) }

    DotGridBackground {
        Scaffold(
            containerColor = Color.Transparent
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PopRibbonHeader(
                        title = "QUICK PICK",
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onSkip,
                        enabled = !isSaving,
                        modifier = Modifier.testTag("quick_pick_skip_button")
                    ) {
                        Text("SKIP", style = MaterialTheme.typography.labelLarge, color = popColors.ink)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap the subscriptions you already use to build your dashboard in seconds.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = popColors.ink
                )
                Spacer(modifier = Modifier.height(14.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(catalogServices, key = { it.id }) { service ->
                        val isSelected = selectedIds.contains(service.id)
                        QuickPickTile(
                            service = service,
                            selected = isSelected,
                            onToggle = {
                                if (isSelected) selectedIds.remove(service.id)
                                else selectedIds.add(service.id)
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                PopButton(
                    text = if (selectedIds.isEmpty()) "Continue to Dashboard"
                    else "Add ${selectedIds.size} Subscription${if (selectedIds.size > 1) "s" else ""}",
                    containerColor = PopLime,
                    isLoading = isSaving,
                    enabled = !isSaving,
                    onClick = {
                        if (selectedIds.isEmpty()) {
                            onSkip()
                        } else {
                            isSaving = true
                            val now = System.currentTimeMillis()
                            val subs = catalogServices
                                .filter { selectedIds.contains(it.id) }
                                .map { service ->
                                    val defaultPlan = service.plans.firstOrNull()
                                    val cycle = defaultPlan?.billingCycleEnum ?: service.defaultCycleEnum
                                    val price = defaultPlan?.priceInr ?: service.defaultPriceInr
                                    Subscription(
                                        name = service.name,
                                        category = service.categoryEnum.name,
                                        price = price,
                                        currency = CurrencyCode.INR.name,
                                        billingCycle = cycle.name,
                                        startDateMillis = now,
                                        nextRenewalDateMillis = DateAndCurrencyUtils.computeInitialNextRenewal(
                                            now,
                                            cycle
                                        ),
                                        isTrial = false,
                                        upiId = service.upiId,
                                        cancelUrl = service.cancelUrl,
                                        paymentUrl = service.paymentUrl,
                                        domain = service.domain,
                                        logoUrl = service.logoUrl,
                                        logoKey = service.id,
                                        planName = defaultPlan?.planName.orEmpty(),
                                        notes = "",
                                        status = SubscriptionStatus.ACTIVE.name
                                    )
                                }
                            onConfirmSelection(subs)
                        }
                    },
                    testTag = "quick_pick_confirm_button"
                )
            }
        }
    }
}

@Composable
private fun QuickPickTile(
    service: CatalogService,
    selected: Boolean,
    onToggle: () -> Unit
) {
    val popColors = PopTheme.colors
    PopCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quick_pick_${service.id}"),
        containerColor = if (selected) PopYellow else popColors.surface,
        contentPadding = PaddingValues(12.dp),
        onClick = onToggle
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrandLogoBox(
                name = service.name,
                logoUrl = service.logoUrl,
                domain = service.domain,
                brandColor = service.brandColor,
                size = 38.dp,
                logoKey = service.id
            )
            if (selected) {
                PopIconSquare(
                    icon = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    containerColor = PopLime,
                    size = 28.dp,
                    shadowOffset = 0.dp
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = service.name,
            style = MaterialTheme.typography.titleMedium,
            color = if (selected) PopBlack else popColors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${DateAndCurrencyUtils.formatMoney(service.defaultPriceInr, CurrencyCode.INR)}${service.defaultCycleEnum.shortLabel.uppercase()}",
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) PopBlack.copy(alpha = 0.78f) else popColors.inkMuted
        )
    }
}
