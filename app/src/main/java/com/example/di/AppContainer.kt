package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.R
import com.example.data.local.GuestDao
import com.example.data.local.LocalPrefsStore
import com.example.data.local.Sub0Database
import com.example.data.repository.AiAdvisorRepository
import com.example.data.repository.AiChatRepository
import com.example.data.repository.FirestoreSubscriptionRepository
import com.example.data.repository.GuestSubscriptionRepository
import com.example.data.repository.ServiceCatalogRepository
import com.example.data.repository.SubscriptionRepository
import com.example.util.FirebaseGuard
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val firestoreOrNull: FirebaseFirestore? by lazy {
        if (!FirebaseGuard.isAvailable(appContext)) return@lazy null
        runCatching {
            val databaseId = appContext.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(databaseId).apply {
                firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(persistentCacheSettings {})
                }
            }
        }.getOrNull()
    }

    val firestore: FirebaseFirestore
        get() = firestoreOrNull
            ?: throw IllegalStateException("Cloud sync is unavailable because Firebase is not configured in this build.")

    private val roomDb: Sub0Database by lazy {
        Room.databaseBuilder(appContext, Sub0Database::class.java, "sub0_guest.db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    val guestDao: GuestDao by lazy { roomDb.guestDao() }

    val localPrefsStore: LocalPrefsStore by lazy { LocalPrefsStore(appContext) }

    val aiAdvisorRepository: AiAdvisorRepository by lazy { AiAdvisorRepository() }

    val aiChatRepository: AiChatRepository by lazy { AiChatRepository() }

    val serviceCatalogRepository: ServiceCatalogRepository by lazy {
        ServiceCatalogRepository(firestoreOrNull)
    }

    fun createFirestoreRepository(uid: String): FirestoreSubscriptionRepository =
        FirestoreSubscriptionRepository(
            db = firestore,
            userId = uid,
            prefsStore = localPrefsStore
        )

    fun createGuestRepository(): SubscriptionRepository =
        GuestSubscriptionRepository(
            guestDao = guestDao,
            prefsStore = localPrefsStore
        )
}
