package com.example.scheduleapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.scheduleapp.data.Network
import com.example.scheduleapp.data.ScheduleResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// 1. Описываем три возможных состояния экрана
sealed interface ScheduleState {
    object Loading : ScheduleState
    data class Success(
        val schedule: ScheduleResponse,
        val selectedDate: String
    ) : ScheduleState
    data class Error(val message: String) : ScheduleState
}

// 2. Сам класс ViewModel
class ScheduleViewModel : ViewModel() {

    // Внутренняя переменная, которую можем менять только мы внутри ViewModel
    private val _state = MutableStateFlow<ScheduleState>(ScheduleState.Loading)

    // Публичная переменная, которую будет "читать" наш UI (экран)
    val state: StateFlow<ScheduleState> = _state.asStateFlow()

    // Функция для загрузки данных
    fun fetchSchedule(groupId: String, date: String) {
        // Сразу ставим состояние загрузки
        _state.value = ScheduleState.Loading

        // viewModelScope.launch запускает процесс в фоне, чтобы не заморозить экран
        viewModelScope.launch {
            try {
                // Пытаемся скачать данные...
                val response = Network.api.getSchedule(groupId, date)

                // Проверим, есть ли сегодня в полученных днях или в диапазоне недели
                val todayStr = java.time.LocalDate.now().toString()
                val matchToday = response.days.any { it.date == todayStr }

                // Если сегодня есть в ответе — выбираем его, иначе первый доступный день
                val defaultDate = if (matchToday) todayStr else (response.days.firstOrNull()?.date ?: date)

                // Если получилось — передаем данные в состояние Успеха!
                _state.value = ScheduleState.Success(response, defaultDate)
            } catch (e: Exception) {
                // Если пропал интернет или другая ошибка — ловим её
                _state.value = ScheduleState.Error(e.localizedMessage ?: "Произошла неизвестная ошибка")
            }
        }
    }

    // Новая функция: пользователь кликнул на другой день в верхней панели
    fun selectDate(newDate: String) {
        val currentState = _state.value
        if (currentState is ScheduleState.Success) {
            // Перезаписываем только выбранную дату, не перекачивая заново весь JSON
            _state.value = currentState.copy(selectedDate = newDate)
        }
    }
}