package com.example.scheduleapp.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.scheduleapp.core.mondayOfWeek
import com.example.scheduleapp.data.repository.OfflineFirstScheduleRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ScheduleViewModel(
    private val repository: OfflineFirstScheduleRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScheduleUiState())
    val uiState: StateFlow<ScheduleUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    init {
        loadWeek(groupId = _uiState.value.groupId, dateIso = _uiState.value.selectedDateIso)
    }

    fun loadWeek(groupId: Int, dateIso: String, forceRefresh: Boolean = false) {
        val weekStart = mondayOfWeek(dateIso)
        _uiState.update {
            it.copy(
                groupId = groupId,
                selectedDateIso = dateIso,
                errorMessage = null
            )
        }

        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            repository.observeWeek(groupId, weekStart).collectLatest { entity ->
                _uiState.update { it.copy(cachedWeek = entity) }
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            val result = repository.refreshWeek(groupId = groupId, date = dateIso)
            _uiState.update { state ->
                result.fold(
                    onSuccess = { state.copy(isRefreshing = false, errorMessage = null) },
                    onFailure = {
                        val msg = if (state.cachedWeek != null) {
                            "Не удалось обновить. Показаны сохранённые данные."
                        } else {
                            "Нет сети и сохранённого расписания."
                        }
                        state.copy(isRefreshing = false, errorMessage = msg)
                    }
                )
            }
            if (result.isSuccess && !forceRefresh) {
                repository.prefetchNextWeeks(groupId = groupId, startDateIso = weekStart)
            }
        }
    }
}
