package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AdvisorActionType
import com.example.domain.model.AdvisorRecommendation
import com.example.domain.model.AdvisorReport
import com.example.domain.model.ChatMessage
import com.example.domain.model.ChatModelTier
import com.example.domain.model.ChatbotRole
import com.example.domain.model.Subscription
import com.example.domain.model.UiState
import com.example.domain.model.UserSettings
import com.example.ui.components.EmptySubscriptionsCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.PopButton
import com.example.ui.components.PopCard
import com.example.ui.components.PopChip
import com.example.ui.components.PopDashedDivider
import com.example.ui.components.PopIconSquare
import com.example.ui.components.PopRibbonHeader
import com.example.ui.components.PopTag
import com.example.ui.components.popContrastInk
import com.example.ui.theme.PopBlack
import com.example.ui.theme.PopBlue
import com.example.ui.theme.PopCyan
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopTheme
import com.example.ui.theme.PopWhite
import com.example.ui.theme.PopYellow
import com.example.util.DateAndCurrencyUtils

enum class AiAdvisorTab {
    CHAT,
    AUDIT
}

@Composable
fun AiAdvisorScreen(
    activeTab: AiAdvisorTab,
    onTabSelected: (AiAdvisorTab) -> Unit,
    subscriptionsState: UiState<List<Subscription>>,
    reportState: UiState<AdvisorReport>?,
    settings: UserSettings,
    onAnalyze: (List<Subscription>) -> Unit,
    onAddClick: () -> Unit,
    chatMessages: List<ChatMessage>,
    chatRole: ChatbotRole,
    chatModelTier: ChatModelTier,
    isChatGenerating: Boolean,
    chatErrorMessage: String?,
    chatDraftInput: String,
    onChatDraftChange: (String) -> Unit,
    onChatSelectRole: (ChatbotRole) -> Unit,
    onChatSelectModelTier: (ChatModelTier) -> Unit,
    onChatSend: (String) -> Unit,
    onChatRetry: () -> Unit,
    onChatClear: () -> Unit,
    onChatDismissError: () -> Unit,
    onChatCopiedToast: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val subs = (subscriptionsState as? UiState.Success)?.data.orEmpty()
    val popColors = PopTheme.colors

    Column(modifier = modifier.fillMaxSize()) {
        // Top mode bar: AI CHATBOT vs SPEND AUDIT + Gemini Model Selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PopRibbonHeader(
                title = if (activeTab == AiAdvisorTab.CHAT) "GEMINI AI CHATBOT" else "GEMINI AI ADVISOR",
                trailing = {
                    PopTag(
                        text = chatModelTier.badge,
                        containerColor = popColors.surface,
                        contentColor = popColors.ink
                    )
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PopButton(
                    text = "AI Chatbot",
                    leadingIcon = Icons.Rounded.Forum,
                    containerColor = if (activeTab == AiAdvisorTab.CHAT) PopYellow else popColors.surface,
                    showArrow = false,
                    shadowOffset = if (activeTab == AiAdvisorTab.CHAT) 4.dp else 2.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    onClick = { onTabSelected(AiAdvisorTab.CHAT) },
                    modifier = Modifier.weight(1f),
                    testTag = "ai_tab_chat"
                )
                PopButton(
                    text = "Spend Audit",
                    leadingIcon = Icons.Rounded.AutoAwesome,
                    containerColor = if (activeTab == AiAdvisorTab.AUDIT) PopLime else popColors.surface,
                    showArrow = false,
                    shadowOffset = if (activeTab == AiAdvisorTab.AUDIT) 4.dp else 2.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    onClick = { onTabSelected(AiAdvisorTab.AUDIT) },
                    modifier = Modifier.weight(1f),
                    testTag = "ai_tab_audit"
                )
            }
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item(key = "model_label") {
                    Text(
                        text = "MODEL:",
                        style = MaterialTheme.typography.labelSmall,
                        color = popColors.ink
                    )
                }
                items(ChatModelTier.entries, key = { it.name }) { tier ->
                    val tierColor = when (tier) {
                        ChatModelTier.FAST -> PopOrange
                        ChatModelTier.SMART -> PopLime
                        ChatModelTier.REASONING -> PopCyan
                    }
                    val tierIcon = when (tier) {
                        ChatModelTier.FAST -> Icons.Rounded.Bolt
                        ChatModelTier.SMART -> Icons.Rounded.AutoAwesome
                        ChatModelTier.REASONING -> Icons.Rounded.Psychology
                    }
                    PopChip(
                        label = tier.label,
                        selected = chatModelTier == tier,
                        selectedColor = tierColor,
                        leadingIcon = tierIcon,
                        onClick = { onChatSelectModelTier(tier) },
                        modifier = Modifier.testTag("ai_model_${tier.name.lowercase()}")
                    )
                }
            }
        }

        when (activeTab) {
            AiAdvisorTab.CHAT -> {
                AiChatPane(
                    messages = chatMessages,
                    selectedRole = chatRole,
                    selectedModelTier = chatModelTier,
                    isGenerating = isChatGenerating,
                    errorMessage = chatErrorMessage,
                    draftInput = chatDraftInput,
                    subscriptions = subs,
                    settings = settings,
                    onDraftChange = onChatDraftChange,
                    onSelectRole = onChatSelectRole,
                    onSelectModelTier = onChatSelectModelTier,
                    onSend = onChatSend,
                    onRetry = onChatRetry,
                    onClearChat = onChatClear,
                    onDismissError = onChatDismissError,
                    onCopiedToast = onChatCopiedToast,
                    modifier = Modifier.weight(1f)
                )
            }

            AiAdvisorTab.AUDIT -> {
                AiAuditReportPane(
                    subscriptionsState = subscriptionsState,
                    subs = subs,
                    reportState = reportState,
                    activeModelId = chatModelTier.modelId,
                    settings = settings,
                    onAnalyze = onAnalyze,
                    onAddClick = onAddClick,
                    onAskInChat = { prompt ->
                        onTabSelected(AiAdvisorTab.CHAT)
                        onChatSend(prompt)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AiAuditReportPane(
    subscriptionsState: UiState<List<Subscription>>,
    subs: List<Subscription>,
    reportState: UiState<AdvisorReport>?,
    activeModelId: String,
    settings: UserSettings,
    onAnalyze: (List<Subscription>) -> Unit,
    onAddClick: () -> Unit,
    onAskInChat: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "advisor_hero_card") {
            PopCard(containerColor = PopYellow, contentPadding = PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PopIconSquare(
                        icon = Icons.Rounded.AutoAwesome,
                        contentDescription = "AI Advisor",
                        containerColor = PopWhite,
                        size = 44.dp,
                        shadowOffset = 0.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "SUB0 AI ADVISOR",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PopBlack
                        )
                        Text(
                            text = "MODEL: ${activeModelId.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PopBlack.copy(alpha = 0.78f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Gemini audits your active plans, overlapping services, trials, and monthly budget cap to uncover immediate savings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PopBlack
                )
                Spacer(modifier = Modifier.height(16.dp))
                PopButton(
                    text = if (reportState == null) "Analyze My Subscriptions" else "Refresh AI Analysis",
                    leadingIcon = Icons.Rounded.AutoAwesome,
                    containerColor = PopLime,
                    enabled = subs.isNotEmpty() && reportState !is UiState.Loading,
                    isLoading = reportState is UiState.Loading,
                    onClick = { onAnalyze(subs) },
                    testTag = "ai_analyze_button"
                )
            }
        }

        if (subs.isEmpty() && subscriptionsState is UiState.Success) {
            item(key = "advisor_empty") {
                EmptySubscriptionsCard(
                    title = "Add subscriptions first",
                    subtitle = "Once you track at least one subscription, Gemini can audit overlaps and suggest cheaper plans.",
                    actionLabel = "Add Subscription",
                    onAction = onAddClick
                )
            }
        }

        when (reportState) {
            null -> Unit
            is UiState.Loading -> {
                item(key = "advisor_loading") {
                    PopCard(containerColor = PopCyan, contentPadding = PaddingValues(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                color = PopBlack,
                                strokeWidth = 3.dp
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "AUDITING YOUR SUBSCRIPTIONS...",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PopBlack
                                )
                                Text(
                                    text = "Evaluating bundles, annual discounts, and overlaps.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PopBlack
                                )
                            }
                        }
                    }
                }
            }
            is UiState.Error -> {
                item(key = "advisor_error") {
                    ErrorStateCard(
                        message = reportState.message,
                        onRetry = { onAnalyze(subs) }
                    )
                }
            }
            is UiState.Success -> {
                val report = reportState.data
                item(key = "advisor_savings_summary") {
                    PopCard(containerColor = PopLime, contentPadding = PaddingValues(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PopIconSquare(
                                icon = Icons.Rounded.Savings,
                                contentDescription = "Savings",
                                containerColor = PopWhite,
                                size = 38.dp,
                                shadowOffset = 0.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "POTENTIAL SAVINGS",
                                style = MaterialTheme.typography.labelLarge,
                                color = PopBlack
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${DateAndCurrencyUtils.formatMoney(report.totalMonthlySavings, settings.currency)} / MO",
                            style = MaterialTheme.typography.headlineLarge,
                            color = PopBlack
                        )
                        Text(
                            text = "${DateAndCurrencyUtils.formatMoney(report.totalYearlySavings, settings.currency)} / YEAR",
                            style = MaterialTheme.typography.labelLarge,
                            color = PopBlack
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        PopDashedDivider()
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = report.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PopBlack
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        PopButton(
                            text = "Discuss Report in AI Chat",
                            leadingIcon = Icons.Rounded.Forum,
                            containerColor = PopYellow,
                            onClick = {
                                onAskInChat(
                                    "Walk me through the top actions from this audit: ${report.summary}"
                                )
                            },
                            testTag = "ai_discuss_in_chat_button"
                        )
                    }
                }

                item(key = "recommendations_ribbon") {
                    val popColors = PopTheme.colors
                    PopRibbonHeader(
                        title = "RECOMMENDATIONS",
                        trailing = {
                            PopTag(
                                text = "${report.recommendations.size} IDEAS",
                                containerColor = popColors.surface,
                                contentColor = popColors.ink
                            )
                        }
                    )
                }

                itemsIndexed(
                    items = report.recommendations,
                    key = { idx, rec -> "${idx}_${rec.subscriptionName}_${rec.action}_${rec.title}" }
                ) { _, rec ->
                    RecommendationCard(rec = rec, currency = settings.currency)
                }
            }
        }
    }
}

@Composable
private fun RecommendationCard(
    rec: AdvisorRecommendation,
    currency: String
) {
    val popColors = PopTheme.colors
    val badgeBg = when (rec.action) {
        AdvisorActionType.CANCEL, AdvisorActionType.DUPLICATE -> PopPink
        AdvisorActionType.DOWNGRADE, AdvisorActionType.SWITCH_ANNUAL -> PopOrange
        AdvisorActionType.BUNDLE -> PopBlue
        AdvisorActionType.SHARE_PLAN, AdvisorActionType.KEEP -> PopLime
    }
    val badgeFg = popContrastInk(badgeBg)

    PopCard(
        containerColor = popColors.surface,
        borderColor = popColors.border,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PopTag(
                    text = rec.action.label,
                    containerColor = badgeBg,
                    contentColor = badgeFg
                )
                if (rec.isDuplicate && rec.action != AdvisorActionType.DUPLICATE) {
                    PopTag(
                        text = "DUPLICATE",
                        containerColor = PopPink,
                        contentColor = PopBlack
                    )
                }
            }
            if (rec.estimatedMonthlySavings > 0.0) {
                PopTag(
                    text = "SAVE ${DateAndCurrencyUtils.formatMoney(rec.estimatedMonthlySavings, currency)}/MO",
                    containerColor = PopYellow,
                    contentColor = PopBlack
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "${rec.subscriptionName} — ${rec.title}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = popColors.ink
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = rec.reason,
            style = MaterialTheme.typography.bodyMedium,
            color = popColors.inkMuted
        )
        if (rec.cheaperAlternative.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(popColors.surfaceMuted, RectangleShape)
                    .border(2.dp, popColors.border, RectangleShape)
                    .padding(10.dp)
            ) {
                Text(
                    text = "ALTERNATIVE: ${rec.cheaperAlternative}",
                    style = MaterialTheme.typography.labelMedium,
                    color = popColors.ink
                )
            }
        }
    }
}
