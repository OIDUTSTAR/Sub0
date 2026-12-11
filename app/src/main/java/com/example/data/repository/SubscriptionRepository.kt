package com.example.data.repository

import com.example.data.local.GuestDao
import com.example.data.local.GuestPaymentEntity
import com.example.data.local.GuestSubscriptionEntity
import com.example.data.local.LocalPrefsStore
import com.example.domain.model.Payment
import com.example.domain.model.Subscription
import com.example.domain.model.UserSettings
import com.example.util.DateAndCurrencyUtils
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

interface SubscriptionRepository {
    fun observeSubscriptions(): Flow<List<Subscription>>
    fun observePayments(): Flow<List<Payment>>
    fun observeSettings(): Flow<UserSettings>

    suspend fun addSubscription(subscription: Subscription): Result<String>
    suspend fun addSubscriptionsBatch(subscriptions: List<Subscription>): Result<Unit>
    suspend fun updateSubscription(subscription: Subscription): Result<Unit>
    suspend fun deleteSubscription(subscriptionId: String): Result<Unit>
    suspend fun recordPaymentAndAdvanceRenewal(subscription: Subscription, paymentAppName: String): Result<Unit>
    suspend fun saveSettings(settings: UserSettings): Result<Unit>
    suspend fun deleteAllUserData(): Result<Unit>
}

