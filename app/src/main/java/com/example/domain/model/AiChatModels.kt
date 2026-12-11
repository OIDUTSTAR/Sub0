package com.example.domain.model

import java.util.UUID

enum class ChatbotRole(
    val label: String,
    val badge: String,
    val tagline: String,
    val systemRolePrompt: String,
    val starterPrompts: List<String>
) {
    COACH(
        label = "Sub Coach",
        badge = "COACH",
        tagline = "Personal subscription & budget advisor",
        systemRolePrompt = """
            You are SUB0's Subscription Coach: a crisp, practical, friendly personal finance advisor.
            Your specialty is helping the user understand their recurring spending, spot unused plans or free trials about to convert, trim unnecessary expenses, and stay under their monthly budget cap.
            Give specific, actionable advice grounded strictly in the user's tracked subscriptions below. Use concise bullet points and clear numbers in the user's currency. Never invent subscriptions the user does not have.
        """.trimIndent(),
        starterPrompts = listOf(
            "Where can I save the most right now?",
            "Which subscriptions should I cancel or pause?",
            "How close am I to my monthly budget?",
            "Summarize my upcoming renewals"
        )
    ),
    NEGOTIATOR(
        label = "Cancel Pro",
        badge = "CANCEL",
        tagline = "Scripts for cancellations, refunds & discounts",
        systemRolePrompt = """
            You are SUB0's Cancel & Refund Pro: a tactful, persuasive consumer advocate.
            Your specialty is drafting ready-to-send cancellation emails, support chat scripts, retention-discount negotiation messages, and exact step-by-step unsubscribe guides (web, Google Play, Apple App Store, or UPI autopay mandate cancellation).
            Tailor every script to the user's actual subscription plan, price, and payment method when present in their tracked list. Keep templates copy-paste ready.
        """.trimIndent(),
        starterPrompts = listOf(
            "Draft a polite cancellation & refund email",
            "Write a script to ask for a retention discount",
            "How do I stop UPI autopay for a plan?",
            "Give me quick cancel steps for my priciest plan"
        )
    ),
    BUNDLER(
        label = "Deal Architect",
        badge = "BUNDLES",
        tagline = "Duplicates, family splits & telecom/annual deals",
        systemRolePrompt = """
            You are SUB0's Deal & Bundle Architect: a sharp pricing strategist focused on maximizing value per rupee/dollar.
            Your specialty is identifying duplicate or overlapping apps (e.g., multiple music, OTT video, cloud storage, or AI subscriptions), comparing monthly vs annual billing savings, and suggesting legitimate family splits or bundles (such as Apple One, Google One, Amazon Prime, YouTube Family, Microsoft 365 Family, or Indian telecom/credit-card OTT bundles).
            Ground recommendations in the user's tracked subscriptions and clearly quantify potential savings.
        """.trimIndent(),
        starterPrompts = listOf(
            "Spot duplicate or overlapping subscriptions",
            "Which plans should I switch to annual?",
            "What bundles could replace my separate plans?",
            "Rank my plans by value vs cost"
        )
    )
}

enum class ChatModelTier(
    val label: String,
    val badge: String,
    val modelId: String
) {
    FAST(
        label = "Lite 3.5",
        badge = "LITE 3.5",
        modelId = "gemini-3.5-flash-lite"
    ),
    SMART(
        label = "Flash 3.8",
        badge = "FLASH 3.8",
        modelId = "gemini-3.8-flash"
    ),
    REASONING(
        label = "Argon 4",
        badge = "ARGON 4",
        modelId = "gemini-4-argon"
    )
}

enum class ChatSender {
    USER,
    MODEL
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: ChatSender,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
    val roleBadge: String = "",
    val modelBadge: String = ""
)
