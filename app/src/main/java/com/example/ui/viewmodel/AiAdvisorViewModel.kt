package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.AiAdvisorRepository
import com.example.domain.model.AdvisorReport
import com.example.domain.model.ChatModelTier
import com.example.domain.model.Subscription
import com.example.domain.model.UiState
import com.example.domain.model.UserSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AiAdvisorViewModel(
    private val aiRepository: AiAdvisorRepository
) : ViewModel() {

    private val _reportState = MutableStateFlow<UiState<AdvisorReport>?>(null)
    val reportState: StateFlow<UiState<AdvisorReport>?> = _reportState.asStateFlow()
    private var analyzeJob: Job? = null

    fun analyze(
        subscriptions: List<Subscription>,
        settings: UserSettings,
        modelId: String = ChatModelTier.FAST.modelId
    ) {
        analyzeJob?.cancel()
        analyzeJob = viewModelScope.launch {
            _reportState.value = UiState.Loading
            val result = aiRepository.analyzeSubscriptions(subscriptions, settings, modelId)
            _reportState.value = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.localizedMessage ?: "Unable to analyze subscriptions.") }
            )
        }
    }
}
