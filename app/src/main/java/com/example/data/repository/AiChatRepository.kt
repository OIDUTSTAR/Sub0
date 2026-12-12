package com.example.data.repository

import android.util.Log
import com.example.domain.model.ChatMessage
import com.example.domain.model.ChatModelTier
import com.example.domain.model.ChatSender
import com.example.domain.model.ChatbotRole
import com.example.domain.model.Subscription
import com.example.domain.model.UserSettings
import com.example.util.DateAndCurrencyUtils
import com.example.util.FirebaseGuard
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.crashlytics.crashlytics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

class AiChatRepository {

    fun buildSystemInstruction(
        role: ChatbotRole,
        subscriptions: List<Subscription>,
        settings: UserSettings
    ): String {
        val monthlyTotal = subscriptions.sumOf {
            DateAndCurrencyUtils.monthlyEquivalentIn(it, settings.currencyEnum)
        }
        val budgetLine = if (settings.monthlyBudget > 0.0) {
            DateAndCurrencyUtils.formatMoney(settings.monthlyBudget, settings.currency)
        } else {
            "Not set"
        }
        val formattedTotal = DateAndCurrencyUtils.formatMoney(monthlyTotal, settings.currency)

        val subscriptionSnapshot = if (subscriptions.isEmpty()) {
            "No subscriptions are currently tracked in SUB0."
        } else {
            subscriptions.joinToString("\n") { sub ->
                val renewal = DateAndCurrencyUtils.formatDate(sub.nextRenewalDateMillis)
                "- ${sub.name} | plan=${sub.planName.ifBlank { "Standard" }} | category=${sub.categoryEnum.label} | price=${sub.price} ${sub.currency} | cycle=${sub.billingCycleEnum.label} | method=${sub.paymentMethodEnum.label} | status=${sub.statusEnum.label} | unused=${sub.isUnused} | isTrial=${sub.isTrial} | nextRenewal=$renewal | notes=${sub.notes.ifBlank { "none" }}"
            }
        }

        return """
            ${role.systemRolePrompt}

            User Financial Snapshot:
            - Preferred Currency: ${settings.currency}
            - Estimated Monthly Subscription Total: $formattedTotal
            - Monthly Budget Cap: $budgetLine
            - Total Tracked Subscriptions: ${subscriptions.size}

            Tracked Subscriptions:
            $subscriptionSnapshot

            Response Guidelines:
            - Keep answers clear, structured, and easy to skim on mobile.
            - Reference real subscription names, prices, and renewal dates from the snapshot above when relevant.
            - If the user has no tracked subscriptions yet, still help with their question and mention they can add plans in SUB0 for tailored math.
        """.trimIndent()
    }

    fun sendMessageStream(
        userMessage: String,
        historyMessages: List<ChatMessage>,
        role: ChatbotRole,
        modelTier: ChatModelTier,
        subscriptions: List<Subscription>,
        settings: UserSettings
    ): Flow<String> = flow {
        if (!FirebaseGuard.isAvailable()) {
            throw IllegalStateException("Gemini Chat requires Firebase configuration (google-services.json) in this build.")
        }
        val systemText = buildSystemInstruction(
            role = role,
            subscriptions = subscriptions,
            settings = settings
        )

        val model = createGenerativeModel(
            modelId = modelTier.modelId,
            systemInstructionText = systemText
        )

        val sdkHistory: List<Content> = historyMessages
            .filter { !it.isError && !it.isStreaming && it.text.isNotBlank() }
            .map { msg ->
                val roleName = if (msg.sender == ChatSender.USER) "user" else "model"
                content(roleName) { text(msg.text) }
            }

        val chat = model.startChat(history = sdkHistory)
        val accumulated = StringBuilder()

        try {
            withTimeout(CHAT_TIMEOUT_MS) {
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        accumulated.append(piece)
                        emit(accumulated.toString())
                    }
                }
            }
            if (accumulated.isBlank()) {
                throw IllegalStateException("Gemini returned an empty response. Please try again.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini chat timed out", e)
            runCatching { Firebase.crashlytics.recordException(e) }
            throw IllegalStateException("Gemini chat timed out after 60 seconds. Please retry.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini chat failed", e)
            runCatching { Firebase.crashlytics.recordException(e) }
            throw e
        }
    }

    private fun createGenerativeModel(
        modelId: String,
        systemInstructionText: String
    ) = Firebase.ai.generativeModel(
        modelName = modelId,
        generationConfig = generationConfig {
            temperature = 0.65f
        },
        systemInstruction = content { text(systemInstructionText) }
    )

    private companion object {
        const val TAG = "AiChatRepository"
        const val CHAT_TIMEOUT_MS = 60_000L
    }
}
