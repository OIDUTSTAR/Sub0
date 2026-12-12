package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.example.util.FirebaseGuard
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthMissingActivityForRecaptchaException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.lang.ref.WeakReference
import java.util.concurrent.TimeUnit

private tailrec fun Context.findPhoneActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findPhoneActivity()
    else -> null
}

object PhoneAuthHelper {
    private const val TAG = "PhoneAuth"

    fun normalizePhoneNumber(rawInput: String): String {
        val cleaned = rawInput.trim().replace(Regex("[\\s\\-()]"), "")
        if (cleaned.isEmpty()) return ""
        return when {
            cleaned.startsWith("+") -> cleaned
            cleaned.length == 10 && cleaned.all { it.isDigit() } -> "+91$cleaned"
            else -> "+$cleaned"
        }
    }

    fun isValidE164(phoneNumber: String): Boolean =
        Regex("^\\+[1-9]\\d{7,14}$").matches(phoneNumber)

    fun startPhoneNumberVerification(
        context: Context,
        rawPhoneNumber: String,
        resendToken: PhoneAuthProvider.ForceResendingToken? = null,
        onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
        onVerificationSuccess: (uid: String) -> Unit,
        onVerificationFailed: (String) -> Unit
    ) {
        val activity = context.findPhoneActivity()
        if (activity == null) {
            onVerificationFailed("Phone verification requires an active Activity.")
            return
        }
        val activityRef = WeakReference(activity)

        val phoneNumber = normalizePhoneNumber(rawPhoneNumber)
        if (!isValidE164(phoneNumber)) {
            onVerificationFailed("Enter a valid mobile number with country code (e.g. +919876543210).")
            return
        }

        val auth = FirebaseGuard.authOrNull(context) ?: run {
            onVerificationFailed("Firebase authentication is not configured in this build.")
            return
        }
        // Apply the default app/device language for OTP SMS (use auth.setLanguageCode("...") to override)
        auth.useAppLanguage()

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                Log.d(TAG, "onVerificationCompleted: auto-signing in with PhoneAuthCredential")
                signInWithPhoneAuthCredential(
                    activityRef = activityRef,
                    credential = credential,
                    onVerificationSuccess = onVerificationSuccess,
                    onVerificationFailed = onVerificationFailed
                )
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.w(TAG, "onVerificationFailed", e)
                onVerificationFailed(mapPhoneAuthError(e))
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                Log.d(TAG, "onCodeSent: verificationId received")
                onCodeSent(verificationId, token)
            }
        }

        val builder = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        if (resendToken != null) {
            builder.setForceResendingToken(resendToken)
        }

        val options = builder.build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    fun verifyOtpCode(
        context: Context,
        verificationId: String?,
        code: String,
        onVerificationSuccess: (uid: String) -> Unit,
        onVerificationFailed: (String) -> Unit
    ) {
        val activity = context.findPhoneActivity()
        if (activity == null) {
            onVerificationFailed("Phone verification requires an active Activity.")
            return
        }
        if (verificationId.isNullOrBlank()) {
            onVerificationFailed("Verification session expired. Please request a new OTP.")
            return
        }
        val trimmedCode = code.trim()
        if (trimmedCode.length != 6 || !trimmedCode.all { it.isDigit() }) {
            onVerificationFailed("Please enter the 6-digit OTP sent to your phone.")
            return
        }

        val credential = PhoneAuthProvider.getCredential(verificationId, trimmedCode)
        signInWithPhoneAuthCredential(
            activityRef = WeakReference(activity),
            credential = credential,
            onVerificationSuccess = onVerificationSuccess,
            onVerificationFailed = onVerificationFailed
        )
    }

    private fun signInWithPhoneAuthCredential(
        activityRef: WeakReference<Activity>,
        credential: PhoneAuthCredential,
        onVerificationSuccess: (uid: String) -> Unit,
        onVerificationFailed: (String) -> Unit
    ) {
        val auth = FirebaseGuard.authOrNull() ?: run {
            onVerificationFailed("Firebase authentication is not configured in this build.")
            return
        }
        val task = auth.signInWithCredential(credential)
        val listener = { completedTask: com.google.android.gms.tasks.Task<com.google.firebase.auth.AuthResult> ->
            if (completedTask.isSuccessful) {
                Log.d(TAG, "signInWithCredential:success")
                val user = completedTask.result?.user
                val uid = user?.uid
                if (!uid.isNullOrBlank()) {
                    onVerificationSuccess(uid)
                } else {
                    onVerificationFailed("Firebase returned a null user.")
                }
            } else {
                val exception = completedTask.exception
                Log.w(TAG, "signInWithCredential:failure", exception)
                val message = if (exception is FirebaseAuthInvalidCredentialsException) {
                    "The verification code entered was invalid."
                } else {
                    mapPhoneAuthError(exception ?: Exception("Mobile OTP verification failed."))
                }
                onVerificationFailed(message)
            }
        }
        val activeActivity = activityRef.get()?.takeUnless { it.isDestroyed || it.isFinishing }
        if (activeActivity != null) {
            task.addOnCompleteListener(activeActivity, listener)
        } else {
            task.addOnCompleteListener(listener)
        }
    }

    private fun mapPhoneAuthError(e: Exception): String = when (e) {
        is FirebaseAuthInvalidCredentialsException ->
            "Invalid phone number or OTP code. Please check and try again."
        is FirebaseTooManyRequestsException ->
            "Too many verification attempts. SMS quota exceeded—please wait before trying again."
        is FirebaseAuthMissingActivityForRecaptchaException ->
            "reCAPTCHA verification requires an active screen. Please reopen the app and try again."
        else -> {
            val msg = e.localizedMessage.orEmpty()
            when {
                msg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) ||
                    msg.contains("not allowed", ignoreCase = true) ||
                    msg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ->
                    "Phone sign-in is not enabled yet in Firebase Console. Enable Authentication → Sign-in method → Phone, or use Continue with Google."
                msg.contains("siteKey", ignoreCase = true) ||
                    msg.contains("reCAPTCHA", ignoreCase = true) ||
                    msg.contains("MISSING_CLIENT_IDENTIFIER", ignoreCase = true) ||
                    msg.contains("Integrity", ignoreCase = true) ->
                    "Phone verification requires Play Integrity or reCAPTCHA Enterprise configured in Firebase Console (or a Firebase test phone number). Use Continue with Google to sign in."
                else -> msg.ifBlank { "Mobile OTP verification failed. Please try again." }
            }
        }
    }
}
