package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.SubscriptionRepository
import com.example.domain.model.Payment
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionCategory
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.UiState
import com.example.domain.model.UserSettings
import com.example.util.DateAndCurrencyUtils
import com.example.worker.ReminderScheduler
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SubscriptionSortOption(val label: String) {
    RENEWAL_DATE("Next Renewal"),
    PRICE_DESC("Highest Price"),
    NAME_ASC("Name (A-Z)")
}

data class PayNowSessionState(
    val subscription: Subscription? = null,
    val selectedAppName: String = "",
    val launchedExternalApp: Boolean = false,
    val showDidYouPayPrompt: Boolean = false
)

class DashboardViewModel(
    private val repository: SubscriptionRepository,
    private val appContext: Context
) : ViewModel() {

    val subscriptionsState: StateFlow<UiState<List<Subscription>>> = repository.observeSubscriptions()
        .map<List<Subscription>, UiState<List<Subscription>>> { subs ->
            ReminderScheduler.syncSubscriptionThreeDayReminders(appContext, subs, settingsState.value)
            UiState.Success(subs)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing subscriptions", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load subscriptions"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val paymentsState: StateFlow<UiState<List<Payment>>> = repository.observePayments()
        .map<List<Payment>, UiState<List<Payment>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing payments", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load payment history"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val settingsState: StateFlow<UserSettings> = repository.observeSettings()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing settings", firestoreError ?: error)
            emit(UserSettings())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserSettings()
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<SubscriptionCategory?>(null)
    val selectedCategory: StateFlow<SubscriptionCategory?> = _selectedCategory.asStateFlow()

    private val _sortOption = MutableStateFlow(SubscriptionSortOption.RENEWAL_DATE)
    val sortOption: StateFlow<SubscriptionSortOption> = _sortOption.asStateFlow()

    private val _payNowState = MutableStateFlow(PayNowSessionState())
    val payNowState: StateFlow<PayNowSessionState> = _payNowState.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    val filteredSubscriptions: StateFlow<List<Subscription>> = combine(
        subscriptionsState,
        _searchQuery,
        _selectedCategory,
        _sortOption
    ) { state, query, category, sort ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        list.filter { sub ->
            val matchesQuery = query.isBlank() ||
                sub.name.contains(query, ignoreCase = true) ||
                sub.notes.contains(query, ignoreCase = true)
            val matchesCat = category == null || sub.categoryEnum == category
            matchesQuery && matchesCat
        }.let { filtered ->
            when (sort) {
                SubscriptionSortOption.RENEWAL_DATE -> filtered.sortedBy { it.nextRenewalDateMillis }
                SubscriptionSortOption.PRICE_DESC -> {
                    val targetCurrency = settingsState.value.currencyEnum
                    filtered.sortedByDescending {
                        DateAndCurrencyUtils.monthlyEquivalentIn(it, targetCurrency)
                    }
                }
                SubscriptionSortOption.NAME_ASC -> filtered.sortedBy { it.name.lowercase() }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: SubscriptionCategory?) {
        _selectedCategory.value = category
    }

    fun setSortOption(option: SubscriptionSortOption) {
        _sortOption.value = option
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun addSubscription(subscription: Subscription, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.addSubscription(subscription)
            result.onSuccess { newId ->
                val saved = if (subscription.id.isBlank()) subscription.copy(id = newId) else subscription
                ReminderScheduler.scheduleThreeDayReminder(appContext, saved, settingsState.value)
                ReminderScheduler.triggerImmediateCheck(appContext)
                _actionMessage.value = "${subscription.name} added"
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not save subscription"
            }
        }
    }

    fun addSubscriptionsBatch(subscriptions: List<Subscription>, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.addSubscriptionsBatch(subscriptions)
            result.onSuccess {
                ReminderScheduler.syncSubscriptionThreeDayReminders(appContext, subscriptions, settingsState.value)
                ReminderScheduler.triggerImmediateCheck(appContext)
                onDone()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to add selected apps"
                onDone()
            }
        }
    }

    fun updateSubscription(subscription: Subscription, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.updateSubscription(subscription)
            result.onSuccess {
                ReminderScheduler.scheduleThreeDayReminder(appContext, subscription, settingsState.value)
                ReminderScheduler.triggerImmediateCheck(appContext)
                _actionMessage.value = "${subscription.name} updated"
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not update subscription"
            }
        }
    }

    fun deleteSubscription(subscriptionId: String, name: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.deleteSubscription(subscriptionId)
            result.onSuccess {
                ReminderScheduler.cancelSubscriptionReminders(appContext, subscriptionId)
                _actionMessage.value = "$name removed"
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not delete subscription"
            }
        }
    }

    fun markCancelled(subscription: Subscription) {
        updateSubscription(subscription.copy(status = SubscriptionStatus.CANCELLED.name, isTrial = false))
    }

    fun saveSettings(settings: UserSettings, successToast: String = "Preferences saved") {
        viewModelScope.launch {
            val result = repository.saveSettings(settings)
            result.onSuccess {
                val subs = (subscriptionsState.value as? UiState.Success)?.data.orEmpty()
                ReminderScheduler.syncSubscriptionThreeDayReminders(appContext, subs, settings)
                ReminderScheduler.triggerImmediateCheck(appContext)
                _actionMessage.value = successToast
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not save preferences"
            }
        }
    }

    fun openPayNow(subscription: Subscription) {
        _payNowState.value = PayNowSessionState(subscription = subscription)
    }

    fun openPayNowById(subscriptionId: String) {
        val subs = (subscriptionsState.value as? UiState.Success)?.data.orEmpty()
        val match = subs.firstOrNull { it.id == subscriptionId }
        if (match != null) {
            _payNowState.value = PayNowSessionState(subscription = match)
        }
    }

    fun markExternalPaymentLaunched(appName: String) {
        _payNowState.value = _payNowState.value.copy(
            selectedAppName = appName,
            launchedExternalApp = true
        )
    }

    fun onAppResumedFromPayment() {
        val current = _payNowState.value
        if (current.subscription != null && current.launchedExternalApp) {
            _payNowState.value = current.copy(
                launchedExternalApp = false,
                showDidYouPayPrompt = true
            )
        }
    }

    fun confirmPaymentPaid() {
        val current = _payNowState.value
        val sub = current.subscription ?: return
        val appName = current.selectedAppName.ifBlank { "UPI App" }
        _payNowState.value = PayNowSessionState()
        viewModelScope.launch {
            val result = repository.recordPaymentAndAdvanceRenewal(sub, appName)
            result.onSuccess {
                ReminderScheduler.triggerImmediateCheck(appContext)
                _actionMessage.value = "Payment logged & next renewal updated for ${sub.name}"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to log payment"
            }
        }
    }

    fun dismissPayNowFlow() {
        _payNowState.value = PayNowSessionState()
    }

    suspend fun deleteAllDataForAccount(): Result<Unit> = repository.deleteAllUserData()

    private companion object {
        const val TAG = "DashboardVM"
    }
}
