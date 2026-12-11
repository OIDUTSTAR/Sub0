package com.example.ui.screens

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.repository.OfficialBrandCatalog
import com.example.data.repository.ServiceCatalogRepository
import com.example.domain.model.BillingCycle
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionCategory
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.UserSettings
import com.example.ui.components.PopBorderWidth
import com.example.ui.components.PopButton
import com.example.ui.components.PopCard
import com.example.ui.components.PopChip
import com.example.ui.components.PopDashedDivider
import com.example.ui.components.PopIconSquare
import com.example.ui.components.PopRibbonHeader
import com.example.ui.components.PopTextField
import com.example.ui.theme.PopBlack
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopTheme
import com.example.ui.theme.PopYellow
import com.example.util.DateAndCurrencyUtils
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddSubscriptionSheet(
    settings: UserSettings,
    onSave: (Subscription) -> Unit,
    onOpenFullForm: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val startMillis = remember { System.currentTimeMillis() }

    var name by rememberSaveable { mutableStateOf("") }
    var priceText by rememberSaveable { mutableStateOf("") }
    var billingCycleName by rememberSaveable { mutableStateOf(BillingCycle.MONTHLY.name) }
    var hasCustomRenewalDate by rememberSaveable { mutableStateOf(false) }
    var renewalDateMillis by rememberSaveable {
        mutableLongStateOf(
            DateAndCurrencyUtils.computeInitialNextRenewal(
                startDateMillis = startMillis,
                cycle = BillingCycle.MONTHLY
            )
        )
    }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    val selectedCycle = BillingCycle.fromRaw(billingCycleName)
    val currency = settings.currencyEnum

    fun pickRenewalDate() {
        val activity = context.findActivity() ?: return
        val initial = DateAndCurrencyUtils.millisToLocalDate(renewalDateMillis)
        DatePickerDialog(
            activity,
            { _, year, month, dayOfMonth ->
                hasCustomRenewalDate = true
                renewalDateMillis = DateAndCurrencyUtils.localDateToMillis(
                    LocalDate.of(year, month + 1, dayOfMonth)
                )
            },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth
        ).show()
    }

    val popColors = PopTheme.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RectangleShape,
        containerColor = popColors.canvas,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(PopBorderWidth, popColors.border, RectangleShape)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PopRibbonHeader(
                    title = "ADD SUBSCRIPTION",
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                PopIconSquare(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close",
                    containerColor = popColors.surface,
                    iconTint = popColors.ink,
                    size = 42.dp,
                    onClick = onDismiss,
                    modifier = Modifier.testTag("quick_add_close_button")
                )
            }

            PopDashedDivider()

            if (validationError != null) {
                PopCard(
                    containerColor = PopPink,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.testTag("quick_add_error_banner")
                ) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.titleSmall,
                        color = PopBlack
                    )
                }
            }

            PopTextField(
                value = name,
                onValueChange = {
                    name = it.take(80)
                    if (validationError != null) validationError = null
                },
                label = "Subscription Name",
                placeholder = "Netflix, Spotify, iCloud+...",
                fieldTestTag = "quick_add_name_input"
            )

            PopTextField(
                value = priceText,
                onValueChange = {
                    priceText = it.take(14)
                    if (validationError != null) validationError = null
                },
                label = "Price (${currency.label})",
                placeholder = "e.g. 199 or 14.99",
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .background(PopYellow, RectangleShape)
                            .border(2.dp, PopBlack, RectangleShape)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = currency.symbol,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = PopBlack
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                fieldTestTag = "quick_add_price_input"
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "BILLING CYCLE",
                    style = MaterialTheme.typography.labelMedium,
                    color = popColors.ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(BillingCycle.MONTHLY, BillingCycle.YEARLY).forEach { cycle ->
                        PopChip(
                            label = cycle.label,
                            selected = selectedCycle == cycle,
                            selectedColor = PopLime,
                            onClick = {
                                billingCycleName = cycle.name
                                if (!hasCustomRenewalDate) {
                                    renewalDateMillis = DateAndCurrencyUtils.computeInitialNextRenewal(
                                        startDateMillis = startMillis,
                                        cycle = cycle
                                    )
                                }
                            },
                            modifier = Modifier.testTag("quick_add_cycle_${cycle.name.lowercase()}")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "RENEWAL DATE",
                    style = MaterialTheme.typography.labelMedium,
                    color = popColors.ink
                )
                PopCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_add_renewal_picker"),
                    containerColor = PopYellow,
                    contentPadding = PaddingValues(14.dp),
                    onClick = ::pickRenewalDate
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "TAP TO CHANGE DATE",
                                style = MaterialTheme.typography.labelSmall,
                                color = PopBlack.copy(alpha = 0.72f)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = DateAndCurrencyUtils.formatDate(renewalDateMillis),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = PopBlack
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = "Select renewal date",
                            tint = PopBlack
                        )
                    }
                }
            }

            PopButton(
                text = "Save Subscription",
                leadingIcon = Icons.Rounded.Check,
                containerColor = PopLime,
                onClick = {
                    val trimmedName = name.trim()
                    val parsedPrice = priceText.trim().replace(",", "").toDoubleOrNull()
                    when {
                        trimmedName.isBlank() -> {
                            validationError = "Please enter a subscription name."
                        }
                        parsedPrice == null || !parsedPrice.isFinite() || parsedPrice <= 0.0 || parsedPrice > 10_000_000.0 -> {
                            validationError = "Please enter a valid price between 0.01 and 10,000,000."
                        }
                        else -> {
                            val catalogMatch = OfficialBrandCatalog.services.firstOrNull {
                                it.name.equals(trimmedName, ignoreCase = true)
                            }
                            val newSubscription = Subscription(
                                name = trimmedName,
                                category = (catalogMatch?.categoryEnum ?: SubscriptionCategory.OTHER).name,
                                price = parsedPrice,
                                currency = currency.name,
                                billingCycle = selectedCycle.name,
                                startDateMillis = startMillis,
                                nextRenewalDateMillis = renewalDateMillis,
                                domain = catalogMatch?.domain ?: ServiceCatalogRepository.normalizeDomain(trimmedName),
                                logoUrl = catalogMatch?.logoUrl.orEmpty(),
                                logoKey = catalogMatch?.id.orEmpty(),
                                cancelUrl = catalogMatch?.cancelUrl.orEmpty(),
                                paymentUrl = catalogMatch?.paymentUrl.orEmpty(),
                                upiId = catalogMatch?.upiId.orEmpty(),
                                status = SubscriptionStatus.ACTIVE.name
                            )
                            onSave(newSubscription)
                        }
                    }
                },
                testTag = "quick_add_save_button"
            )

            PopButton(
                text = "More Options (Presets, UPI, Trial)",
                leadingIcon = Icons.Rounded.Tune,
                containerColor = popColors.surface,
                contentColor = popColors.ink,
                showArrow = true,
                onClick = onOpenFullForm,
                testTag = "quick_add_full_form_button"
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
