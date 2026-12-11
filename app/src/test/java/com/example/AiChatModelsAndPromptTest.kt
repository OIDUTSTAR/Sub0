package com.example

import com.example.data.repository.AiChatRepository
import com.example.domain.model.BillingCycle
import com.example.domain.model.ChatMessage
import com.example.domain.model.ChatModelTier
import com.example.domain.model.ChatSender
import com.example.domain.model.ChatbotRole
import com.example.domain.model.CurrencyCode
import com.example.domain.model.Subscription
import com.example.domain.model.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiChatModelsAndPromptTest {

    private val repo = AiChatRepository()

    @Test
    fun `all chatbot roles have distinct badges, system instructions, and starter prompts`() {
        val roles = ChatbotRole.entries
        assertEquals(3, roles.size)
        assertEquals(roles.size, roles.map { it.badge }.toSet().size)
        roles.forEach { role ->
            assertTrue(role.systemRolePrompt.isNotBlank())
            assertTrue(role.starterPrompts.size >= 3)
        }
    }

    @Test
    fun `model tiers map to supported Gemini 3x and 4x models`() {
        assertEquals("gemini-3.5-flash-lite", ChatModelTier.FAST.modelId)
        assertEquals("gemini-3.8-flash", ChatModelTier.SMART.modelId)
        assertEquals("gemini-4-argon", ChatModelTier.REASONING.modelId)
    }

    @Test
    fun `buildSystemInstruction injects tracked subscriptions, unused flags, and budget cap`() {
        val settings = UserSettings(
            currency = CurrencyCode.INR.name,
            monthlyBudget = 2000.0
        )
        val subs = listOf(
            Subscription(
                id = "s1",
                name = "Netflix",
                planName = "Standard HD",
                price = 649.0,
                currency = CurrencyCode.INR.name,
                billingCycle = BillingCycle.MONTHLY.name,
                isUnused = true
            ),
            Subscription(
                id = "s2",
                name = "Spotify",
                planName = "Individual",
                price = 119.0,
                currency = CurrencyCode.INR.name,
                billingCycle = BillingCycle.MONTHLY.name
            )
        )

        val instruction = repo.buildSystemInstruction(
            role = ChatbotRole.NEGOTIATOR,
            subscriptions = subs,
            settings = settings
        )

        assertTrue(instruction.contains("Cancel & Refund Pro"))
        assertTrue(instruction.contains("Netflix"))
        assertTrue(instruction.contains("Standard HD"))
        assertTrue(instruction.contains("unused=true"))
        assertTrue(instruction.contains("Spotify"))
        assertTrue(instruction.contains("Total Tracked Subscriptions: 2"))
        assertTrue(instruction.contains("Preferred Currency: INR"))
    }

    @Test
    fun `buildSystemInstruction handles empty subscription list gracefully`() {
        val instruction = repo.buildSystemInstruction(
            role = ChatbotRole.COACH,
            subscriptions = emptyList(),
            settings = UserSettings(currency = CurrencyCode.USD.name, monthlyBudget = 0.0)
        )

        assertTrue(instruction.contains("No subscriptions are currently tracked in SUB0."))
        assertTrue(instruction.contains("Monthly Budget Cap: Not set"))
    }

    @Test
    fun `chat messages assign unique ids by default`() {
        val first = ChatMessage(sender = ChatSender.USER, text = "Hello")
        val second = ChatMessage(sender = ChatSender.MODEL, text = "Hi there")
        assertFalse(first.id == second.id)
    }
}
