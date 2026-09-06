package com.example.scheduleapp.ui

data class DayTabModel(
    val dayName: String,         // "Пн"
    val dateText: String,        // "07.09"
    val fullDateString: String,  // "2026-09-07" (для API)
    val isSelected: Boolean      // Выбрана ли сейчас эта кнопка
)