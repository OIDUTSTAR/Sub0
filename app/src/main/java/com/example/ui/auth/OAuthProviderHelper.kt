package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.example.util.FirebaseGuard
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.OAuthProvider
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
    APPLE("apple.com", "Apple"),
    TWITTER("twitter.com", "X"),
    YAHOO("yahoo.com", "Yahoo")
}

object OAuthProviderHelper {
    private const val TAG = "OAuthAuth"

    fun checkPendingOAuthResult(
        onAuthSuccess: (uid: String) -> Unit,
        onAuthError: (String) -> Unit
    ) {
        val pending = FirebaseGuard.authOrNull()?.pendingAuthResult ?: return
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

        val auth = FirebaseGuard.authOrNull(context) ?: run {
            onAuthError("Firebase authentication is not configured in this build.")
            return
        }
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

    suspend fun linkOAuthProvider(
        context: Context,
        user: FirebaseUser,
        providerType: OAuthProviderType
    ): Result<Unit> {
        val activity = context.findOAuthActivity()
            ?: return Result.failure(IllegalStateException("Linking ${providerType.displayName} requires an active screen."))
        return try {
            user.startActivityForLinkWithProvider(activity, buildOAuthProvider(providerType)).await()
            user.reload().await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (isCancellationError(e)) {
                Result.failure(IllegalStateException("${providerType.displayName} linking cancelled."))
            } else {
                Result.failure(Exception(mapOAuthError(e, providerType.displayName), e))
            }
        }
    }

    suspend fun unlinkProvider(
        user: FirebaseUser,
        providerId: String
    ): Result<Unit> {
        val activeProviders = user.providerData
            .map { it.providerId }
            .filter { it != "firebase" }
            .distinct()
        if (activeProviders.size <= 1) {
            return Result.failure(IllegalStateException("Keep at least one active sign-in method connected."))
        }
        return try {
            user.unlink(providerId).await()
            user.reload().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Could not unlink provider.", e))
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
                    "twitter.com" -> "X"
                    "yahoo.com" -> "Yahoo"
                    "password", "emailLink" -> "Email Link"
                    "custom" -> "Custom Token"
                    "firebase" -> null
                    else -> info.providerId
                }
            }
            .distinct()
        val providerText = if (labels.isNotEmpty()) labels.joinToString(" · ") else "Custom Token / Firebase"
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
            OAuthProviderType.TWITTER -> {
                // Twitter/X provider uses Firebase Console OAuth credentials
            }
            OAuthProviderType.YAHOO -> {
                builder.setScopes(listOf("profile", "email"))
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
            code == "ERROR_CREDENTIAL_ALREADY_IN_USE" ||
                msg.contains("CREDENTIAL_ALREADY_IN_USE", ignoreCase = true) ->
                "This $providerName account is already linked to another SUB0 user."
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
