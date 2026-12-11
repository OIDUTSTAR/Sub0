package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.DotGridBackground
import com.example.ui.components.PopBorderWidth
import com.example.ui.components.PopCard
import com.example.ui.components.PopChip
import com.example.ui.components.PopIconSquare
import com.example.ui.components.PopRibbonHeader
import com.example.ui.theme.PopBlack
import com.example.ui.theme.PopCyan
import com.example.ui.theme.PopTheme
import com.example.ui.theme.PopWhite
import com.example.ui.theme.PopYellow

enum class LegalDocumentType(
    val title: String,
    val lastUpdated: String
) {
    PRIVACY_POLICY("Privacy Policy", "Effective November 2026"),
    TERMS_OF_SERVICE("Terms of Service", "Effective November 2026")
}

private data class LegalSection(
    val heading: String,
    val body: String
)

private val privacySections = listOf(
    LegalSection(
        heading = "1. Data You Store in SUB0",
        body = "SUB0 stores the subscription details you choose to enter, including service names, plan tiers, prices, currency, billing cycles, renewal dates, payment method labels, notes, payment history records, display name, reminder preferences, and monthly budget caps."
    ),
    LegalSection(
        heading = "2. Authentication & Account Identifiers",
        body = "When you sign in with Google (via Android Credential Manager), Apple, GitHub, Microsoft, or Phone OTP, Firebase Authentication provides your unique user ID and basic profile contact metadata (such as email address or verified phone number) solely to isolate your private cloud vault."
    ),
    LegalSection(
        heading = "3. Cloud Sync, Offline Cache & AI Advisor",
        body = "Signed-in records are stored per user in Cloud Firestore with strict security rules restricting reads and writes to your authenticated UID. Firestore offline persistence keeps a local cache on your device. When you tap Analyze in AI Advisor, SUB0 sends only your tracked subscription metadata to Gemini via Firebase AI Logic—never bank passwords, card numbers, or UPI PINs."
    ),
    LegalSection(
        heading = "4. Payment Redirects & Brand Logos",
        body = "Using Pay Now launches an Android upi://pay or https:// intent directly to your installed UPI app or the merchant's official billing portal. SUB0 never collects payment card numbers, bank credentials, or UPI PINs. Service brand logos are fetched cleanly using Coil with local disk caching."
    ),
    LegalSection(
        heading = "5. Diagnostics & Crash Reporting",
        body = "Release builds use Firebase Crashlytics to capture anonymized crash stack traces, app version, and non-PII error codes (such as Firestore operation types) so we can resolve stability bugs quickly."
    ),
    LegalSection(
        heading = "6. Data Export & Permanent Deletion",
        body = "You can export your subscriptions and payment logs as CSV at any time from Settings. You can permanently erase your account and all associated Cloud Firestore records anytime using Settings -> Delete Account & Data."
    )
)

private val termsSections = listOf(
    LegalSection(
        heading = "1. Acceptance of Terms",
        body = "By creating an account or using SUB0 in Guest mode, you agree to these Terms of Service. SUB0 is a personal subscription tracking, spend analytics, renewal reminder, and AI optimization companion."
    ),
    LegalSection(
        heading = "2. Zero-Custody Payment Redirects",
        body = "SUB0 does not process financial transactions, debit funds, or connect to bank accounts directly. Pay Now redirects you to third-party UPI apps or merchant websites governed by their own terms and security controls."
    ),
    LegalSection(
        heading = "3. AI Advisor & Pricing Accuracy",
        body = "Duplicate alerts, bundle ideas, downgrade recommendations, and estimated savings generated by Gemini via Firebase AI Logic are informational only. Always verify current plan pricing and cancellation terms directly with each provider."
    ),
    LegalSection(
        heading = "4. Renewal Reminders",
        body = "Renewal notifications (3 days before, 1 day before, and day-of) rely on Android WorkManager and your device notification permissions and battery settings. SUB0 is not liable for missed renewals or merchant billing charges."
    ),
    LegalSection(
        heading = "5. Account Security & Termination",
        body = "You are responsible for keeping your sign-in credentials secure. You may stop using SUB0 and permanently remove your cloud data and authentication account anytime in Settings."
    )
)

@Composable
fun LegalDocumentScreen(
    initialDocumentType: LegalDocumentType,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var activeTypeName by rememberSaveable(initialDocumentType) { mutableStateOf(initialDocumentType.name) }
    val activeType = LegalDocumentType.valueOf(activeTypeName)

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
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PopIconSquare(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        containerColor = PopYellow,
                        size = 42.dp,
                        onClick = onBack,
                        modifier = Modifier.testTag("legal_back_button")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = activeType.title.uppercase(),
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
    ) { innerPadding ->
        DotGridBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LegalDocumentContent(
                activeType = activeType,
                onSelectType = { activeTypeName = it.name },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocumentSheet(
    initialDocumentType: LegalDocumentType,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTypeName by rememberSaveable(initialDocumentType) { mutableStateOf(initialDocumentType.name) }
    val activeType = LegalDocumentType.valueOf(activeTypeName)

    val popColors = PopTheme.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RectangleShape,
        containerColor = popColors.canvas
    ) {
        LegalDocumentContent(
            activeType = activeType,
            onSelectType = { activeTypeName = it.name },
            modifier = Modifier
                .fillMaxWidth()
                .height(540.dp)
        )
    }
}

@Composable
private fun LegalDocumentContent(
    activeType: LegalDocumentType,
    onSelectType: (LegalDocumentType) -> Unit,
    modifier: Modifier = Modifier
) {
    val popColors = PopTheme.colors
    val sections = if (activeType == LegalDocumentType.PRIVACY_POLICY) privacySections else termsSections

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "legal_tabs") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PopChip(
                    label = "Privacy Policy",
                    selected = activeType == LegalDocumentType.PRIVACY_POLICY,
                    selectedColor = PopYellow,
                    leadingIcon = Icons.Rounded.PrivacyTip,
                    onClick = { onSelectType(LegalDocumentType.PRIVACY_POLICY) },
                    modifier = Modifier.testTag("legal_tab_privacy")
                )
                PopChip(
                    label = "Terms of Service",
                    selected = activeType == LegalDocumentType.TERMS_OF_SERVICE,
                    selectedColor = PopCyan,
                    leadingIcon = Icons.Rounded.Description,
                    onClick = { onSelectType(LegalDocumentType.TERMS_OF_SERVICE) },
                    modifier = Modifier.testTag("legal_tab_terms")
                )
            }
        }

        item(key = "legal_banner") {
            PopCard(containerColor = PopYellow, contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PopIconSquare(
                        icon = Icons.Rounded.Shield,
                        contentDescription = "Legal shield",
                        containerColor = PopWhite,
                        iconTint = PopBlack,
                        size = 40.dp,
                        shadowOffset = 0.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(activeType.title.uppercase(), style = MaterialTheme.typography.titleMedium, color = PopBlack)
                        Text(
                            text = "${activeType.lastUpdated} · SUB0 Subscription Manager",
                            style = MaterialTheme.typography.bodySmall,
                            color = PopBlack
                        )
                    }
                }
            }
        }

        item(key = "legal_ribbon") {
            PopRibbonHeader(title = activeType.title)
        }

        items(sections, key = { it.heading }) { section ->
            PopCard(containerColor = popColors.surface, contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = section.heading.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = popColors.ink
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = section.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = popColors.inkMuted
                )
            }
        }

        item(key = "legal_bottom_spacer") { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
