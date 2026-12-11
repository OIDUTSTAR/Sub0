package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface Sub0Route {
    @Serializable data object Home : Sub0Route
    @Serializable data object ActiveSubscriptions : Sub0Route
    @Serializable data object Analytics : Sub0Route
    @Serializable data object AiAdvisor : Sub0Route
    @Serializable data object Settings : Sub0Route
    @Serializable data class AddEditSubscription(val subscriptionId: String? = null) : Sub0Route
    @Serializable data class SubscriptionDetail(val subscriptionId: String) : Sub0Route
    @Serializable data class CancelGuide(val subscriptionId: String) : Sub0Route
    @Serializable data object Budget : Sub0Route
    @Serializable data object NotificationSettings : Sub0Route
    @Serializable data class LegalDocument(val isPrivacyPolicy: Boolean = true) : Sub0Route
}
