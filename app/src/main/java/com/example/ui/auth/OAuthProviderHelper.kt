package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.tasks.await

private tailrec fun Context.findOAuthActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findOAuthActivity()
    else -> null
}

enum class OAuthProviderType(
    val providerId: String,
    val displayName: String
) {
    GITHUB("github.com", "GitHub"),
    MICROSOFT("microsoft.com", "Microsoft"),
    APPLE("apple.com", "Apple")
}

object OAuthProviderHelper {
    private const val TAG = "OAuthAuth"

    fun checkPendingOAuthResult(
        onAuthSuccess: (uid: String) -> Unit,
        onAuthError: (String) -> Unit
    ) {
        val pending = Firebase.auth.pendingAuthResult ?: return
        pending
            .addOnSuccessListener { result ->
                val uid = result.user?.uid
                if (!uid.isNullOrBlank()) {
                    onAuthSuccess(uid)
                }
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Pending OAuth result failed", e)
                if (!isCancellationError(e)) {
                    onAuthError(mapOAuthError(e, "OAuth"))
                }
            }
    }

    fun launchOAuthSignIn(
        context: Context,
        providerType: OAuthProviderType,
        onAuthSuccess: (uid: String) -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: () -> Unit
    ) {
        val activity = context.findOAuthActivity()
        if (activity == null) {
            onAuthError("${providerType.displayName} sign-in requires an active Activity.")
            return
        }

        val auth = Firebase.auth
        val pendingTask = auth.pendingAuthResult
        if (pendingTask != null) {
            pendingTask
                .addOnSuccessListener { result ->
                    val uid = result.user?.uid
                    if (!uid.isNullOrBlank()) {
                        onAuthSuccess(uid)
                    } else {
                        onAuthError("${providerType.displayName} returned an empty session.")
                    }
                }
                .addOnFailureListener { e ->
                    if (isCancellationError(e)) {
                        onAuthCancelled()
                    } else {
                        onAuthError(mapOAuthError(e, providerType.displayName))
                    }
                }
            return
        }

        val provider = buildOAuthProvider(providerType)
        auth.startActivityForSignInWithProvider(activity, provider)
            .addOnSuccessListener { authResult ->
                val uid = authResult.user?.uid
                if (!uid.isNullOrBlank()) {
                    onAuthSuccess(uid)
                } else {
                    onAuthError("${providerType.displayName} sign-in returned a null user.")
                }
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "${providerType.displayName} OAuth failed", e)
                if (isCancellationError(e)) {
                    onAuthCancelled()
                } else {
                    onAuthError(mapOAuthError(e, providerType.displayName))
                }
            }
    }

    suspend fun reauthenticateOAuth(
        context: Context,
        user: FirebaseUser,
        providerId: String
    ): Result<Unit> {
        val activity = context.findOAuthActivity()
            ?: return Result.failure(IllegalStateException("Re-authentication requires an active screen."))
        val providerType = OAuthProviderType.entries.firstOrNull { it.providerId == providerId }
            ?: return Result.failure(IllegalArgumentException("Unsupported OAuth provider: $providerId"))
        return try {
            user.startActivityForReauthenticateWithProvider(activity, buildOAuthProvider(providerType)).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(mapOAuthError(e, providerType.displayName), e))
        }
    }

    fun describeLinkedProviders(user: FirebaseUser?): String {
        if (user == null) return "Local Device Storage"
        val labels = user.providerData
            .mapNotNull { info ->
                when (info.providerId) {
                    "google.com" -> "Google"
                    "phone" -> "Phone OTP"
                    "github.com" -> "GitHub"
                    "microsoft.com" -> "Microsoft"
                    "apple.com" -> "Apple"
                    "firebase" -> null
                    else -> info.providerId
                }
            }
            .distinct()
        val providerText = if (labels.isNotEmpty()) labels.joinToString(" · ") else "Firebase Account"
        val identifier = user.email?.takeIf { it.isNotBlank() }
            ?: user.phoneNumber?.takeIf { it.isNotBlank() }
            ?: user.displayName?.takeIf { it.isNotBlank() }
        return if (identifier != null) "$providerText · $identifier" else providerText
    }

    private fun buildOAuthProvider(type: OAuthProviderType): OAuthProvider {
        val builder = OAuthProvider.newBuilder(type.providerId)
        when (type) {
            OAuthProviderType.GITHUB -> {
                builder.setScopes(listOf("read:user", "user:email"))
            }
            OAuthProviderType.MICROSOFT -> {
                builder.setScopes(listOf("User.Read"))
                builder.addCustomParameter("prompt", "select_account")
            }
            OAuthProviderType.APPLE -> {
                builder.setScopes(listOf("email", "name"))
            }
        }
        return builder.build()
    }

    private fun isCancellationError(e: Exception): Boolean {
        val code = (e as? FirebaseAuthException)?.errorCode.orEmpty()
        val msg = e.message.orEmpty()
        return code == "ERROR_WEB_CONTEXT_CANCELED" ||
            msg.contains("canceled", ignoreCase = true) ||
            msg.contains("cancelled", ignoreCase = true)
    }

    private fun mapOAuthError(e: Exception, providerName: String): String {
        if (e is FirebaseAuthUserCollisionException) {
            return "An account already exists with this email under another provider. Sign in with your original provider first."
        }
        val msg = e.localizedMessage.orEmpty()
        val code = (e as? FirebaseAuthException)?.errorCode.orEmpty()
        return when {
            code == "ERROR_OPERATION_NOT_ALLOWED" ||
                msg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ||
                msg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) ||
                msg.contains("not enabled", ignoreCase = true) ->
                "$providerName sign-in is not enabled yet in Firebase Console. Enable Authentication → Sign-in method → $providerName, or continue with Google or Phone OTP."
            msg.contains("network", ignoreCase = true) ->
                "Network error connecting to $providerName. Check your internet connection and try again."
            else -> msg.ifBlank { "$providerName sign-in failed. Please try again." }
        }
    }
}
