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
import com.example.util.FirebaseGuard
import com.example.util.configureAppCheck
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {

    private var auth: FirebaseAuth? = null
    private var pendingPayNowSubscriptionId by mutableStateOf<String?>(null)
    private var pendingEmailSignInLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        // Step 2: Initialize Firebase Auth when Firebase is configured
        auth = FirebaseGuard.authOrNull(this)

        handleIncomingIntent(intent)
        enableEdgeToEdge()

        setContent {
            Sub0AppContent(
                pendingPayNowSubscriptionId = pendingPayNowSubscriptionId,
                onConsumePendingPayNow = { pendingPayNowSubscriptionId = null },
                pendingEmailSignInLink = pendingEmailSignInLink,
                onConsumePendingEmailLink = { pendingEmailSignInLink = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "sub0" && data.host == "paynow") {
            val subId = data.lastPathSegment
            if (!subId.isNullOrBlank()) {
                pendingPayNowSubscriptionId = subId
            }
            return
        }
        val rawUrl = data.toString()
        val firebaseAuth = auth
        if (firebaseAuth != null && rawUrl.isNotBlank() && firebaseAuth.isSignInWithEmailLink(rawUrl)) {
            pendingEmailSignInLink = rawUrl
        }
    }
}
