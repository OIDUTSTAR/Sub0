package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.domain.model.Payment
import com.example.domain.model.Subscription
import java.io.File

object CsvExporter {
    fun exportAndShare(
        context: Context,
        subscriptions: List<Subscription>,
        payments: List<Payment>
    ): Boolean {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(exportDir, "sub0_subscriptions_export.csv")

            val sb = StringBuilder()
            sb.appendLine("Type,Name,Category,Amount,Currency,BillingCycle,Status,NextRenewalDate,IsTrial,UpiId,Notes")
            subscriptions.forEach { sub ->
                sb.appendLine(
                    listOf(
                        "SUBSCRIPTION",
                        escapeCsv(sub.name),
                        escapeCsv(sub.categoryEnum.label),
                        sub.price.toString(),
                        sub.currency,
                        sub.billingCycleEnum.label,
                        sub.statusEnum.label,
                        escapeCsv(DateAndCurrencyUtils.formatDate(sub.nextRenewalDateMillis)),
                        sub.isTrial.toString(),
                        escapeCsv(sub.upiId),
                        escapeCsv(sub.notes)
                    ).joinToString(",")
                )
            }
            sb.appendLine()
            sb.appendLine("Type,SubscriptionName,Amount,Currency,PaidOn,PaymentApp")
            payments.forEach { pay ->
                sb.appendLine(
                    listOf(
                        "PAYMENT",
                        escapeCsv(pay.subscriptionName),
                        pay.amount.toString(),
                        pay.currency,
                        escapeCsv(DateAndCurrencyUtils.formatDate(pay.paidOnMillis)),
                        escapeCsv(pay.paymentAppName)
                    ).joinToString(",")
                )
            }

            outFile.writeText(sb.toString())

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "SUB0 Subscriptions Export")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Export SUB0 CSV").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun escapeCsv(value: String): String {
        val safe = if (value.isNotEmpty() && value[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$value"
        } else {
            value
        }
        val cleaned = safe.replace("\"", "\"\"")
        return if (cleaned.contains(",") || cleaned.contains("\n") || cleaned.contains("\r") || cleaned.contains("\"")) {
            "\"$cleaned\""
        } else {
            cleaned
        }
    }
}
