package com.example.scheduleapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.scheduleapp.ui.DayTab
import com.example.scheduleapp.ui.ScheduleList
import com.example.scheduleapp.ui.WeekHeader
import com.example.scheduleapp.ui.mapToScheduleItems
import com.example.scheduleapp.ui.theme.ScheduleAppTheme // Тут будет импорт вашей темы
import com.example.scheduleapp.viewmodel.ScheduleState
import com.example.scheduleapp.viewmodel.ScheduleViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // ВашаТемаTheme - название зависит от имени проекта (оставьте то, что было сгенерировано)
            ScheduleAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding() // Отступ теперь внутри фона темы
                    ) {
                        ScheduleScreen()
                    }
                }
            }
        }
    }
}

@Composable
fun ScheduleScreen(viewModel: ScheduleViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val currentDate = java.time.LocalDate.now()
    val dateString = "${currentDate.year}-${currentDate.monthValue}-${currentDate.dayOfMonth}"

    LaunchedEffect(Unit) {
        viewModel.fetchSchedule(groupId = "44964", date = dateString)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val currentState = state) {
            is ScheduleState.Loading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            is ScheduleState.Error -> {
                Text(
                    text = "Ошибка: ${currentState.message}",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            is ScheduleState.Success -> {
                // 1. Парсим дату начала недели
                val startDateStr = currentState.schedule.week.dateStart.replace(".", "-")
                val weekStartDate = try {
                    java.time.LocalDate.parse(startDateStr)
                } catch (e: Exception) {
                    java.time.LocalDate.now()
                }

                // 2. Создаем словарь (Map) существующих дней с сервера для быстрого поиска по дате
                // Ключ — строка даты ("2026-09-07"), Значение — объект Day со списком пар
                val serverDaysMap = currentState.schedule.days.associateBy { it.date }

                // 3. Строим единый список всех 7 дней недели (Пн–Вс)
                val dayTabs = (0..6).map { index ->
                    val currentLocalDate = weekStartDate.plusDays(index.toLong())
                    val apiDateStr = currentLocalDate.toString() // "2026-09-07"

                    val shortDate = "${currentLocalDate.dayOfMonth.toString().padStart(2, '0')}.${currentLocalDate.monthValue.toString().padStart(2, '0')}"

                    val dayName = when (index + 1) {
                        1 -> "Пн"
                        2 -> "Вт"
                        3 -> "Ср"
                        4 -> "Чт"
                        5 -> "Пт"
                        6 -> "Сб"
                        7 -> "Вс"
                        else -> ""
                    }

                    DayTab(
                        dayName = dayName,
                        dateText = shortDate,
                        fullDateString = apiDateStr,
                        isSelected = (apiDateStr == currentState.selectedDate)
                    )
                }

                // 4. Достаем пары для выбранного дня. Если сервера нет в map, вернется null -> список пар будет пустым.
                val selectedDayData = serverDaysMap[currentState.selectedDate]
                val rawLessons = selectedDayData?.lessons ?: emptyList()
                val uiItems = mapToScheduleItems(rawLessons)

                // Верстка экрана...
                Column(modifier = Modifier.fillMaxSize()) {
                    WeekHeader(
                        days = dayTabs,
                        onDaySelected = { clickedTab ->
                            viewModel.selectDate(clickedTab.fullDateString)
                        }
                    )

                    Divider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

                    val currentTime = java.time.LocalTime.now()
                    ScheduleList(
                        scheduleItems = uiItems,
                        currentTime = currentTime
                    )
                }
            }
        }
    }
}