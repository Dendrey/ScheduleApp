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
                // Превращаем дни из ответа сервера в наши DayTab для верхней панели
                val dayTabs = currentState.schedule.days.map { day ->
                    // Превращаем дату из "2026-09-07" в более короткую для вида "07.09"
                    val parts = day.date.split("-")
                    val shortDate = if (parts.size == 3) "${parts[2]}.${parts[1]}" else day.date

                    // Красивое название дня недели по цифре (weekday: 1 = Пн, 2 = Вт и т.д.)
                    val dayName = when (day.weekday) {
                        1 -> "Пн"
                        2 -> "Вт"
                        3 -> "Ср"
                        4 -> "Чт"
                        5 -> "Пт"
                        6 -> "Сб"
                        7 -> "Вс"
                        else -> "День"
                    }

                    DayTab(
                        dayName = dayName,
                        dateText = shortDate,
                        fullDateString = day.date,
                        isSelected = (day.date == currentState.selectedDate)
                    )
                }

                // Ищем расписание именно для выбранного дня
                val selectedDayData = currentState.schedule.days.find { it.date == currentState.selectedDate }
                val rawLessons = selectedDayData?.lessons ?: emptyList()
                val uiItems = mapToScheduleItems(rawLessons)

                // Верстка экрана: сверху панель дней, ниже — список пар
                Column(modifier = Modifier.fillMaxSize()) {
                    // Верхняя панель с днями
                    WeekHeader(
                        days = dayTabs,
                        onDaySelected = { clickedTab ->
                            viewModel.selectDate(clickedTab.fullDateString)
                        }
                    )

                    // Разделитель (опционально, для красоты)
                    Divider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

                    // Список пар выбранного дня
                    // (Тестовое время оставим 11:00, чтобы проверить подсветку)
                    val fakeCurrentTime = java.time.LocalTime.of(11, 0)
                    val currentTime = java.time.LocalTime.now() // Вместо LocalTime.of(11, 0)

                    ScheduleList(
                        scheduleItems = uiItems,
                        currentTime = currentTime
                    )
                }
            }
        }
    }
}