class FirestoreSubscriptionRepository(
    private val db: FirebaseFirestore,
    private val userId: String,
    private val prefsStore: LocalPrefsStore,
    private val auth: FirebaseAuth = Firebase.auth
) : SubscriptionRepository {

    private fun requireActiveUid(): String {
        val current = auth.currentUser?.uid
        check(!current.isNullOrBlank() && current == userId) {
            "User must be signed in before accessing Firestore."
        }
        return current
    }

    private fun subsCollection() =
        db.collection("users").document(userId).collection("subscriptions")

    private fun paymentsCollection() =
        db.collection("users").document(userId).collection("payments")

    private fun settingsDoc() =
        db.collection("users").document(userId).collection("settings").document("preferences")

    private suspend fun getSettingsSnapshotWithOfflineFallback(): DocumentSnapshot? {
        val docRef = settingsDoc()
        return try {
            docRef.get().await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                runCatching { docRef.get(Source.CACHE).await() }.getOrNull()
            } else {
                throw e
            }
        }
    }

    override fun observeSubscriptions(): Flow<List<Subscription>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/subscriptions"
        emitAll(
            subsCollection()
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Subscription::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.nextRenewalDateMillis }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observePayments(): Flow<List<Payment>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/payments"
        emitAll(
            paymentsCollection()
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Payment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.paidOnMillis }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeSettings(): Flow<UserSettings> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(UserSettings())
            return@flow
        }
        val path = "users/$userId/settings/preferences"
        emitAll(
            settingsDoc()
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: UserSettings(
                        id = "preferences",
                        userId = userId,
                        displayName = auth.currentUser?.displayName.orEmpty()
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun addSubscription(subscription: Subscription): Result<String> {
        var path = "users/$userId/subscriptions"
        return try {
            val uid = requireActiveUid()
            require(subscription.name.trim().isNotEmpty()) { "Service name is required." }
            require(subscription.price.isFinite() && subscription.price in 0.0..10_000_000.0) {
                "Price must be between 0 and 10,000,000."
            }
            val docRef = if (subscription.id.isNotBlank()) {
                subsCollection().document(subscription.id)
            } else {
                subsCollection().document()
            }
            path = docRef.path
            docRef.set(subscription.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun addSubscriptionsBatch(subscriptions: List<Subscription>): Result<Unit> {
        val path = "users/$userId/subscriptions"
        return try {
            val uid = requireActiveUid()
            val validSubs = subscriptions.filter {
                it.name.trim().isNotEmpty() && it.price.isFinite() && it.price in 0.0..10_000_000.0
            }
            if (validSubs.isEmpty()) return Result.success(Unit)
            validSubs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { sub ->
                    val docRef = subsCollection().document()
                    batch.set(docRef, sub.toCreateMap(uid))
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateSubscription(subscription: Subscription): Result<Unit> {
        var path = "users/$userId/subscriptions/${subscription.id}"
        return try {
            requireActiveUid()
            require(subscription.id.isNotBlank()) { "Subscription ID is missing." }
            require(subscription.name.trim().isNotEmpty()) { "Service name is required." }
            require(subscription.price.isFinite() && subscription.price in 0.0..10_000_000.0) {
                "Price must be between 0 and 10,000,000."
            }
            val docRef = subsCollection().document(subscription.id)
            path = docRef.path
            docRef.update(subscription.toUpdateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteSubscription(subscriptionId: String): Result<Unit> {
        val path = "users/$userId/subscriptions/$subscriptionId"
        return try {
            requireActiveUid()
            require(subscriptionId.isNotBlank()) { "Subscription ID is missing." }
            subsCollection().document(subscriptionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun recordPaymentAndAdvanceRenewal(
        subscription: Subscription,
        paymentAppName: String
    ): Result<Unit> {
        val path = "users/$userId/payments"
        return try {
            val uid = requireActiveUid()
            require(subscription.id.isNotBlank()) { "Subscription ID is missing." }
            val nowMillis = System.currentTimeMillis()
            val anchorDay = DateAndCurrencyUtils.millisToLocalDate(subscription.startDateMillis).dayOfMonth
            val nextMillis = DateAndCurrencyUtils.advanceDateByCycle(
                fromMillis = subscription.nextRenewalDateMillis,
                cycle = subscription.billingCycleEnum,
                anchorDayOfMonth = anchorDay
            )
            val payment = Payment(
                userId = uid,
                subscriptionId = subscription.id,
                subscriptionName = subscription.name,
                amount = subscription.price,
                currency = subscription.currencyEnum.name,
                paidOnMillis = nowMillis,
                paymentAppName = paymentAppName
            )
            val updatedSub = subscription.copy(
                nextRenewalDateMillis = nextMillis,
                isTrial = false,
                trialEndDateMillis = null
            )
            val batch = db.batch()
            val payRef = paymentsCollection().document()
            batch.set(payRef, payment.toCreateMap(uid))
            batch.update(subsCollection().document(subscription.id), updatedSub.toUpdateMap())
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addPaymentRecord(payment: Payment): Result<Unit> {
        var path = "users/$userId/payments"
        return try {
            val uid = requireActiveUid()
            require(payment.subscriptionId.isNotBlank()) { "Subscription ID is missing." }
            require(payment.amount.isFinite() && payment.amount >= 0.0) { "Amount cannot be negative." }
            val payRef = paymentsCollection().document()
            path = payRef.path
            payRef.set(payment.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveSettings(settings: UserSettings): Result<Unit> {
        val path = "users/$userId/settings/preferences"
        return try {
            val uid = requireActiveUid()
            val docRef = settingsDoc()
            val existing = getSettingsSnapshotWithOfflineFallback()
            if (existing?.exists() == true) {
                docRef.update(settings.toUpdateMap()).await()
            } else {
                docRef.set(settings.toCreateMap(uid)).await()
            }
            prefsStore.setAppThemeMode(settings.themeModeEnum)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun hasRemoteSettings(): Boolean {
        return runCatching { getSettingsSnapshotWithOfflineFallback()?.exists() == true }.getOrDefault(false)
    }

    suspend fun ensureUserSettingsInitialized(displayName: String): Result<Unit> {
        val path = "users/$userId/settings/preferences"
        return try {
            val uid = requireActiveUid()
            val docRef = settingsDoc()
            val existing = getSettingsSnapshotWithOfflineFallback()
            if (existing == null || !existing.exists()) {
                val initialTheme = prefsStore.getAppThemeModeSnapshot().name
                val initialSettings = UserSettings(
                    id = "preferences",
                    userId = uid,
                    displayName = displayName.trim().take(80),
                    themeMode = initialTheme
                )
                docRef.set(initialSettings.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteAllUserData(): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireActiveUid()
            val subs = subsCollection().get().await()
            val pays = paymentsCollection().get().await()
            val refsToDelete = buildList {
                subs.documents.forEach { add(it.reference) }
                pays.documents.forEach { add(it.reference) }
                add(settingsDoc())
            }
            refsToDelete.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}

class GuestSubscriptionRepository(
    private val guestDao: GuestDao,
    private val prefsStore: LocalPrefsStore
) : SubscriptionRepository {

    override fun observeSubscriptions(): Flow<List<Subscription>> =
        guestDao.observeSubscriptions().map { list -> list.map { it.toDomain() } }

    override fun observePayments(): Flow<List<Payment>> =
        guestDao.observePayments().map { list -> list.map { it.toDomain() } }

    override fun observeSettings(): Flow<UserSettings> = prefsStore.guestSettingsFlow

    override suspend fun addSubscription(subscription: Subscription): Result<String> = try {
        require(subscription.name.trim().isNotEmpty()) { "Service name is required." }
        require(subscription.price.isFinite() && subscription.price in 0.0..10_000_000.0) {
            "Price must be between 0 and 10,000,000."
        }
        val entity = GuestSubscriptionEntity.fromDomain(subscription)
        guestDao.insertSubscription(entity)
        Result.success(entity.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun addSubscriptionsBatch(subscriptions: List<Subscription>): Result<Unit> = try {
        val entities = subscriptions
            .filter { it.name.trim().isNotEmpty() && it.price.isFinite() && it.price >= 0.0 }
            .map { GuestSubscriptionEntity.fromDomain(it) }
        guestDao.insertSubscriptions(entities)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateSubscription(subscription: Subscription): Result<Unit> = try {
        require(subscription.id.isNotBlank()) { "Subscription ID is missing." }
        require(subscription.name.trim().isNotEmpty()) { "Service name is required." }
        guestDao.updateSubscription(GuestSubscriptionEntity.fromDomain(subscription))
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteSubscription(subscriptionId: String): Result<Unit> = try {
        guestDao.deleteSubscriptionById(subscriptionId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun recordPaymentAndAdvanceRenewal(
        subscription: Subscription,
        paymentAppName: String
    ): Result<Unit> = try {
        val nowMillis = System.currentTimeMillis()
        val anchorDay = DateAndCurrencyUtils.millisToLocalDate(subscription.startDateMillis).dayOfMonth
        val nextMillis = DateAndCurrencyUtils.advanceDateByCycle(
            fromMillis = subscription.nextRenewalDateMillis,
            cycle = subscription.billingCycleEnum,
            anchorDayOfMonth = anchorDay
        )
        val payment = Payment(
            userId = "guest",
            subscriptionId = subscription.id,
            subscriptionName = subscription.name,
            amount = subscription.price,
            currency = subscription.currencyEnum.name,
            paidOnMillis = nowMillis,
            paymentAppName = paymentAppName
        )
        guestDao.insertPayment(GuestPaymentEntity.fromDomain(payment))
        val updated = subscription.copy(
            nextRenewalDateMillis = nextMillis,
            isTrial = false,
            trialEndDateMillis = null
        )
        guestDao.updateSubscription(GuestSubscriptionEntity.fromDomain(updated))
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun saveSettings(settings: UserSettings): Result<Unit> = try {
        prefsStore.saveGuestSettings(settings)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteAllUserData(): Result<Unit> = try {
        guestDao.clearSubscriptions()
        guestDao.clearPayments()
        prefsStore.setGuestMode(false)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

object GuestMigrationHelper {
    suspend fun migrateGuestDataIfPresent(
        guestDao: GuestDao,
        prefsStore: LocalPrefsStore,
        firestoreRepo: FirestoreSubscriptionRepository,
        defaultDisplayName: String = ""
    ): Result<Int> = try {
        val guestSubs = guestDao.getAllSubscriptionsOnce().map { it.toDomain() }
        val guestPayments = guestDao.getAllPaymentsOnce().map { it.toDomain() }
        if (guestSubs.isNotEmpty()) {
            val idMap = mutableMapOf<String, String>()
            for (sub in guestSubs) {
                val createdId = firestoreRepo.addSubscription(sub.copy(id = "")).getOrThrow()
                idMap[sub.id] = createdId
                guestDao.deleteSubscriptionById(sub.id)
            }
            for (pay in guestPayments) {
                val newSubId = idMap[pay.subscriptionId] ?: continue
                firestoreRepo.addPaymentRecord(pay.copy(id = "", subscriptionId = newSubId)).getOrThrow()
            }
            if (!firestoreRepo.hasRemoteSettings()) {
                val guestSettings = prefsStore.getGuestSettingsSnapshot()
                val preservedName = guestSettings.displayName
                    .takeIf { it.isNotBlank() && !it.equals("Guest", ignoreCase = true) }
                    ?: defaultDisplayName
                firestoreRepo.saveSettings(guestSettings.copy(displayName = preservedName))
            }
            guestDao.clearSubscriptions()
            guestDao.clearPayments()
        }
        prefsStore.setGuestMode(false)
        Result.success(guestSubs.size)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
