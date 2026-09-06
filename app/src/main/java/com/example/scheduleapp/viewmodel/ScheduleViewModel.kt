package com.example.scheduleapp.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.scheduleapp.data.Network
import com.example.scheduleapp.data.ScheduleRepository
import com.example.scheduleapp.data.ScheduleResponse
import com.example.scheduleapp.data.UserSettings
import com.example.scheduleapp.ui.DayTabModel
import com.example.scheduleapp.ui.ScheduleItem
import com.example.scheduleapp.ui.mapToScheduleItems
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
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
        val isTodaySelected: Boolean, // для подсветки текущего занятия только не сегодня
        val isRefreshing: Boolean = false // Флаг для свайпа
    ) : ScheduleState

    data class Error(val message: String) : ScheduleState
}

// 2. Сам класс ViewModel
class ScheduleViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ScheduleRepository(application)

    // Внутренняя переменная, которую можем менять только мы внутри ViewModel
    private val _state = MutableStateFlow<ScheduleState>(ScheduleState.Loading)

    // Публичная переменная, которую будет "читать" наш UI (экран)
    val state: StateFlow<ScheduleState> = _state.asStateFlow()

    // Канал для разовых событий (показ всплывающих ошибок без перекрытия экрана)
    private val _userMessage = MutableSharedFlow<String>()
    val userMessage: SharedFlow<String> = _userMessage.asSharedFlow()

    // Имитируем хранилище настроек (позже заменим на DataStore)
    private var currentSettings = UserSettings()

    // Внутренние переменные для хранения последних скачанных данных
    private var lastResponse: ScheduleResponse? = null
    private var currentSelectedDate: String = LocalDate.now().toString()

    // Функция для загрузки данных
    fun fetchSchedule(forceRefresh: Boolean = false) {
        // viewModelScope.launch запускает процесс в фоне, чтобы не заморозить экран
        viewModelScope.launch {
            // Если это не свайп и у нас еще ничего не загружено — показываем общий Loading
            if (_state.value !is ScheduleState.Success) {
                _state.value = ScheduleState.Loading
            } else if (forceRefresh) {
                // Если это свайп, включаем индикатор свайпа
                val current = _state.value as ScheduleState.Success
                _state.value = current.copy(isRefreshing = true)
            }

            val (response, errorMsg) = repository.getSchedule(
                groupId = currentSettings.groupId,
                date = currentSelectedDate,
                forceRefresh = forceRefresh
            )

            // Если пришла ошибка сети, но у нас есть сохраненные данные — слаем всплывашку
            if (errorMsg != null) {
                _userMessage.emit(errorMsg)
            }

            if (response != null) {
                lastResponse = response
                updateSuccessState()
            } else if (_state.value !is ScheduleState.Success) {
                _state.value = ScheduleState.Error(errorMsg ?: "Ошибка загрузки")
            }
        }
    }

    // Новая функция: пользователь кликнул на другой день в верхней панели
    fun selectDate(dateStr: String) {
        currentSelectedDate = dateStr
        fetchSchedule(forceRefresh = false)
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

    fun nextWeek() {
        val currentDate = java.time.LocalDate.parse(currentSelectedDate)
        currentSelectedDate = currentDate.plusWeeks(1).toString()
        fetchSchedule(forceRefresh = false) // Пробуем загрузить из БД или сети
    }

    fun previousWeek() {
        val currentDate = java.time.LocalDate.parse(currentSelectedDate)
        currentSelectedDate = currentDate.minusWeeks(1).toString()
        fetchSchedule(forceRefresh = false)
    }

    // Вызывается пользователем при свайпе вниз
    fun refreshSchedule() {
        fetchSchedule(forceRefresh = true)
    }
}