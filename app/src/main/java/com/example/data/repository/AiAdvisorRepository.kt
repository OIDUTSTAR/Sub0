package com.example.data.repository

import android.util.Log
import com.example.domain.model.AdvisorActionType
import com.example.domain.model.AdvisorRecommendation
import com.example.domain.model.AdvisorReport
import com.example.domain.model.ChatModelTier
import com.example.domain.model.Subscription
import com.example.domain.model.UserSettings
import com.example.util.DateAndCurrencyUtils
import com.example.util.FirebaseGuard
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.crashlytics.crashlytics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

class AiAdvisorRepository {
    private val advisorSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Brief 2-sentence executive summary covering total spend, duplicate/unused alerts, and top bundle or cancel savings."),
            "totalMonthlySavings" to Schema.double(description = "Total estimated monthly savings across recommendations."),
            "totalYearlySavings" to Schema.double(description = "Total estimated annual savings across recommendations."),
            "recommendations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "subscriptionName" to Schema.string(description = "Name of the subscription(s) analyzed."),
                        "action" to Schema.enumeration(
                            values = listOf("CANCEL", "DOWNGRADE", "BUNDLE", "DUPLICATE", "SHARE_PLAN", "SWITCH_ANNUAL", "KEEP"),
                            description = "Recommended optimization action."
                        ),
                        "isDuplicate" to Schema.boolean(description = "True if this flags overlapping or duplicate services (e.g., two music or video services)."),
                        "title" to Schema.string(description = "Short punchy recommendation headline."),
                        "reason" to Schema.string(description = "Specific actionable explanation referencing actual plan, unused flag, duplicate overlap, or bundle option."),
                        "estimatedMonthlySavings" to Schema.double(description = "Estimated monthly savings in the user's currency."),
                        "cheaperAlternative" to Schema.string(description = "Suggested bundle, cheaper tier, family split, or free alternative.")
                    )
                ),
                description = "List of personalized subscription recommendations."
            )
        )
    )

    private val modelsByName = ConcurrentHashMap<String, GenerativeModel>()

    private fun getModel(modelId: String): GenerativeModel =
        modelsByName.getOrPut(modelId) {
            Firebase.ai.generativeModel(
                modelName = modelId,
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = advisorSchema
                }
            )
        }

    suspend fun analyzeSubscriptions(
        subscriptions: List<Subscription>,
        settings: UserSettings,
        modelId: String = ChatModelTier.FAST.modelId
    ): Result<AdvisorReport> {
        if (!FirebaseGuard.isAvailable()) {
            return Result.failure(
                IllegalStateException("AI Advisor requires Firebase configuration (google-services.json) in this build.")
            )
        }
        if (subscriptions.isEmpty()) {
            return Result.failure(IllegalStateException("Add at least one subscription before asking the AI Advisor."))
        }
        return try {
            val monthlyTotal = subscriptions.sumOf {
                DateAndCurrencyUtils.monthlyEquivalentIn(it, settings.currencyEnum)
            }
            val subscriptionLines = subscriptions.joinToString("\n") { sub ->
                val renewal = DateAndCurrencyUtils.formatDate(sub.nextRenewalDateMillis)
                "- ${sub.name} | plan=${sub.planName.ifBlank { "Standard" }} | category=${sub.categoryEnum.label} | price=${sub.price} ${sub.currency} | cycle=${sub.billingCycleEnum.label} | method=${sub.paymentMethodEnum.label} | status=${sub.statusEnum.label} | unused=${sub.isUnused} | isTrial=${sub.isTrial} | nextRenewal=$renewal | notes=${sub.notes.ifBlank { "none" }}"
            }

            val prompt = """
                You are SUB0's personal subscription optimization advisor.
                Analyze the user's real tracked subscriptions and monthly budget cap, then return structured optimization advice.
                Currency: ${settings.currency}
                Monthly Budget Cap: ${settings.monthlyBudget} ${settings.currency}
                Current Monthly Spend: $monthlyTotal ${settings.currency}

                Tracked Subscriptions:
                $subscriptionLines

                Instructions:
                1. Flag DUPLICATES & OVERLAPS (set isDuplicate=true and action=DUPLICATE or CANCEL when the user pays for overlapping tools such as Spotify + Apple Music, multiple cloud storage plans, or multiple OTT/AI tiers).
                2. Prioritize CANCELLING subscriptions marked unused=true or free trials about to convert.
                3. Suggest BUNDLES (action=BUNDLE) where telecom, Apple One, Google One, YouTube/Amazon Prime, or family plans save money.
                4. Suggest DOWNGRADE or SWITCH_ANNUAL for expensive monthly plans.
                5. Keep all savings figures realistic and strictly in ${settings.currency}.
            """.trimIndent()

            val response = withTimeout(60_000L) {
                getModel(modelId).generateContent(prompt)
            }
            val jsonText = response.text
                ?: throw IllegalStateException("AI Advisor returned an empty response.")

            val root = JSONObject(jsonText)
            val summary = root.optString("summary", "Analysis complete.")
            val totalMonthlySavings = root.optDouble("totalMonthlySavings", 0.0)
            val totalYearlySavings = root.optDouble("totalYearlySavings", totalMonthlySavings * 12.0)

            val recsArray = root.optJSONArray("recommendations")
            val recs = buildList {
                if (recsArray != null) {
                    for (i in 0 until recsArray.length()) {
                        val obj = recsArray.getJSONObject(i)
                        val action = AdvisorActionType.fromRaw(obj.optString("action", "KEEP"))
                        val isDup = obj.optBoolean("isDuplicate", action == AdvisorActionType.DUPLICATE)
                        add(
                            AdvisorRecommendation(
                                subscriptionName = obj.optString("subscriptionName", "Subscription"),
                                action = action,
                                title = obj.optString("title", "Review plan"),
                                reason = obj.optString("reason", ""),
                                estimatedMonthlySavings = obj.optDouble("estimatedMonthlySavings", 0.0),
                                cheaperAlternative = obj.optString("cheaperAlternative", ""),
                                isDuplicate = isDup
                            )
                        )
                    }
                }
            }

            Result.success(
                AdvisorReport(
                    summary = summary,
                    totalMonthlySavings = totalMonthlySavings,
                    totalYearlySavings = totalYearlySavings,
                    recommendations = recs
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Advisor timed out", e)
            runCatching { Firebase.crashlytics.recordException(e) }
            Result.failure(Exception("AI Advisor timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Advisor failed", e)
            runCatching { Firebase.crashlytics.recordException(e) }
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "AiAdvisorRepository"
    }
}
