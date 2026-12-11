package com.example.domain.model

enum class AdvisorActionType(val label: String) {
    CANCEL("Cancel"),
    DOWNGRADE("Downgrade"),
    BUNDLE("Bundle"),
    DUPLICATE("Duplicate"),
    SHARE_PLAN("Share Plan"),
    SWITCH_ANNUAL("Switch Annual"),
    KEEP("Keep");

    companion object {
        fun fromRaw(raw: String?): AdvisorActionType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: KEEP
    }
}

data class AdvisorRecommendation(
    val subscriptionName: String,
    val action: AdvisorActionType,
    val title: String,
    val reason: String,
    val estimatedMonthlySavings: Double,
    val cheaperAlternative: String,
    val isDuplicate: Boolean = false
)

data class AdvisorReport(
    val summary: String,
    val totalMonthlySavings: Double,
    val totalYearlySavings: Double,
    val recommendations: List<AdvisorRecommendation>
)
