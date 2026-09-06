package com.example.scheduleapp // Не забудьте ваш пакет

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.scheduleapp.ui.ScheduleList
import com.example.scheduleapp.ui.WeekHeader
import com.example.scheduleapp.ui.theme.ScheduleAppTheme // Замените на свою тему
import com.example.scheduleapp.viewmodel.ScheduleState
import com.example.scheduleapp.viewmodel.ScheduleViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ScheduleAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    ) {
                        ScheduleScreen()
                    }
                }
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(viewModel: ScheduleViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Больше никаких дат здесь! Вызываем просто fetchSchedule (группа берется из настроек внутри)
    LaunchedEffect(Unit) {
        viewModel.fetchSchedule(forceRefresh = false) // Авто-проверка при запуске

        viewModel.userMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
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
                    // Весь UI строится из готовых блоков!
                    PullToRefreshBox(
                        isRefreshing = currentState.isRefreshing,
                        onRefresh = { viewModel.refreshSchedule() },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {

                            // Шапка берет готовые табы.
                            // А благодаря settings, мы можем решать, показывать ли даты (07.09) под "Пн"
                            WeekHeader(
                                days = currentState.dayTabs,
                                showDates = currentState.settings.showDatesUnderDays,
                                onDaySelected = { clickedTab ->
                                    viewModel.selectDate(clickedTab.fullDateString)
                                }
                            )

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                thickness = 1.dp
                            )

                            val currentTime =
                                java.time.LocalTime.now() // В будущем тоже вынесем во ViewModel таймер

                            // Список пар просто принимает готовый currentDayItems
                            ScheduleList(
                                scheduleItems = currentState.currentDayItems,
                                currentTime = currentTime,
                                isTodaySelected = currentState.isTodaySelected
                            )
                        }
                        if (currentState.settings.showWeekButtons) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .align(Alignment.BottomCenter),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Button(onClick = { viewModel.previousWeek() }) { Text("<- Пред. неделя") }
                                Button(onClick = { viewModel.nextWeek() }) { Text("След. неделя ->") }
                            }
                        }
                    }
                }
            }
        }
    }
}