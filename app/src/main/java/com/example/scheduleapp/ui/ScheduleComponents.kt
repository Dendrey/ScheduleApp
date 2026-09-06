package com.example.scheduleapp.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.time.Duration
import java.time.LocalTime

@Composable
fun ScheduleList(
    scheduleItems: List<ScheduleItem>,
    currentTime: LocalTime,
    isTodaySelected: Boolean // для подсветки пар только на правильный день
) {
    if (scheduleItems.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Пар нет, можно отдыхать! 🎉",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        // LazyColumn - это умный список, который отрисовывает только то, что видно на экране
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(scheduleItems) { item ->
                // Проверяем, идет ли этот элемент прямо сейчас
                val isActive = isTodaySelected
                        && !currentTime.isBefore(item.startTime)
                        && currentTime.isBefore(item.endTime)

                when (item) {
                    is ScheduleItem.Lesson -> LessonCard(item, isActive)
                    is ScheduleItem.Break -> BreakCard(item, isActive)
                }
            }
        }
    }
}

@Composable
fun LessonCard(lesson: ScheduleItem.Lesson, isActive: Boolean) {
    val cardColor =
        if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val borderColor = if (isActive) MaterialTheme.colorScheme.primary else Color.Transparent

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, borderColor, CardDefaults.shape),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Верхняя строка: Время и Тип занятия (Лекция/Лаб)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${lesson.startTime} - ${lesson.endTime}",
                    style = MaterialTheme.typography.labelLarge
                )
                Text(text = lesson.type, style = MaterialTheme.typography.labelMedium)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Название предмета
            Text(text = lesson.subject, style = MaterialTheme.typography.titleMedium)

            Spacer(modifier = Modifier.height(8.dp))

            // Аудитория и преподаватель
            Text(text = lesson.auditory, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = lesson.teacher,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun BreakCard(breakItem: ScheduleItem.Break, isActive: Boolean) {
    val durationMinutes = Duration.between(breakItem.startTime, breakItem.endTime).toMinutes()
    val textColor =
        if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Divider(modifier = Modifier
            .weight(1f)
            .padding(end = 8.dp))
        Text(
            text = "Перерыв $durationMinutes мин",
            color = textColor,
            style = MaterialTheme.typography.labelMedium
        )
        Divider(modifier = Modifier
            .weight(1f)
            .padding(start = 8.dp))
    }
}