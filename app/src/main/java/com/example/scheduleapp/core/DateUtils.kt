package com.example.scheduleapp.core

import java.time.LocalDate

fun mondayOfWeek(dateIso: String): String {
    val date = LocalDate.parse(dateIso)
    return date.minusDays((date.dayOfWeek.value - 1).toLong()).toString()
}

fun addWeeks(dateIso: String, weeks: Int): String =
    mondayOfWeek(LocalDate.parse(dateIso).plusWeeks(weeks.toLong()).toString())
