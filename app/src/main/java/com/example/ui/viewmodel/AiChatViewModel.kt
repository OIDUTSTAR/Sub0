package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.AiChatRepository
import com.example.domain.model.ChatMessage
import com.example.domain.model.ChatModelTier
import com.example.domain.model.ChatSender
import com.example.domain.model.ChatbotRole
import com.example.domain.model.Subscription
import com.example.domain.model.UserSettings
import com.example.util.DateAndCurrencyUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class AiChatViewModel(
    private val chatRepository: AiChatRepository
) : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _selectedRole = MutableStateFlow(ChatbotRole.COACH)
    val selectedRole: StateFlow<ChatbotRole> = _selectedRole.asStateFlow()

    private val _selectedModelTier = MutableStateFlow(ChatModelTier.SMART)
    val selectedModelTier: StateFlow<ChatModelTier> = _selectedModelTier.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _draftInput = MutableStateFlow("")
    val draftInput: StateFlow<String> = _draftInput.asStateFlow()

    private var activeChatJob: Job? = null
    private var lastFailedPrompt: String? = null

    fun updateDraftInput(value: String) {
        _draftInput.value = value
    }

    fun selectRole(role: ChatbotRole) {
        _selectedRole.value = role
    }

    fun selectModelTier(tier: ChatModelTier) {
        _selectedModelTier.value = tier
    }

    fun dismissError() {
        _errorMessage.value = null
    }

    fun clearConversation() {
        activeChatJob?.cancel()
        _isGenerating.value = false
        _errorMessage.value = null
        lastFailedPrompt = null
        _messages.value = emptyList()
    }

    fun sendMessage(
        rawPrompt: String,
        subscriptions: List<Subscription>,
        settings: UserSettings
    ) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _isGenerating.value) return

        val role = _selectedRole.value
        val modelTier = _selectedModelTier.value
        val historySnapshot = _messages.value.filter { !it.isError && !it.isStreaming && it.text.isNotBlank() }

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            sender = ChatSender.USER,
            text = prompt
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val placeholderAssistantMsg = ChatMessage(
            id = assistantMsgId,
            sender = ChatSender.MODEL,
            text = "",
            isStreaming = true,
            roleBadge = role.badge,
            modelBadge = modelTier.badge
        )

        _draftInput.value = ""
        _errorMessage.value = null
        lastFailedPrompt = prompt
        _isGenerating.value = true
        _messages.update { it + userMsg + placeholderAssistantMsg }

        streamResponse(
            prompt = prompt,
            historySnapshot = historySnapshot,
            assistantMsgId = assistantMsgId,
            role = role,
            modelTier = modelTier,
            subscriptions = subscriptions,
            settings = settings
        )
    }

    fun retryLastMessage(
        subscriptions: List<Subscription>,
        settings: UserSettings
    ) {
        val promptToRetry = lastFailedPrompt ?: return
        if (_isGenerating.value) return

        val current = _messages.value
        // Remove trailing error/empty assistant placeholder if present, keep history before that user message
        val cleaned = current.dropLastWhile { it.sender == ChatSender.MODEL && (it.isError || it.text.isBlank()) }
        val lastUser = cleaned.lastOrNull()
        val historySnapshot = if (lastUser?.sender == ChatSender.USER && lastUser.text == promptToRetry) {
            cleaned.dropLast(1)
        } else {
            cleaned
        }.filter { !it.isError && !it.isStreaming && it.text.isNotBlank() }

        val role = _selectedRole.value
        val modelTier = _selectedModelTier.value
        val assistantMsgId = UUID.randomUUID().toString()
        val placeholderAssistantMsg = ChatMessage(
            id = assistantMsgId,
            sender = ChatSender.MODEL,
            text = "",
            isStreaming = true,
            roleBadge = role.badge,
            modelBadge = modelTier.badge
        )

        val baseList = if (lastUser?.sender == ChatSender.USER && lastUser.text == promptToRetry) {
            cleaned
        } else {
            cleaned + ChatMessage(sender = ChatSender.USER, text = promptToRetry)
        }

        _errorMessage.value = null
        _isGenerating.value = true
        _messages.value = baseList + placeholderAssistantMsg

        streamResponse(
            prompt = promptToRetry,
            historySnapshot = historySnapshot,
            assistantMsgId = assistantMsgId,
            role = role,
            modelTier = modelTier,
            subscriptions = subscriptions,
            settings = settings
        )
    }

    fun askAboutSubscription(
        subscription: Subscription,
        subscriptions: List<Subscription>,
        settings: UserSettings
    ) {
        val priceText = DateAndCurrencyUtils.formatMoney(subscription.price, subscription.currency)
        val prompt = "Review my ${subscription.name} (${subscription.planName.ifBlank { "Standard" }}, $priceText ${subscription.billingCycleEnum.shortLabel}) plan. Should I keep, downgrade, bundle, or cancel it?"
        sendMessage(prompt, subscriptions, settings)
    }

    private fun streamResponse(
        prompt: String,
        historySnapshot: List<ChatMessage>,
        assistantMsgId: String,
        role: ChatbotRole,
        modelTier: ChatModelTier,
        subscriptions: List<Subscription>,
        settings: UserSettings
    ) {
        activeChatJob?.cancel()
        activeChatJob = viewModelScope.launch {
            try {
                chatRepository.sendMessageStream(
                    userMessage = prompt,
                    historyMessages = historySnapshot,
                    role = role,
                    modelTier = modelTier,
                    subscriptions = subscriptions,
                    settings = settings
                ).collect { streamedText ->
                    _messages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantMsgId) {
                                msg.copy(text = streamedText, isStreaming = true)
                            } else {
                                msg
                            }
                        }
                    }
                }
                _messages.update { list ->
                    list.map { msg ->
                        if (msg.id == assistantMsgId) {
                            msg.copy(isStreaming = false)
                        } else {
                            msg
                        }
                    }
                }
                lastFailedPrompt = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat turn failed", e)
                val friendly = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not reach Gemini. Please check your connection and try again."
                _messages.update { list ->
                    list.filterNot { it.id == assistantMsgId && it.text.isBlank() }
                        .map { msg ->
                            if (msg.id == assistantMsgId) msg.copy(isStreaming = false, isError = true) else msg
                        }
                }
                _errorMessage.value = friendly
            } finally {
                _isGenerating.value = false
            }
        }
    }

    private companion object {
        const val TAG = "AiChatViewModel"
    }
}
