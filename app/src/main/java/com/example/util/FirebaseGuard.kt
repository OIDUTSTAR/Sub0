package com.example.util

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

/**
 * Safely checks whether a default [FirebaseApp] has been configured/initialized
 * (for example, when a build omits `google-services.json`) so startup, auth,
 * background workers, and catalog reads degrade gracefully instead of crashing.
 */
object FirebaseGuard {
    fun isAvailable(context: Context? = null): Boolean {
        if (context != null) {
            if (FirebaseApp.getApps(context).isNotEmpty()) return true
            return runCatching { FirebaseApp.initializeApp(context) != null }.getOrDefault(false)
        }
        return runCatching {
            FirebaseApp.getInstance()
            true
        }.getOrDefault(false)
    }

    fun authOrNull(context: Context? = null): FirebaseAuth? {
        if (!isAvailable(context)) return null
        return runCatching { Firebase.auth }.getOrNull()
    }

    fun currentUserOrNull(context: Context? = null): FirebaseUser? =
        authOrNull(context)?.currentUser

    fun projectIdOrNull(context: Context? = null): String? {
        if (!isAvailable(context)) return null
        return runCatching {
            FirebaseApp.getInstance().options.projectId?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }
}
