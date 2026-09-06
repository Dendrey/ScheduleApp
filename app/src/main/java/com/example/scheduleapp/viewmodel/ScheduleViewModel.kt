package com.example.scheduleapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.scheduleapp.data.Network
import com.example.scheduleapp.data.ScheduleResponse
import com.example.scheduleapp.data.UserSettings
import com.example.scheduleapp.ui.DayTabModel
import com.example.scheduleapp.ui.ScheduleItem
import com.example.scheduleapp.ui.mapToScheduleItems
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

// 1. Описываем три возможных состояния экрана
sealed interface ScheduleState {
    object Loading : ScheduleState
    data class Success(
        val dayTabs: List<DayTabModel>,       // Готовые кнопки дней
        val currentDayItems: List<ScheduleItem>,
        val settings: UserSettings,
        val isTodaySelected: Boolean // для подсветки текущего занятия только не сегодня
    ) : ScheduleState

    data class Error(val message: String) : ScheduleState
}

// 2. Сам класс ViewModel
class ScheduleViewModel : ViewModel() {

    // Внутренняя переменная, которую можем менять только мы внутри ViewModel
    private val _state = MutableStateFlow<ScheduleState>(ScheduleState.Loading)

    // Публичная переменная, которую будет "читать" наш UI (экран)
    val state: StateFlow<ScheduleState> = _state.asStateFlow()

    // Имитируем хранилище настроек (позже заменим на DataStore)
    private var currentSettings = UserSettings()

    // Внутренние переменные для хранения последних скачанных данных
    private var lastResponse: ScheduleResponse? = null
    private var currentSelectedDate: String = LocalDate.now().toString()

    // Функция для загрузки данных
    fun fetchSchedule() {
        // Сразу ставим состояние загрузки
        _state.value = ScheduleState.Loading

        // viewModelScope.launch запускает процесс в фоне, чтобы не заморозить экран
        viewModelScope.launch {
            try {
                // Берем группу из настроек! UI больше не знает про номер группы.
                val response = Network.api.getSchedule(currentSettings.groupId, currentSelectedDate)
                lastResponse = response

                updateSuccessState() // Вызываем пересчет UI
            } catch (e: Exception) {
                // Если пропал интернет или другая ошибка — ловим её
                _state.value =
                    ScheduleState.Error(e.localizedMessage ?: "Произошла неизвестная ошибка")
            }
        }
    }

    // Новая функция: пользователь кликнул на другой день в верхней панели
    fun selectDate(dateStr: String) {
        currentSelectedDate = dateStr
        updateSuccessState()
    }

    // Вся та страшная логика, которая раньше была в MainActivity, теперь живет здесь!
    private fun updateSuccessState() {
        val response = lastResponse ?: return

        // 1. Парсим начало недели
        val startDateStr = response.week.dateStart.replace(".", "-")
        val weekStartDate = try {
            LocalDate.parse(startDateStr)
        } catch (e: Exception) {
            LocalDate.now()
        }

        val serverDaysMap = response.days.associateBy { it.date }

        // 2. Строим 7 дней для верхней панели
        val dayTabs = (0..6).map { index ->
            val currentLocalDate = weekStartDate.plusDays(index.toLong())
            val apiDateStr = currentLocalDate.toString()
            val shortDate = "${
                currentLocalDate.dayOfMonth.toString().padStart(2, '0')
            }.${currentLocalDate.monthValue.toString().padStart(2, '0')}"

            val dayName = when (index + 1) {
                1 -> "Пн"; 2 -> "Вт"; 3 -> "Ср"; 4 -> "Чт"
                5 -> "Пт"; 6 -> "Сб"; 7 -> "Вс"; else -> ""
            }

            DayTabModel(
                dayName = dayName,
                dateText = shortDate,
                fullDateString = apiDateStr,
                isSelected = (apiDateStr == currentSelectedDate)
            )
        }

        // 3. Достаем пары только для выбранного дня и генерируем элементы UI (пары + перерывы)
        val selectedDayData = serverDaysMap[currentSelectedDate]
        val rawLessons = selectedDayData?.lessons ?: emptyList()
        val uiItems = mapToScheduleItems(rawLessons) // Ваша функция генерации

        // Проверяем, совпадает ли выбранный пользователем день с реальным "сегодня"
        val todayStr = LocalDate.now().toString()
        val isTodaySelected = (currentSelectedDate == todayStr)

        // 4. Отправляем всё это на экран!
        _state.value = ScheduleState.Success(
            dayTabs = dayTabs,
            currentDayItems = uiItems,
            settings = currentSettings,
            isTodaySelected = isTodaySelected // <-- Передаем флаг экрану
        )
    }
}