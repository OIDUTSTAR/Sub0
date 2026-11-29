package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ui.navigation.Sub0AppContent
import com.example.util.configureAppCheck

class MainActivity : ComponentActivity() {

    private var pendingPayNowSubscriptionId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        handlePayNowDeepLink(intent)
        enableEdgeToEdge()

        setContent {
            Sub0AppContent(
                pendingPayNowSubscriptionId = pendingPayNowSubscriptionId,
                onConsumePendingPayNow = { pendingPayNowSubscriptionId = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePayNowDeepLink(intent)
    }

    private fun handlePayNowDeepLink(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "sub0" && data.host == "paynow") {
            val subId = data.lastPathSegment
            if (!subId.isNullOrBlank()) {
                pendingPayNowSubscriptionId = subId
            }
        }
    }
}
