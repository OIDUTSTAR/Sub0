package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import android.widget.Toast
import com.example.util.FirebaseGuard
import com.google.firebase.auth.FirebaseAuthException

private tailrec fun Context.findCustomTokenActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findCustomTokenActivity()
    else -> null
}

object CustomTokenAuthHelper {
    private const val TAG = "CustomTokenAuth"
    private val JWT_PATTERN = Regex("^[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+$")

    fun isPlausibleJwtFormat(rawToken: String): Boolean {
        val token = rawToken.trim()
        if (token.length !in 20..4096) return false
        return JWT_PATTERN.matches(token)
    }

    fun signInWithCustomToken(
        context: Context,
        rawCustomToken: String,
        onAuthSuccess: (uid: String) -> Unit,
        onAuthError: (String) -> Unit
    ) {
        val customToken = rawCustomToken.trim()
        if (!isPlausibleJwtFormat(customToken)) {
            onAuthError("Enter a valid JWT custom token issued by your backend.")
            return
        }

        val activity = context.findCustomTokenActivity()
        if (activity == null) {
            onAuthError("Custom token sign-in requires an active Activity.")
            return
        }

        val auth = FirebaseGuard.authOrNull(context) ?: run {
            onAuthError("Firebase authentication is not configured in this build.")
            return
        }
        auth.signInWithCustomToken(customToken)
            .addOnCompleteListener(activity) { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    if (user != null && user.uid.isNotBlank()) {
                        onAuthSuccess(user.uid)
                    } else {
                        onAuthError("Authentication succeeded, but user session was empty.")
                    }
                } else {
                    val exception = task.exception
                    Log.w(TAG, "Custom token authentication failed: ${exception?.javaClass?.simpleName}")
                    val message = when ((exception as? FirebaseAuthException)?.errorCode) {
                        "ERROR_INVALID_CUSTOM_TOKEN" ->
                            "Invalid custom token. Verify it was minted for this Firebase project."
                        "ERROR_CUSTOM_TOKEN_MISMATCH" ->
                            "Custom token belongs to a different Firebase project."
                        else -> exception?.localizedMessage ?: "Custom token authentication failed."
                    }
                    Toast.makeText(
                        context,
                        "Authentication failed: ${exception?.message ?: message}",
                        Toast.LENGTH_SHORT
                    ).show()
                    onAuthError(message)
                }
            }
    }
}
