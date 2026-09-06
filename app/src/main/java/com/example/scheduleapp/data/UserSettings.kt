package com.example.scheduleapp.data

// Класс, который хранит все настраиваемые параметры
data class UserSettings(
    val groupId: String = "44964", // Тот самый номер группы
    val showDatesUnderDays: Boolean = true, // Показывать ли даты 07.09 под Пн, Вт
    val showEmptyDays: Boolean = true, // Показывать ли пустые дни в шапке (на будущее)
    // Сюда потом добавим val isDarkTheme: Boolean и т.д.
)