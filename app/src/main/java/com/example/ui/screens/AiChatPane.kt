package com.example.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.ChatMessage
import com.example.domain.model.ChatModelTier
import com.example.domain.model.ChatSender
import com.example.domain.model.ChatbotRole
import com.example.domain.model.Subscription
import com.example.domain.model.UserSettings
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.PopBorderWidth
import com.example.ui.components.PopCard
import com.example.ui.components.PopChip
import com.example.ui.components.PopDashedDivider
import com.example.ui.components.PopIconSquare
import com.example.ui.components.PopRibbonHeader
import com.example.ui.components.PopTag
import com.example.ui.components.PopTextField
import com.example.ui.components.popContrastInk
import com.example.ui.theme.PopBlack
import com.example.ui.theme.PopBlue
import com.example.ui.theme.PopCream
import com.example.ui.theme.PopCreamMuted
import com.example.ui.theme.PopCyan
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopWhite
import com.example.ui.theme.PopYellow
import com.example.util.DateAndCurrencyUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AiChatPane(
    messages: List<ChatMessage>,
    selectedRole: ChatbotRole,
    selectedModelTier: ChatModelTier,
    isGenerating: Boolean,
    errorMessage: String?,
    draftInput: String,
    subscriptions: List<Subscription>,
    settings: UserSettings,
    onDraftChange: (String) -> Unit,
    onSelectRole: (ChatbotRole) -> Unit,
    onSelectModelTier: (ChatModelTier) -> Unit,
    onSend: (String) -> Unit,
    onRetry: () -> Unit,
    onClearChat: () -> Unit,
    onDismissError: () -> Unit,
    onCopiedToast: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val monthlyTotal = subscriptions.sumOf {
        DateAndCurrencyUtils.monthlyEquivalentIn(it, settings.currencyEnum)
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length, errorMessage) {
        if (messages.isNotEmpty()) {
            val targetIndex = messages.lastIndex + if (errorMessage != null) 1 else 0
            listState.animateScrollToItem(targetIndex.coerceAtLeast(0))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Role & Model Tier selector strip
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(ChatbotRole.entries, key = { it.name }) { role ->
                val chipColor = roleAccentColor(role)
                PopChip(
                    label = role.label,
                    selected = selectedRole == role,
                    selectedColor = chipColor,
                    leadingIcon = roleIcon(role),
                    onClick = { onSelectRole(role) },
                    modifier = Modifier.testTag("chat_role_${role.name.lowercase()}")
                )
            }
            item(key = "model_tier_toggle") {
                val nextTier = if (selectedModelTier == ChatModelTier.SMART) ChatModelTier.FAST else ChatModelTier.SMART
                PopChip(
                    label = selectedModelTier.badge,
                    selected = true,
                    selectedColor = if (selectedModelTier == ChatModelTier.FAST) PopOrange else PopLime,
                    leadingIcon = if (selectedModelTier == ChatModelTier.FAST) Icons.Rounded.Bolt else Icons.Rounded.AutoAwesome,
                    onClick = { onSelectModelTier(nextTier) },
                    modifier = Modifier.testTag("chat_model_toggle")
                )
            }
            if (messages.isNotEmpty()) {
                item(key = "clear_chat_action") {
                    PopIconSquare(
                        icon = Icons.Rounded.DeleteSweep,
                        contentDescription = "Clear Chat History",
                        containerColor = PopPink,
                        size = 42.dp,
                        onClick = onClearChat,
                        modifier = Modifier.testTag("chat_clear_button")
                    )
                }
            }
        }

        // Active system instruction & live subscription context strip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp)
                .background(PopBlack, RectangleShape)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${selectedRole.badge}: ${selectedRole.tagline}".uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = PopYellow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (subscriptions.isEmpty()) {
                        "0 PLANS"
                    } else {
                        "${subscriptions.size} PLANS · ${DateAndCurrencyUtils.formatMoney(monthlyTotal, settings.currency)}/MO"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = PopLime,
                    maxLines = 1
                )
            }
        }

        // Scrollable chat message thread
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("chat_message_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty()) {
                item(key = "chat_welcome_card") {
                    ChatEmptyWelcomeCard(
                        role = selectedRole,
                        modelTier = selectedModelTier,
                        subscriptionCount = subscriptions.size,
                        onStarterClick = { starter -> onSend(starter) }
                    )
                }
            } else {
                items(
                    items = messages,
                    key = { it.id }
                ) { message ->
                    if (message.sender == ChatSender.USER) {
                        UserChatBubble(message = message)
                    } else {
                        AssistantChatBubble(
                            message = message,
                            onCopiedToast = onCopiedToast
                        )
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                item(key = "chat_error_card") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ErrorStateCard(
                            message = errorMessage,
                            onRetry = onRetry
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .background(PopWhite, RectangleShape)
                                    .border(2.dp, PopBlack, RectangleShape)
                                    .clickable { onDismissError() }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "DISMISS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PopBlack
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sticky bottom message composer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PopCream)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(PopBorderWidth)
                    .background(PopBlack)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PopTextField(
                    value = draftInput,
                    onValueChange = onDraftChange,
                    placeholder = "Ask ${selectedRole.label} anything...",
                    singleLine = false,
                    minLines = 1,
                    maxLines = 4,
                    enabled = !isGenerating,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Send
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (draftInput.isNotBlank() && !isGenerating) {
                                onSend(draftInput)
                            }
                        }
                    ),
                    fieldTestTag = "chat_message_input",
                    modifier = Modifier.weight(1f)
                )

                val canSend = draftInput.isNotBlank() && !isGenerating
                PopIconSquare(
                    icon = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send Message",
                    containerColor = if (canSend) PopLime else PopCreamMuted,
                    iconTint = PopBlack,
                    size = 52.dp,
                    onClick = {
                        if (canSend) onSend(draftInput)
                    },
                    modifier = Modifier
                        .padding(bottom = 2.dp)
                        .testTag("chat_send_button")
                )
            }
        }
    }
}

