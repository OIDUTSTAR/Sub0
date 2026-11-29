package com.example.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.net.toUri
import com.example.domain.model.CurrencyCode
import com.example.domain.model.Subscription
import java.util.Locale

data class InstalledUpiApp(
    val packageName: String,
    val appName: String
)

object UpiIntentHelper {
    // Note: Silent UPI AutoPay / recurring auto-debit mandates require integrating a certified
    // payment gateway (such as Razorpay Subscriptions / Mandate API) and merchant onboarding,
    // which can be added in a future release. SUB0 intentionally uses zero-custody UPI deep links.

    fun isValidUpiId(raw: String): Boolean {
        val trimmed = raw.trim()
        val atIndex = trimmed.indexOf('@')
        return trimmed.isNotEmpty() &&
            trimmed.length <= 120 &&
            atIndex > 0 &&
            atIndex < trimmed.lastIndex &&
            !trimmed.contains(' ')
    }

    fun canLaunchUpiPayment(subscription: Subscription): Pair<Boolean, String?> {
        if (!isValidUpiId(subscription.upiId)) {
            return false to "Enter a valid UPI ID (e.g., merchant@upi) to pay via UPI."
        }
        if (subscription.currencyEnum != CurrencyCode.INR) {
            return false to "UPI supports INR payments only. Open the service's billing website for ${subscription.currencyEnum.name}."
        }
        if (!subscription.price.isFinite() || subscription.price <= 0.0) {
            return false to "UPI payment requires an amount greater than ₹0."
        }
        return true to null
    }

    fun buildUpiPayUri(subscription: Subscription): Uri {
        val safePrice = subscription.price.takeIf { it.isFinite() && it > 0.0 } ?: 1.0
        val formattedAmount = String.format(Locale.US, "%.2f", safePrice)
        val note = "SUB0 ${subscription.name} ${subscription.billingCycleEnum.label}".take(50)
        val txnRef = "SUB0${System.currentTimeMillis()}"
        return Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", subscription.upiId.trim())
            .appendQueryParameter("pn", subscription.name.trim().ifBlank { "Merchant" })
            .appendQueryParameter("tr", txnRef)
            .appendQueryParameter("am", formattedAmount)
            .appendQueryParameter("cu", CurrencyCode.INR.name)
            .appendQueryParameter("tn", note)
            .build()
    }

    fun queryInstalledUpiApps(context: Context): List<InstalledUpiApp> {
        val sampleUri = "upi://pay?pa=merchant@upi&pn=SUB0&am=1.00&cu=INR".toUri()
        val intent = Intent(Intent.ACTION_VIEW, sampleUri)
        val pm = context.packageManager

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }

        return resolveInfos
            .map { info ->
                InstalledUpiApp(
                    packageName = info.activityInfo.packageName,
                    appName = info.loadLabel(pm).toString()
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { preferredSortOrder(it.appName) }
    }

    private fun preferredSortOrder(appName: String): Int {
        val lower = appName.lowercase(Locale.US)
        return when {
            lower.contains("gpay") || lower.contains("google pay") -> 0
            lower.contains("phonepe") -> 1
            lower.contains("paytm") -> 2
            lower.contains("bhim") -> 3
            else -> 4
        }
    }

    fun launchUpiPayment(
        context: Context,
        subscription: Subscription,
        targetPackage: String? = null
    ): Boolean {
        val (valid, _) = canLaunchUpiPayment(subscription)
        if (!valid) return false
        val uri = buildUpiPayUri(subscription)
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            if (!targetPackage.isNullOrBlank()) {
                setPackage(targetPackage)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun isValidWebUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        val normalized = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) trimmed else "https://$trimmed"
        val parsed = runCatching { normalized.toUri() }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase(Locale.US)
        return (scheme == "http" || scheme == "https") && !parsed.host.isNullOrBlank()
    }

    fun launchBrowserBillingFallback(context: Context, url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false
        val normalized = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) trimmed else "https://$trimmed"
        val parsed = runCatching { normalized.toUri() }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase(Locale.US)
        if ((scheme != "http" && scheme != "https") || parsed.host.isNullOrBlank()) return false

        val intent = Intent(Intent.ACTION_VIEW, parsed).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
