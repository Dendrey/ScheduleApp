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
                    ScheduleScreen()
                }
            }
        }
    }
}

@Composable
fun ScheduleScreen(viewModel: ScheduleViewModel = viewModel()) {
    // Подписываемся на изменения состояния
    val state by viewModel.state.collectAsState()

    // Запускаем скачивание один раз при открытии экрана
    // Дату пока захардкодим на ту, что была в вашем примере (7 сентября 2026)
    LaunchedEffect(Unit) {
        viewModel.fetchSchedule(groupId = "44964", date = "2026-9-7")
    }

    // В зависимости от текущего состояния рисуем разный интерфейс
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (val currentState = state) {
            is ScheduleState.Loading -> {
                CircularProgressIndicator() // Крутилка загрузки
            }
            is ScheduleState.Error -> {
                Text(text = "Ошибка: ${currentState.message}", color = MaterialTheme.colorScheme.error)
            }
            is ScheduleState.Success -> {
                // Если всё успешно, просто выведем количество дней на экран для проверки
                Text(text = "Успешно! Дней в расписании: ${currentState.schedule.days.size}")
            }
        }
    }
}