package com.example.scheduleapp.ui

import android.os.Build
import androidx.annotation.RequiresApi
import java.time.LocalDate
import com.example.scheduleapp.data.Lesson as DataLesson
import java.time.LocalTime

data class DayTabModel(
    val dayName: String,         // "Пн"
    val dateText: String,        // "07.09"
    val date: LocalDate,  //  (для API)
    val isSelected: Boolean      // Выбрана ли сейчас эта кнопка
)

// Описываем элементы списка: это может быть либо Пара, либо Перерыв
sealed interface ScheduleItem {
    val startTime: LocalTime
    val endTime: LocalTime

    data class Lesson(
        val subject: String,
        val type: String,
        val auditory: String,
        val teacher: String,
        override val startTime: LocalTime,
        override val endTime: LocalTime
    ) : ScheduleItem

    data class Break(
        override val startTime: LocalTime,
        override val endTime: LocalTime
    ) : ScheduleItem
}

// Функция, которая превращает сырые данные с сервера в красивый список для экрана
fun mapToScheduleItems(dataLessons: List<DataLesson>): List<ScheduleItem> {
    if (dataLessons.isEmpty()) return emptyList()

    // 1. Превращаем классы сервера в классы экрана, парсим время
    val uiLessons = dataLessons.map { lesson ->
        val aud = lesson.auditories?.firstOrNull()
        val auditoryText = if (aud != null) {
            val buildingName = aud.building.abbr.ifEmpty { aud.building.name }
            "$buildingName, ${aud.name}"
        } else {
            "Без аудитории"
        }
        ScheduleItem.Lesson(
            subject = lesson.subject,
            type = lesson.typeObj.name,
            auditory = auditoryText,
            teacher = lesson.teachers?.firstOrNull()?.fullName ?: "Без преподавателя",
            startTime = LocalTime.parse(lesson.timeStart),
            endTime = LocalTime.parse(lesson.timeEnd)
        )
    }.sortedBy { it.startTime } // На всякий случай сортируем по времени начала

    val result = mutableListOf<ScheduleItem>()

    // 2. Вставляем перерывы между парами
    for (i in uiLessons.indices) {
        result.add(uiLessons[i])

        if (i < uiLessons.size - 1) {
            val currentEnd = uiLessons[i].endTime
            val nextStart = uiLessons[i + 1].startTime

            // Если между концом текущей и началом следующей есть время — это перерыв
            if (currentEnd.isBefore(nextStart)) {
                result.add(ScheduleItem.Break(currentEnd, nextStart))
            }
        }
    }

    return result
}