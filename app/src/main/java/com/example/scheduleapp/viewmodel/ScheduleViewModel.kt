
package com.example.scheduleapp.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.scheduleapp.data.ScheduleRepository
import com.example.scheduleapp.data.UserSettings
import com.example.scheduleapp.ui.DayTabModel
import com.example.scheduleapp.ui.ScheduleItem
import com.example.scheduleapp.ui.mapToScheduleItems
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed interface ScheduleState {

    object Loading : ScheduleState

    data class Success(
        val dayTabs: List<DayTabModel>,
        val currentDayItems: List<ScheduleItem>,
        val settings: UserSettings,
        val isTodaySelected: Boolean,
        val isRefreshing: Boolean = false,
        val isFromCache: Boolean = false,
        val cachedAtMillis: Long? = null
    ) : ScheduleState

    data class Error(val message: String) : ScheduleState
}

class ScheduleViewModel(application: Application) :
    AndroidViewModel(application) {

    private val repository = ScheduleRepository(application)

    // Параметры UI
    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val isRefreshing = MutableStateFlow(false)

    // Триггер принудительного обновления
    private val refreshTrigger = MutableStateFlow(0)

    // Одноразовые сообщения
    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    // Главный поток состояния экрана
    val state: StateFlow<ScheduleState> = combine(
        selectedDate,
        isRefreshing,
        refreshTrigger
    ) { date, refreshing, _ ->
        buildUiState(
            currentDate = date,
            refreshing = refreshing,
            forceRefresh = refreshing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ScheduleState.Loading
    )

    // --- Пользовательские действия ---

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
    }

    fun nextWeek() {
        selectedDate.value = selectedDate.value.plusWeeks(1)
    }

    fun previousWeek() {
        selectedDate.value = selectedDate.value.minusWeeks(1)
    }

    fun refreshSchedule() {
        if (isRefreshing.value) return

        viewModelScope.launch {
            isRefreshing.value = true
            refreshTrigger.value++

            try {
                // buildUiState выполнит принудительный запрос
                // благодаря forceRefresh = refreshing
                // Ждем завершения обновления через пересчёт state
            } finally {
                isRefreshing.value = false
            }
        }
    }

    // --- Внутренняя бизнес-логика ---

    private suspend fun buildUiState(
        currentDate: LocalDate,
        refreshing: Boolean,
        forceRefresh: Boolean
    ): ScheduleState {

        val result = repository.getSchedule(
            groupId = "44964", // TODO: брать из UserSettings
            date = currentDate.toString(),
            forceRefresh = forceRefresh
        )

        val response = result.response
        val errorMsg = result.errorMessage

        if (errorMsg != null) {
            _userMessage.emit(errorMsg)
        }

        if (response == null) {
            return ScheduleState.Error(
                errorMsg ?: "Не удалось загрузить расписание"
            )
        }

        // Строим 7 дней недели
        val weekStartDate = try {
            LocalDate.parse(
                response.week.dateStart.replace(".", "-")
            )
        } catch (e: Exception) {
            currentDate
        }

        val dayTabs = (0..6).map { index ->
            val tabDate = weekStartDate.plusDays(index.toLong())

            DayTabModel(
                dayName = getDayName(tabDate.dayOfWeek.value),
                dateText = "${tabDate.dayOfMonth.toString().padStart(2, '0')}." +
                        "${tabDate.monthValue.toString().padStart(2, '0')}",
                date = tabDate,
                isSelected = (tabDate == currentDate)
            )
        }

        // Занятия выбранного дня
        val serverDaysMap = response.days.associateBy { it.date }
        val selectedDayLessons =
            serverDaysMap[currentDate.toString()]?.lessons ?: emptyList()

        val uiItems = mapToScheduleItems(selectedDayLessons)

        return ScheduleState.Success(
            dayTabs = dayTabs,
            currentDayItems = uiItems,
            settings = UserSettings(),
            isTodaySelected = (currentDate == LocalDate.now()),
            isRefreshing = refreshing,
            isFromCache = result.isFromCache,
            cachedAtMillis = result.cachedAtMillis
        )
    }

    private fun getDayName(dayOfWeek: Int): String =
        when (dayOfWeek) {
            1 -> "Пн"
            2 -> "Вт"
            3 -> "Ср"
            4 -> "Чт"
            5 -> "Пт"
            6 -> "Сб"
            7 -> "Вс"
            else -> ""
        }
}
