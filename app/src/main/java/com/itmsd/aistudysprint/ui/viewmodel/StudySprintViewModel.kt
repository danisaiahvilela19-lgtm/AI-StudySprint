package com.itmsd.aistudysprint.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.itmsd.aistudysprint.data.local.StudySprintDatabase
import com.itmsd.aistudysprint.data.local.toSummary
import com.itmsd.aistudysprint.data.model.GeneratedStudyPlan
import com.itmsd.aistudysprint.data.repository.StudyPlanRepository
import com.itmsd.aistudysprint.ui.screen.StudyPlanSummary
import com.itmsd.aistudysprint.ui.screen.StudySprintFormInput
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

sealed interface StudySprintUiState {
    data object Idle : StudySprintUiState
    data object Loading : StudySprintUiState
    data class Success(val studyPlan: GeneratedStudyPlan) : StudySprintUiState
    data class Error(val message: String) : StudySprintUiState
}

sealed interface HistoryUiState {
    data object Loading : HistoryUiState
    data object Empty : HistoryUiState
    data class Success(val studyPlans: List<StudyPlanSummary>) : HistoryUiState
    data class Error(val message: String) : HistoryUiState
}

/**
 * Coordinates Gemini study plan generation, local Room persistence, and UI state.
 */
class StudySprintViewModel(
    application: Application,
    private val repository: StudyPlanRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        repository = StudyPlanRepository(
            studyPlanDao = StudySprintDatabase.getInstance(application).studyPlanDao()
        )
    )

    private val _uiState = MutableStateFlow<StudySprintUiState>(StudySprintUiState.Idle)
    val uiState: StateFlow<StudySprintUiState> = _uiState.asStateFlow()

    private val _latestStudyPlan = MutableStateFlow<GeneratedStudyPlan?>(null)
    val latestStudyPlan: StateFlow<GeneratedStudyPlan?> = _latestStudyPlan.asStateFlow()

    private val _historyUiState = MutableStateFlow<HistoryUiState>(HistoryUiState.Loading)
    val historyUiState: StateFlow<HistoryUiState> = _historyUiState.asStateFlow()

    private val _recentPlans = MutableStateFlow<List<StudyPlanSummary>>(emptyList())
    val recentPlans: StateFlow<List<StudyPlanSummary>> = _recentPlans.asStateFlow()

    private val _activeSprintsCount = MutableStateFlow(0)
    val activeSprintsCount: StateFlow<Int> = _activeSprintsCount.asStateFlow()

    private val _databaseErrorMessage = MutableStateFlow<String?>(null)
    val databaseErrorMessage: StateFlow<String?> = _databaseErrorMessage.asStateFlow()

    private val _navigateToResult = MutableStateFlow(false)
    val navigateToResult: StateFlow<Boolean> = _navigateToResult.asStateFlow()

    private var lastSubmittedInput: StudySprintFormInput? = null
    private var historyObserverJob: Job? = null

    init {
        observeSavedPlans()
    }

    fun observeSavedPlans() {
        historyObserverJob?.cancel()
        _historyUiState.value = HistoryUiState.Loading

        historyObserverJob = viewModelScope.launch {
            repository.observeSavedPlans()
                .catch { throwable ->
                    _historyUiState.value = HistoryUiState.Error(
                        throwable.message?.takeIf { it.isNotBlank() }
                            ?: "Unable to load saved study plans from local storage."
                    )
                }
                .collect { entities ->
                    val summaries = entities.map { it.toSummary() }
                    _activeSprintsCount.value = entities.size
                    _recentPlans.value = summaries.take(MAX_RECENT_PLANS)
                    _historyUiState.value = if (summaries.isEmpty()) {
                        HistoryUiState.Empty
                    } else {
                        HistoryUiState.Success(summaries)
                    }
                }
        }
    }

    fun generateStudyPlan(input: StudySprintFormInput) {
        if (_uiState.value is StudySprintUiState.Loading) return

        lastSubmittedInput = input
        _databaseErrorMessage.value = null
        _uiState.value = StudySprintUiState.Loading

        viewModelScope.launch {
            val result = repository.generateAndSaveStudyPlan(input)
            _uiState.value = result.fold(
                onSuccess = { outcome ->
                    _latestStudyPlan.value = outcome.studyPlan
                    _databaseErrorMessage.value = outcome.localSaveError
                    _navigateToResult.value = true
                    StudySprintUiState.Success(outcome.studyPlan)
                },
                onFailure = { throwable ->
                    StudySprintUiState.Error(
                        throwable.message?.takeIf { it.isNotBlank() }
                            ?: "Unable to generate your study plan. Please try again."
                    )
                }
            )
        }
    }

    fun openSavedPlan(planId: Long) {
        _databaseErrorMessage.value = null
        viewModelScope.launch {
            val result = repository.getSavedPlanById(planId)
            result.fold(
                onSuccess = { plan ->
                    _latestStudyPlan.value = plan
                    _navigateToResult.value = true
                },
                onFailure = { throwable ->
                    _databaseErrorMessage.value = throwable.message?.takeIf { it.isNotBlank() }
                        ?: "Unable to open the selected study plan."
                }
            )
        }
    }

    fun deleteSavedPlan(planId: Long) {
        _databaseErrorMessage.value = null
        viewModelScope.launch {
            val result = repository.deleteSavedPlan(planId)
            result.onFailure { throwable ->
                _databaseErrorMessage.value = throwable.message?.takeIf { it.isNotBlank() }
                    ?: "Unable to delete the selected study plan."
            }
        }
    }

    fun consumeNavigateToResult() {
        _navigateToResult.value = false
    }

    fun dismissDatabaseError() {
        _databaseErrorMessage.value = null
    }

    fun retry() {
        lastSubmittedInput?.let(::generateStudyPlan)
    }

    fun clearError() {
        if (_uiState.value is StudySprintUiState.Error) {
            _uiState.value = StudySprintUiState.Idle
        }
    }

    fun resetState() {
        _uiState.value = StudySprintUiState.Idle
    }

    private companion object {
        const val MAX_RECENT_PLANS = 3
    }
}
