package com.example.scheduleapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.scheduleapp.core.mondayOfWeek
import com.example.scheduleapp.domain.ScheduleRepository
import com.example.scheduleapp.data.repository.WeekCacheStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ScheduleViewModel(
    private val repository: ScheduleRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScheduleUiState())
    val uiState: StateFlow<ScheduleUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null
    private var loadJob: Job? = null

    init {
        loadWeek(
            groupId = _uiState.value.groupId,
            dateIso = _uiState.value.selectedDateIso
        )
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
            repository.observeWeek(groupId = groupId, weekStart = weekStart)
                .collectLatest { entity ->
                    _uiState.update { it.copy(cachedWeek = entity) }
                }
        }

        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }

            val result = repository.getWeek(
                groupId = groupId,
                date = dateIso,
                forceRefresh = forceRefresh
            )

            val errorMessage = when (result.status) {
                WeekCacheStatus.ACTUAL -> null
                WeekCacheStatus.EXPIRED -> "Не удалось обновить. Показаны сохранённые данные."
                WeekCacheStatus.NOT_EXIST -> "Нет сети и сохранённого расписания."
            }

            _uiState.update {
                it.copy(
                    isRefreshing = false,
                    errorMessage = errorMessage
                )
            }

            if (!forceRefresh && result.status != WeekCacheStatus.NOT_EXIST) {
                repository.prefetchNextWeeks(
                    groupId = groupId,
                    startDateIso = weekStart
                )
            }
        }
    }
}