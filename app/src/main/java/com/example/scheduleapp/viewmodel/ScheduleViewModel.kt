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

    // 1. Параметры UI (источник намерений пользователя)
    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val isRefreshing = MutableStateFlow(false)

    // 2. Одноразовые сообщения (ошибки сети при имеющемся кэше)
    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    // 3. Главный реактивный поток состояния экрана (UiState)
    val state: StateFlow<ScheduleState> = combine(
        selectedDate,
        isRefreshing
    ) { date, refreshing ->
        // Этот блок срабатывает КАЖДЫЙ РАЗ, когда меняется date или refreshing
        buildUiState(date, refreshing)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ScheduleState.Loading
    )

    // --- Пользовательские действия (Intent) ---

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
        viewModelScope.launch {
            isRefreshing.value = true
            fetchData(forceRefresh = true)
            isRefreshing.value = false
        }
    }

    // --- Внутренняя бизнес-логика ---

    private suspend fun buildUiState(
        currentDate: LocalDate,
        refreshing: Boolean
    ): ScheduleState {
        // 1. Запрашиваем данные у репозитория (он сам решит: брать из Room или Сети)
        val (response, errorMsg) = repository.getSchedule(
            groupId = "44964", // TODO: брать из UserSettings
            date = currentDate.toString(),
            forceRefresh = false
        )

        if (errorMsg != null) {
            _userMessage.emit(errorMsg)
        }

        if (response == null) {
            return ScheduleState.Error(errorMsg ?: "Не удалось загрузить расписание")
        }

        // 2. Строим 7 дней недели для шапки
        val weekStartDate = try {
            LocalDate.parse(response.week.dateStart.replace(".", "-"))
        } catch (e: Exception) {
            currentDate
        }

        val dayTabs = (0..6).map { index ->
            val tabDate = weekStartDate.plusDays(index.toLong())
            DayTabModel(
                dayName = getDayName(tabDate.dayOfWeek.value),
                dateText = "${tabDate.dayOfMonth.toString().padStart(2, '0')}.${tabDate.monthValue.toString().padStart(2, '0')}",
                date = tabDate,
                isSelected = (tabDate == currentDate)
            )
        }

        // 3. Достаем пары для ТЕКУЩЕЙ выбранной даты
        val serverDaysMap = response.days.associateBy { it.date }
        val selectedDayLessons = serverDaysMap[currentDate.toString()]?.lessons ?: emptyList()
        val uiItems = mapToScheduleItems(selectedDayLessons)

        // 4. Возвращаем ГОТОВОЕ состояние для Compose
        return ScheduleState.Success(
            dayTabs = dayTabs,
            currentDayItems = uiItems,
            settings = UserSettings(),
            isTodaySelected = (currentDate == LocalDate.now()),
            isRefreshing = refreshing
        )
    }

    private fun getDayName(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> "Пн"; 2 -> "Вт"; 3 -> "Ср"; 4 -> "Чт"; 5 -> "Пт"; 6 -> "Сб"; 7 -> "Вс"; else -> ""
    }

    private suspend fun fetchData(forceRefresh: Boolean) {
        val (response, errorMsg) = repository.getSchedule(
            groupId = "44964",
            date = selectedDate.value.toString(),
            forceRefresh = forceRefresh
        )
        if (errorMsg != null) _userMessage.emit(errorMsg)
    }
}