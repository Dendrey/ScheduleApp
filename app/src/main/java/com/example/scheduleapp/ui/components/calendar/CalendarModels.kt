package com.example.scheduleapp.ui.components.calendar

import androidx.compose.ui.graphics.Color
import java.time.LocalDate


// 1. Перечисление типов пар с привязанными цветами
enum class LessonType(val color: Color) {
    LECTURE(Color(0xFF2196F3)),   // Синий
    PRACTICE(Color(0xFF4CAF50)),  // Зеленый
    LABORATORY(Color(0xFFE91E63)),// Розовый/Красный
    OTHER(Color(0xFFFF9800))      // Оранжевый
}

// 2. Модель состояния для одного конкретного дня в календаре
data class CalendarDayInfo(
    val date: LocalDate,
    val lessonTypes: List<LessonType> = emptyList() // Список типов занятий в этот день
)