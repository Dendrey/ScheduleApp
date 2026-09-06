package com.example.scheduleapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.scheduleapp.data.UserSettings
import okhttp3.internal.userAgent

@Composable
fun WeekHeader(
    days: List<DayTabModel>,
    onDaySelected: (DayTabModel) -> Unit,
    showDates: Boolean
) {
    // Общий большой контейнер-овал на всю ширину
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp), // Внутренний отступ от края большой капсулы
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            days.forEach { day ->
                val isSelected = day.isSelected

                // Если день выбран, заливаем его мини-овалом primary-цвета
                val backgroundModifier = if (isSelected) {
                    Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                } else {
                    Modifier
                        .clip(CircleShape)
                        .clickable { onDaySelected(day) }
                }

                val contentColor = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .clickable { onDaySelected(day) }
                        .then(backgroundModifier)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = day.dayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor
                        )
                        val currentSettings = UserSettings()
                        if (showDates) {
                            Text(
                                text = day.dateText,
                                style = MaterialTheme.typography.bodySmall,
                                color = contentColor
                            )
                        }
                    }
                }
            }
        }
    }
}