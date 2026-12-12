package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.example.BuildConfig
import com.example.util.FirebaseGuard
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.actionCodeSettings

private tailrec fun Context.findEmailLinkActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findEmailLinkActivity()
    else -> null
}

object EmailLinkAuthHelper {
    private const val TAG = "EmailLinkAuth"
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun isValidEmail(rawEmail: String): Boolean {
        val email = rawEmail.trim()
        return email.length in 5..254 && EMAIL_REGEX.matches(email)
    }

    fun isPlausibleAuthLink(rawLink: String): Boolean {
        val link = rawLink.trim()
        if (!link.startsWith("https://", ignoreCase = true)) return false
        return link.contains("oobCode=", ignoreCase = true) ||
            link.contains("/__/auth/", ignoreCase = true)
    }

    fun sendSignInLink(
        context: Context,
        rawEmail: String,
        onLinkSent: (normalizedEmail: String) -> Unit,
        onError: (String) -> Unit
    ) {
        val email = rawEmail.trim()
        if (!isValidEmail(email)) {
            onError("Enter a valid email address to receive a sign-in link.")
            return
        }

        val auth = FirebaseGuard.authOrNull(context)
        val projectId = FirebaseGuard.projectIdOrNull(context)
        if (auth == null || projectId == null) {
            onError("Firebase project configuration is missing in this build.")
            return
        }

        val actionCodeSettings = actionCodeSettings {
            // Domain must be whitelisted in Firebase Console (authorized Firebase Hosting domain).
            url = "https://$projectId.firebaseapp.com/__/auth/action"
            // Must be true for in-app email link completion.
            handleCodeInApp = true
            setIOSBundleId(context.packageName)
            setAndroidPackageName(
                context.packageName,
                true, // installIfNotAvailable
                BuildConfig.VERSION_CODE.toString() // minimumVersion
            )
        }

        val activity = context.findEmailLinkActivity()
        val onComplete: (com.google.android.gms.tasks.Task<Void>) -> Unit = { task ->
            if (task.isSuccessful) {
                Log.d(TAG, "Email sent.")
                onLinkSent(email)
            } else {
                val exception = task.exception
                Log.w(TAG, "Failed to dispatch email link: ${exception?.javaClass?.simpleName}")
                onError(mapEmailLinkError(exception))
            }
        }

        if (activity != null) {
            auth.sendSignInLinkToEmail(email, actionCodeSettings)
                .addOnCompleteListener(activity, onComplete)
        } else {
            auth.sendSignInLinkToEmail(email, actionCodeSettings)
                .addOnCompleteListener(onComplete)
        }
    }

    fun completeSignInWithLink(
        context: Context,
        rawEmail: String,
        rawLink: String,
        onAuthSuccess: (uid: String) -> Unit,
        onError: (String) -> Unit
    ) {
        val email = rawEmail.trim()
        if (!isValidEmail(email)) {
            onError("Enter the email address you used to request the sign-in link.")
            return
        }

        val link = rawLink.trim()
        val auth = FirebaseGuard.authOrNull(context) ?: run {
            onError("Firebase project configuration is missing in this build.")
            return
        }
        if (!isPlausibleAuthLink(link) || !auth.isSignInWithEmailLink(link)) {
            onError("Paste the full https:// sign-in link from your email inbox.")
            return
        }

        val activity = context.findEmailLinkActivity()
        val onComplete: (com.google.android.gms.tasks.Task<com.google.firebase.auth.AuthResult>) -> Unit = { task ->
            if (task.isSuccessful) {
                val result = task.result
                val isNewUser = result?.additionalUserInfo?.isNewUser
                Log.d(TAG, "Successfully signed in with email link! isNewUser=$isNewUser")
                val uid = result?.user?.uid
                if (!uid.isNullOrBlank()) {
                    onAuthSuccess(uid)
                } else {
                    onError("Email link sign-in succeeded, but user session was empty.")
                }
            } else {
                val exception = task.exception
                Log.e(TAG, "Error signing in with email link", exception)
                onError(mapEmailLinkError(exception))
            }
        }

        if (activity != null) {
            auth.signInWithEmailLink(email, link)
                .addOnCompleteListener(activity, onComplete)
        } else {
            auth.signInWithEmailLink(email, link)
                .addOnCompleteListener(onComplete)
        }
    }

