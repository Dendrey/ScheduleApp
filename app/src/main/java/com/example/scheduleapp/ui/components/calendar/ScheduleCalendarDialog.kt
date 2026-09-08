package com.example.scheduleapp.ui.components.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.compose.rememberCalendarState
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.DayPosition
import java.time.LocalDate
import java.time.YearMonth
import com.kizitonwose.calendar.core.daysOfWeek

// В файле ui/calendar/ScheduleCalendarDialog.kt

@Composable
fun ScheduleCalendarDialog(
    selectedDate: LocalDate,
    scheduleMap: Map<LocalDate, List<LessonType>>, // Чистые данные на вход!
    onDateSelected: (LocalDate) -> Unit,
    onDismissRequest: () -> Unit
) {
    val currentMonth = remember { YearMonth.from(selectedDate) }
    val startMonth = remember { currentMonth.minusMonths(6) }
    val endMonth = remember { currentMonth.plusMonths(6) }
    val daysOfWeek = remember { daysOfWeek() }

    val calendarState = rememberCalendarState(
        startMonth = startMonth,
        endMonth = endMonth,
        firstVisibleMonth = currentMonth,
        firstDayOfWeek = daysOfWeek.first()
    )

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Header (Месяц и дни недели)...

                HorizontalCalendar(
                    state = calendarState,
                    dayContent = { day ->
                        // Достаем типы пар для текущего дня из переданного словаря
                        val lessonTypes = scheduleMap[day.date] ?: emptyList()

                        DayCell(
                            day = day,
                            isSelected = day.date == selectedDate,
                            isToday = day.date == LocalDate.now(),
                            lessonTypes = lessonTypes, // Передаем типы занятий
                            onClick = { clickedDate ->
                                onDateSelected(clickedDate)
                                onDismissRequest()
                            }
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun DayCell(
    day: CalendarDay,
    isSelected: Boolean,
    isToday: Boolean,
    lessonTypes: List<LessonType>,
    onClick: (LocalDate) -> Unit
) {
    if (day.position != DayPosition.MonthDate) {
        Box(modifier = Modifier.size(40.dp))
        return
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(CircleShape)
            .border(
                width = if (isToday && !isSelected) 1.5.dp else 0.dp,
                color = if (isToday && !isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = CircleShape
            )
            .background(
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = CircleShape
            )
            .clickable { onClick(day.date) },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = day.date.dayOfMonth.toString(),
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )

            // РИСУЕМ РАЗНОЦВЕТНЫЕ ТОЧКИ ПОД ДНЕМ
            if (lessonTypes.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    // Берем уникальные типы пар в день (максимум 3 точки, чтобы не перегружать UI)
                    lessonTypes.distinct().take(3).forEach { type ->
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else type.color)
                        )
                    }
                }
            }
        }
    }
}