@Composable
private fun ChatEmptyWelcomeCard(
    role: ChatbotRole,
    modelTier: ChatModelTier,
    subscriptionCount: Int,
    onStarterClick: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PopCard(
            containerColor = roleAccentColor(role),
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PopIconSquare(
                        icon = roleIcon(role),
                        contentDescription = role.label,
                        containerColor = PopWhite,
                        size = 40.dp,
                        shadowOffset = 0.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "GEMINI ${role.label.uppercase()}",
                            style = MaterialTheme.typography.titleMedium,
                            color = PopBlack
                        )
                        Text(
                            text = modelTier.modelId.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = PopBlack.copy(alpha = 0.78f)
                        )
                    }
                }
                PopTag(
                    text = "MULTI-TURN",
                    containerColor = PopBlack,
                    contentColor = PopYellow
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (subscriptionCount > 0) {
                    "Your live subscription list ($subscriptionCount tracked) and budget cap are loaded into context. Ask follow-up questions anytime — Gemini remembers this conversation."
                } else {
                    "Ask about saving on subscriptions, cancelling services, or planning a budget. Add subscriptions anytime for tailored numbers."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = PopBlack
            )
        }

        PopRibbonHeader(title = "TRY A PROMPT")

        role.starterPrompts.forEachIndexed { idx, prompt ->
            PopCard(
                containerColor = PopWhite,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                onClick = { onStarterClick(prompt) },
                modifier = Modifier.testTag("chat_starter_$idx")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = PopBlack,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "→",
                        style = MaterialTheme.typography.titleMedium,
                        color = PopBlack
                    )
                }
            }
        }
    }
}

@Composable
private fun UserChatBubble(message: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        PopCard(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .testTag("chat_bubble_user_${message.id}"),
            containerColor = PopYellow,
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PopTag(
                    text = "YOU",
                    containerColor = PopBlack,
                    contentColor = PopYellow
                )
                Text(
                    text = formatChatTime(message.timestampMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = PopBlack.copy(alpha = 0.7f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = PopBlack
            )
        }
    }
}

@Composable
private fun AssistantChatBubble(
    message: ChatMessage,
    onCopiedToast: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val roleColor = when (message.roleBadge) {
        ChatbotRole.NEGOTIATOR.badge -> PopPink
        ChatbotRole.BUNDLER.badge -> PopCyan
        else -> PopLime
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        PopCard(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("chat_bubble_model_${message.id}"),
            containerColor = PopWhite,
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PopTag(
                        text = message.roleBadge.ifBlank { "GEMINI" },
                        containerColor = roleColor,
                        contentColor = popContrastInk(roleColor)
                    )
                    if (message.modelBadge.isNotBlank()) {
                        PopTag(
                            text = message.modelBadge,
                            containerColor = PopCreamMuted,
                            contentColor = PopBlack
                        )
                    }
                }
                if (message.isStreaming) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = PopBlack,
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "TYPING",
                            style = MaterialTheme.typography.labelSmall,
                            color = PopBlue
                        )
                    }
                } else if (message.text.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .background(PopCreamMuted, RectangleShape)
                            .border(2.dp, PopBlack, RectangleShape)
                            .clickable {
                                clipboardManager.setText(AnnotatedString(message.text))
                                onCopiedToast()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy response",
                                tint = PopBlack,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "COPY",
                                style = MaterialTheme.typography.labelSmall,
                                color = PopBlack
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            PopDashedDivider()
            Spacer(modifier = Modifier.height(8.dp))

            if (message.isStreaming && message.text.isBlank()) {
                Text(
                    text = "Thinking through your subscriptions...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PopBlack.copy(alpha = 0.65f)
                )
            } else {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PopBlack
                )
            }
        }
    }
}

private fun roleAccentColor(role: ChatbotRole): Color = when (role) {
    ChatbotRole.COACH -> PopYellow
    ChatbotRole.NEGOTIATOR -> PopPink
    ChatbotRole.BUNDLER -> PopCyan
}

private fun roleIcon(role: ChatbotRole) = when (role) {
    ChatbotRole.COACH -> Icons.Rounded.Psychology
    ChatbotRole.NEGOTIATOR -> Icons.Rounded.SupportAgent
    ChatbotRole.BUNDLER -> Icons.Rounded.RecordVoiceOver
}

private fun formatChatTime(timestampMillis: Long): String {
    val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
    return formatter.format(Date(timestampMillis))
}