    fun linkWithEmailLink(
        context: Context,
        user: FirebaseUser,
        rawEmail: String,
        rawLink: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val email = rawEmail.trim()
        if (!isValidEmail(email)) {
            onError("Enter the email address you used to request the link.")
            return
        }

        val emailLink = rawLink.trim()
        val auth = FirebaseGuard.authOrNull(context) ?: run {
            onError("Firebase project configuration is missing in this build.")
            return
        }
        if (!isPlausibleAuthLink(emailLink) || !auth.isSignInWithEmailLink(emailLink)) {
            onError("Paste a valid https:// email sign-in link from your inbox.")
            return
        }

        val credential = EmailAuthProvider.getCredentialWithLink(email, emailLink)
        val activity = context.findEmailLinkActivity()
        val onComplete: (com.google.android.gms.tasks.Task<com.google.firebase.auth.AuthResult>) -> Unit = { task ->
            if (task.isSuccessful) {
                val result = task.result
                Log.d(
                    TAG,
                    "Successfully linked emailLink credential! isNewUser=${result?.additionalUserInfo?.isNewUser}"
                )
                user.reload().addOnCompleteListener { onSuccess() }
            } else {
                Log.e(TAG, "Error linking emailLink credential", task.exception)
                onError(mapEmailLinkError(task.exception))
            }
        }

        if (activity != null) {
            user.linkWithCredential(credential).addOnCompleteListener(activity, onComplete)
        } else {
            user.linkWithCredential(credential).addOnCompleteListener(onComplete)
        }
    }

    fun reauthenticateWithEmailLink(
        context: Context,
        user: FirebaseUser,
        rawEmail: String,
        rawLink: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val email = rawEmail.trim()
        if (!isValidEmail(email)) {
            onError("Enter the email address linked to this account.")
            return
        }

        val emailLink = rawLink.trim()
        val auth = FirebaseGuard.authOrNull(context) ?: run {
            onError("Firebase project configuration is missing in this build.")
            return
        }
        if (!isPlausibleAuthLink(emailLink) || !auth.isSignInWithEmailLink(emailLink)) {
            onError("Paste a valid https:// email sign-in link from your inbox.")
            return
        }

        val credential = EmailAuthProvider.getCredentialWithLink(email, emailLink)
        val activity = context.findEmailLinkActivity()
        val onComplete: (com.google.android.gms.tasks.Task<com.google.firebase.auth.AuthResult>) -> Unit = { task ->
            if (task.isSuccessful) {
                Log.d(TAG, "User is now successfully reauthenticated with emailLink")
                onSuccess()
            } else {
                Log.e(TAG, "Error reauthenticating", task.exception)
                onError(mapEmailLinkError(task.exception))
            }
        }

        if (activity != null) {
            user.reauthenticateAndRetrieveData(credential).addOnCompleteListener(activity, onComplete)
        } else {
            user.reauthenticateAndRetrieveData(credential).addOnCompleteListener(onComplete)
        }
    }

    private fun mapEmailLinkError(e: Exception?): String {
        val code = (e as? FirebaseAuthException)?.errorCode.orEmpty()
        val msg = e?.localizedMessage.orEmpty()
        return when {
            code == "ERROR_OPERATION_NOT_ALLOWED" ||
                msg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ||
                msg.contains("this operation is not allowed", ignoreCase = true) ||
                msg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) ||
                msg.contains("not enabled", ignoreCase = true) ->
                "Email Link sign-in is not enabled yet in Firebase Console. Enable Authentication → Sign-in method → Email/Password → Email link, or use Continue with Google."
            code == "ERROR_INVALID_ACTION_CODE" ||
                code == "ERROR_EXPIRED_ACTION_CODE" ->
                "This sign-in link has expired or already been used. Request a fresh link."
            code == "ERROR_CREDENTIAL_ALREADY_IN_USE" ||
                code == "ERROR_EMAIL_ALREADY_IN_USE" ->
                "This email address is already linked to another account."
            code == "ERROR_USER_DISABLED" ->
                "This account has been disabled. Contact support for help."
            else -> msg.ifBlank { "Email link authentication failed. Please try again." }
        }
    }
}
