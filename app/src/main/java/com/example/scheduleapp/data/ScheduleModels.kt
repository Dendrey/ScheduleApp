package com.example.scheduleapp.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ScheduleResponse(
    val week: Week,
    val days: List<Day>
)

@Serializable
data class Week(
    @SerialName("date_start") val dateStart: String,
    @SerialName("date_end") val dateEnd: String,
    @SerialName("is_odd") val isOdd: Boolean
)

@Serializable
data class Day(
    val weekday: Int,
    val date: String,
    val lessons: List<Lesson>
)

@Serializable
data class Lesson(
    val subject: String,
    @SerialName("subject_short") val subjectShort: String,
    @SerialName("time_start") val timeStart: String,
    @SerialName("time_end") val timeEnd: String,
    val typeObj: TypeObj,
    // Списки могут быть пустыми, поэтому на всякий случай ставим '?' (может быть null)
    val teachers: List<Teacher>? = null,
    val auditories: List<Auditory>? = null
)

@Serializable
data class TypeObj(
    val name: String, // Например: "Лабораторные"
    val abbr: String  // Например: "Лаб"
)

@Serializable
data class Teacher(
    @SerialName("full_name") val fullName: String
)

@Serializable
data class Auditory(
    val name: String, // Например: "ауд. 348-8, 3 этаж"
    val building: Building
)

@Serializable
data class Building(
    val name: String, // Например: "1-й учебный корпус"
    val abbr: String
)