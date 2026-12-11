package com.example.ui.screens

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.repository.ServiceCatalogRepository
import com.example.domain.model.BillingCycle
import com.example.domain.model.CatalogService
import com.example.domain.model.CurrencyCode
import com.example.domain.model.PaymentMethod
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionCategory
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.UserSettings
import com.example.ui.components.BrandLogoBox
import com.example.ui.components.DotGridBackground
import com.example.ui.components.PopBorderWidth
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
import com.example.util.DateAndCurrencyUtils
import com.example.util.UpiIntentHelper
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
fun AddEditSubscriptionScreen(
    existingSubscription: Subscription?,
    catalogServices: List<CatalogService>,
    settings: UserSettings,
    onSave: (Subscription) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isEditing = existingSubscription != null
    val stateKey = existingSubscription?.id ?: "new_subscription"

    var serviceSearchQuery by rememberSaveable(stateKey) { mutableStateOf("") }
    var isCustomService by rememberSaveable(stateKey) {
        mutableStateOf(existingSubscription != null && existingSubscription.logoKey.isBlank())
    }
    var selectedServiceId by rememberSaveable(stateKey) {
        mutableStateOf(
            existingSubscription?.let { sub ->
                catalogServices.firstOrNull {
                    it.id == sub.logoKey || it.domain.equals(sub.domain, ignoreCase = true)
                }?.id
            }
        )
    }

    var name by rememberSaveable(stateKey) { mutableStateOf(existingSubscription?.name.orEmpty()) }
    var domain by rememberSaveable(stateKey) { mutableStateOf(existingSubscription?.domain.orEmpty()) }
    var logoUrl by rememberSaveable(stateKey) { mutableStateOf(existingSubscription?.logoUrl.orEmpty()) }
    var logoKey by rememberSaveable(stateKey) { mutableStateOf(existingSubscription?.logoKey.orEmpty()) }
    var planName by rememberSaveable(stateKey) { mutableStateOf(existingSubscription?.planName.orEmpty()) }
    var categoryName by rememberSaveable(stateKey) {
        mutableStateOf((existingSubscription?.categoryEnum ?: SubscriptionCategory.STREAMING).name)
    }
    var priceText by rememberSaveable(stateKey) {
        mutableStateOf(existingSubscription?.price?.let { DateAndCurrencyUtils.formatEditablePrice(it) }.orEmpty())
    }
    var currencyName by rememberSaveable(stateKey) {
        mutableStateOf((existingSubscription?.currencyEnum ?: settings.currencyEnum).name)
    }
    var billingCycleName by rememberSaveable(stateKey) {
        mutableStateOf((existingSubscription?.billingCycleEnum ?: BillingCycle.MONTHLY).name)
    }
    var startDateMillis by rememberSaveable(stateKey) {
        mutableLongStateOf(existingSubscription?.startDateMillis ?: System.currentTimeMillis())
    }
    var hasCustomRenewalDate by rememberSaveable(stateKey) {
        mutableStateOf(existingSubscription != null)
    }
    var nextRenewalDateMillis by rememberSaveable(stateKey) {
        mutableLongStateOf(
            existingSubscription?.nextRenewalDateMillis
                ?: DateAndCurrencyUtils.computeInitialNextRenewal(
                    System.currentTimeMillis(),
                    BillingCycle.MONTHLY
                )
        )
    }
    var isTrial by rememberSaveable(stateKey) {
        mutableStateOf(existingSubscription?.isTrial ?: false)
    }
    var trialEndDateMillis by rememberSaveable(stateKey) {
        mutableLongStateOf(
            existingSubscription?.trialEndDateMillis
                ?: DateAndCurrencyUtils.localDateToMillis(LocalDate.now().plusDays(7))
        )
    }
    var paymentMethodName by rememberSaveable(stateKey) {
        mutableStateOf((existingSubscription?.paymentMethodEnum ?: PaymentMethod.UPI).name)
    }
    var isUnused by rememberSaveable(stateKey) {
        mutableStateOf(existingSubscription?.isUnused ?: false)
    }
    var upiId by rememberSaveable(stateKey) { mutableStateOf(existingSubscription?.upiId.orEmpty()) }
    var cancelUrl by rememberSaveable(stateKey) { mutableStateOf(existingSubscription?.cancelUrl.orEmpty()) }
    var paymentUrl by rememberSaveable(stateKey) { mutableStateOf(existingSubscription?.paymentUrl.orEmpty()) }
    var notes by rememberSaveable(stateKey) { mutableStateOf(existingSubscription?.notes.orEmpty()) }
    var statusName by rememberSaveable(stateKey) {
        mutableStateOf((existingSubscription?.statusEnum ?: SubscriptionStatus.ACTIVE).name)
    }
    var validationError by rememberSaveable(stateKey) { mutableStateOf<String?>(null) }

    val category = SubscriptionCategory.fromRaw(categoryName)
    val currency = CurrencyCode.fromRaw(currencyName)
    val billingCycle = BillingCycle.fromRaw(billingCycleName)
    val paymentMethod = PaymentMethod.fromRaw(paymentMethodName)
    val status = SubscriptionStatus.fromRaw(statusName)
    val selectedCatalogService = remember(selectedServiceId, catalogServices) {
        catalogServices.firstOrNull { it.id == selectedServiceId }
    }

    val filteredServices = remember(catalogServices, serviceSearchQuery) {
        if (serviceSearchQuery.isBlank()) catalogServices
        else {
            catalogServices.filter {
                it.name.contains(serviceSearchQuery, ignoreCase = true) ||
                    it.domain.contains(serviceSearchQuery, ignoreCase = true) ||
                    it.categoryEnum.label.contains(serviceSearchQuery, ignoreCase = true)
            }
        }
    }

    // Debounce logo preview lookup so rapid typing doesn't spam favicon network requests
    var debouncedDomain by remember { mutableStateOf("") }
    LaunchedEffect(domain, name, isCustomService) {
        delay(450L)
        debouncedDomain = when {
            domain.isNotBlank() -> ServiceCatalogRepository.normalizeDomain(domain)
            isCustomService && name.isNotBlank() -> ServiceCatalogRepository.normalizeDomain(name)
            else -> ""
        }
    }
    val previewLogoUrl = remember(logoUrl, debouncedDomain) {
        logoUrl.ifBlank { ServiceCatalogRepository.faviconLogoUrl(debouncedDomain) }
    }

    fun pickDate(initialMillis: Long, onChosen: (Long) -> Unit) {
        val activity = context.findActivity() ?: return
        val date = DateAndCurrencyUtils.millisToLocalDate(initialMillis)
        DatePickerDialog(
            activity,
            { _, year, month, dayOfMonth ->
                val picked = LocalDate.of(year, month + 1, dayOfMonth)
                onChosen(DateAndCurrencyUtils.localDateToMillis(picked))
            },
            date.year,
            date.monthValue - 1,
            date.dayOfMonth
        ).show()
    }

    val popColors = PopTheme.colors

    Scaffold(
        containerColor = popColors.canvas,
        topBar = {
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PopIconSquare(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        containerColor = PopYellow,
                        size = 42.dp,
                        onClick = onBack,
                        modifier = Modifier.testTag("add_edit_back")
                    )
                    Text(
                        text = if (isEditing) "EDIT SUBSCRIPTION" else "ADD SUBSCRIPTION",
                        style = MaterialTheme.typography.headlineMedium,
                        color = popColors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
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
                if (!isEditing) {
                    PopRibbonHeader(title = "PICK A SERVICE OR CUSTOM")
                    PopTextField(
                        value = serviceSearchQuery,
                        onValueChange = { serviceSearchQuery = it },
                        placeholder = "Search Netflix, Spotify, Canva, JioCinema...",
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = "Search services", tint = popColors.ink)
                        },
                        fieldTestTag = "service_picker_search"
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {
                        item(key = "custom_service") {
                            PopCard(
                                modifier = Modifier
                                    .width(136.dp)
                                    .testTag("quick_add_custom_service"),
                                containerColor = if (isCustomService) PopYellow else popColors.surface,
                                contentPadding = PaddingValues(12.dp),
                                onClick = {
                                    isCustomService = true
                                    selectedServiceId = null
                                    logoKey = ""
                                    logoUrl = ""
                                    if (serviceSearchQuery.isNotBlank() && name.isBlank()) {
                                        name = serviceSearchQuery.trim()
                                    }
                                }
                            ) {
                                PopIconSquare(
                                    icon = Icons.Rounded.AddCircleOutline,
                                    contentDescription = "Custom service",
                                    containerColor = PopLime,
                                    size = 36.dp,
                                    shadowOffset = 0.dp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Custom Service",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCustomService) PopBlack else popColors.ink,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Auto-fetch logo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCustomService) PopBlack.copy(alpha = 0.72f) else popColors.inkMuted
                                )
                            }
                        }

                        items(filteredServices, key = { it.id }) { service ->
                            val selected = !isCustomService && (logoKey == service.id || selectedServiceId == service.id)
                            PopCard(
                                modifier = Modifier
                                    .width(142.dp)
                                    .testTag("quick_add_preset_${service.id}"),
                                containerColor = if (selected) PopLime else popColors.surface,
                                contentPadding = PaddingValues(12.dp),
                                onClick = {
                                    isCustomService = false
                                    selectedServiceId = service.id
                                    name = service.name
                                    categoryName = service.categoryEnum.name
                                    domain = service.domain
                                    logoUrl = service.logoUrl
                                    logoKey = service.id
                                    cancelUrl = service.cancelUrl
                                    paymentUrl = service.paymentUrl
                                    upiId = service.upiId
                                    val defaultPlan = service.plans.firstOrNull()
                                    if (defaultPlan != null) {
                                        planName = defaultPlan.planName
                                        priceText = DateAndCurrencyUtils.formatEditablePrice(defaultPlan.priceInr)
                                        billingCycleName = defaultPlan.billingCycleEnum.name
                                    } else {
                                        priceText = DateAndCurrencyUtils.formatEditablePrice(service.defaultPriceInr)
                                        billingCycleName = service.defaultCycleEnum.name
                                    }
                                    if (!hasCustomRenewalDate) {
                                        nextRenewalDateMillis = DateAndCurrencyUtils.computeInitialNextRenewal(
                                            startDateMillis,
                                            BillingCycle.fromRaw(billingCycleName)
                                        )
                                    }
                                    currencyName = CurrencyCode.INR.name
                                    validationError = null
                                }
                            ) {
                                BrandLogoBox(
                                    name = service.name,
                                    logoUrl = service.logoUrl,
                                    domain = service.domain,
                                    brandColor = service.brandColor,
                                    size = 36.dp,
                                    logoKey = service.id
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = service.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) PopBlack else popColors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "₹${DateAndCurrencyUtils.formatEditablePrice(service.defaultPriceInr)}${service.defaultCycleEnum.shortLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) PopBlack.copy(alpha = 0.78f) else popColors.inkMuted
                                )
                            }
                        }
                    }
                    PopDashedDivider()
                }

                if (validationError != null) {
                    PopCard(
                        containerColor = PopPink,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Text(
                            text = validationError!!,
                            style = MaterialTheme.typography.titleSmall,
                            color = PopBlack
                        )
                    }
                }

                PopRibbonHeader(title = "SERVICE DETAILS")

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BrandLogoBox(
                        name = name.ifBlank { "SUB0" },
                        logoUrl = previewLogoUrl,
                        domain = debouncedDomain,
                        brandColor = selectedCatalogService?.brandColor ?: PopYellow,
                        size = 56.dp,
                        logoKey = logoKey,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    PopTextField(
                        value = name,
                        onValueChange = {
                            name = it.take(80)
                            if (isCustomService && domain.isBlank()) {
                                logoUrl = ""
                            }
                        },
                        label = "Service Name *",
                        placeholder = "e.g., Netflix, Linear, ChatGPT",
                        fieldTestTag = "sub_name_input",
                        modifier = Modifier.weight(1f)
                    )
                }

                PopTextField(
                    value = domain,
                    onValueChange = {
                        domain = it.take(120)
                        logoUrl = ""
                    },
                    label = "Service Domain (Auto-fetches logo)",
                    placeholder = "e.g., linear.app, notion.so, netflix.com",
                    fieldTestTag = "sub_domain_input"
                )

                val availablePlans = selectedCatalogService?.plans.orEmpty()
                if (availablePlans.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("AVAILABLE PLANS", style = MaterialTheme.typography.labelLarge, color = popColors.ink)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(availablePlans, key = { "${it.planName}_${it.billingCycle}" }) { plan ->
                                PopChip(
                                    label = "${plan.planName} · ₹${DateAndCurrencyUtils.formatEditablePrice(plan.priceInr)}",
                                    selected = planName == plan.planName,
                                    selectedColor = PopYellow,
                                    onClick = {
                                        planName = plan.planName
                                        priceText = DateAndCurrencyUtils.formatEditablePrice(plan.priceInr)
                                        billingCycleName = plan.billingCycleEnum.name
                                        currencyName = CurrencyCode.INR.name
                                    }
                                )
                            }
                        }
                    }
                }

                PopTextField(
                    value = planName,
                    onValueChange = { planName = it.take(60) },
                    label = "Plan / Tier (Optional)",
                    placeholder = "e.g., Standard HD, Family, Pro"
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CATEGORY", style = MaterialTheme.typography.labelLarge, color = popColors.ink)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SubscriptionCategory.entries, key = { it.name }) { cat ->
                            PopChip(
                                label = cat.label,
                                selected = category == cat,
                                selectedColor = PopCyan,
                                onClick = { categoryName = cat.name }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    PopTextField(
                        value = priceText,
                        onValueChange = { priceText = it.take(14) },
                        label = "Price *",
                        placeholder = "0.00",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        fieldTestTag = "sub_price_input",
                        modifier = Modifier.weight(1.25f)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("CURRENCY", style = MaterialTheme.typography.labelMedium, color = popColors.ink)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CurrencyCode.entries, key = { it.name }) { cur ->
                                PopChip(
                                    label = cur.symbol,
                                    selected = currency == cur,
                                    selectedColor = PopYellow,
                                    onClick = { currencyName = cur.name }
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("BILLING CYCLE", style = MaterialTheme.typography.labelLarge, color = popColors.ink)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BillingCycle.entries, key = { it.name }) { cycle ->
                            PopChip(
                                label = cycle.label,
                                selected = billingCycle == cycle,
                                selectedColor = PopLime,
                                onClick = {
                                    billingCycleName = cycle.name
                                    if (!hasCustomRenewalDate) {
                                        nextRenewalDateMillis = DateAndCurrencyUtils.computeInitialNextRenewal(
                                            startDateMillis,
                                            cycle
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    PopCard(
                        modifier = Modifier.weight(1f),
                        containerColor = popColors.surface,
                        contentPadding = PaddingValues(12.dp),
                        onClick = {
                            pickDate(startDateMillis) { picked ->
                                startDateMillis = picked
                                if (!hasCustomRenewalDate) {
                                    nextRenewalDateMillis = DateAndCurrencyUtils.computeInitialNextRenewal(
                                        picked,
                                        billingCycle
                                    )
                                }
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("START DATE", style = MaterialTheme.typography.labelSmall, color = popColors.inkMuted)
                                Text(DateAndCurrencyUtils.formatDate(startDateMillis), style = MaterialTheme.typography.titleSmall, color = popColors.ink)
                            }
                            Icon(Icons.Rounded.CalendarToday, contentDescription = "Pick start date", tint = popColors.ink)
                        }
                    }

                    PopCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sub_next_renewal_picker"),
                        containerColor = PopYellow,
                        contentPadding = PaddingValues(12.dp),
                        onClick = {
                            pickDate(nextRenewalDateMillis) { picked ->
                                hasCustomRenewalDate = true
                                nextRenewalDateMillis = picked
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("NEXT RENEWAL", style = MaterialTheme.typography.labelSmall, color = PopBlack)
                                Text(DateAndCurrencyUtils.formatDate(nextRenewalDateMillis), style = MaterialTheme.typography.titleSmall, color = PopBlack)
                            }
                            Icon(Icons.Rounded.CalendarToday, contentDescription = "Pick next renewal date", tint = PopBlack)
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("PAYMENT METHOD", style = MaterialTheme.typography.labelLarge, color = popColors.ink)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PaymentMethod.entries, key = { it.name }) { method ->
                            PopChip(
                                label = method.label,
                                selected = paymentMethod == method,
                                selectedColor = PopOrange,
                                onClick = { paymentMethodName = method.name }
                            )
                        }
                    }
                }

                PopCard(containerColor = popColors.surface, contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Unused / Rarely Used", style = MaterialTheme.typography.titleMedium, color = popColors.ink)
                            Text(
                                "Highlight on Dashboard & let AI Advisor prioritize cancelling",
                                style = MaterialTheme.typography.bodySmall,
                                color = popColors.inkMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = isUnused,
                            onCheckedChange = { isUnused = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PopBlack,
                                checkedTrackColor = PopPink,
                                uncheckedThumbColor = popColors.ink,
                                uncheckedTrackColor = popColors.surfaceMuted,
                                uncheckedBorderColor = popColors.border
                            ),
                            modifier = Modifier.testTag("sub_unused_switch")
                        )
                    }
                }

                PopCard(containerColor = popColors.surface, contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Free Trial Active", style = MaterialTheme.typography.titleMedium, color = popColors.ink)
                            Text(
                                "Get alerted before your trial converts to paid",
                                style = MaterialTheme.typography.bodySmall,
                                color = popColors.inkMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = isTrial,
                            onCheckedChange = { isTrial = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PopBlack,
                                checkedTrackColor = PopCyan,
                                uncheckedThumbColor = popColors.ink,
                                uncheckedTrackColor = popColors.surfaceMuted,
                                uncheckedBorderColor = popColors.border
                            ),
                            modifier = Modifier.testTag("sub_trial_switch")
                        )
                    }
                    if (isTrial) {
                        Spacer(modifier = Modifier.height(10.dp))
                        PopDashedDivider()
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(PopCyan, RectangleShape)
                                .border(2.dp, popColors.border, RectangleShape)
                                .clickable { pickDate(trialEndDateMillis) { trialEndDateMillis = it } }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("TRIAL END DATE", style = MaterialTheme.typography.labelSmall, color = PopBlack)
                                Text(DateAndCurrencyUtils.formatDate(trialEndDateMillis), style = MaterialTheme.typography.titleSmall, color = PopBlack)
                            }
                            Icon(Icons.Rounded.CalendarToday, contentDescription = "Pick trial end date", tint = PopBlack)
                        }
                    }
                }

                PopRibbonHeader(title = "PAYMENT LINKS & NOTES")

                PopTextField(
                    value = upiId,
                    onValueChange = { upiId = it.take(120) },
                    label = "Payment UPI ID (Optional)",
                    placeholder = "e.g., payee@upi",
                    fieldTestTag = "sub_upi_input"
                )

                PopTextField(
                    value = paymentUrl,
                    onValueChange = { paymentUrl = it.take(300) },
                    label = "Payment / Billing URL (Optional)",
                    placeholder = "https://..."
                )

                PopTextField(
                    value = cancelUrl,
                    onValueChange = { cancelUrl = it.take(300) },
                    label = "Cancel Page URL (Optional)",
                    placeholder = "https://..."
                )

                PopTextField(
                    value = notes,
                    onValueChange = { notes = it.take(500) },
                    label = "Notes (Optional)",
                    placeholder = "Shared family plan, annual promo, etc.",
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4
                )

                if (isEditing) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("STATUS", style = MaterialTheme.typography.labelLarge, color = popColors.ink)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SubscriptionStatus.entries.forEach { s ->
                                PopChip(
                                    label = s.label,
                                    selected = status == s,
                                    selectedColor = PopYellow,
                                    onClick = { statusName = s.name }
                                )
                            }
                        }
                    }
                }

                PopButton(
                    text = if (isEditing) "Update Subscription" else "Save Subscription",
                    leadingIcon = Icons.Rounded.Check,
                    containerColor = PopLime,
                    onClick = {
                        val trimmedName = name.trim()
                        val parsedPrice = priceText.trim().replace(",", "").toDoubleOrNull()
                        val trimmedUpi = upiId.trim()
                        val trimmedPayUrl = paymentUrl.trim()
                        val trimmedCancelUrl = cancelUrl.trim()

                        when {
                            trimmedName.isEmpty() -> {
                                validationError = "Please enter a subscription name."
                                return@PopButton
                            }
                            trimmedName.length > 80 -> {
                                validationError = "Subscription name must be 80 characters or fewer."
                                return@PopButton
                            }
                            parsedPrice == null || !parsedPrice.isFinite() || parsedPrice < 0.0 || parsedPrice > 10_000_000.0 -> {
                                validationError = "Please enter a valid price between 0 and 10,000,000."
                                return@PopButton
                            }
                            DateAndCurrencyUtils.millisToLocalDate(nextRenewalDateMillis)
                                .isBefore(DateAndCurrencyUtils.millisToLocalDate(startDateMillis)) -> {
                                validationError = "Next renewal date cannot be earlier than the start date."
                                return@PopButton
                            }
                            trimmedUpi.isNotEmpty() && !UpiIntentHelper.isValidUpiId(trimmedUpi) -> {
                                validationError = "Enter a valid UPI ID (e.g., merchant@upi) or leave it blank."
                                return@PopButton
                            }
                            trimmedPayUrl.isNotEmpty() && !UpiIntentHelper.isValidWebUrl(trimmedPayUrl) -> {
                                validationError = "Enter a valid Payment/Billing URL or leave it blank."
                                return@PopButton
                            }
                            trimmedCancelUrl.isNotEmpty() && !UpiIntentHelper.isValidWebUrl(trimmedCancelUrl) -> {
                                validationError = "Enter a valid Cancel Page URL or leave it blank."
                                return@PopButton
                            }
                        }

                        validationError = null
                        val resolvedDomain = when {
                            domain.isNotBlank() -> ServiceCatalogRepository.normalizeDomain(domain)
                            isCustomService && trimmedName.isNotBlank() -> ServiceCatalogRepository.normalizeDomain(trimmedName)
                            else -> ""
                        }
                        val resolvedLogoUrl = logoUrl.ifBlank { ServiceCatalogRepository.faviconLogoUrl(resolvedDomain) }

                        val resultSub = (existingSubscription ?: Subscription()).copy(
                            name = trimmedName,
                            category = category.name,
                            price = parsedPrice,
                            currency = currency.name,
                            billingCycle = billingCycle.name,
                            startDateMillis = startDateMillis,
                            nextRenewalDateMillis = nextRenewalDateMillis,
                            isTrial = isTrial,
                            trialEndDateMillis = if (isTrial) trialEndDateMillis else null,
                            upiId = trimmedUpi,
                            cancelUrl = trimmedCancelUrl,
                            paymentUrl = trimmedPayUrl,
                            domain = resolvedDomain,
                            logoUrl = resolvedLogoUrl,
                            logoKey = logoKey,
                            planName = planName.trim().take(60),
                            paymentMethod = paymentMethod.name,
                            isUnused = isUnused,
                            notes = notes.trim().take(500),
                            status = status.name
                        )
                        onSave(resultSub)
                    },
                    testTag = "sub_save_button"
                )

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
