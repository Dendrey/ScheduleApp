package com.example.scheduleapp.ui

import com.example.scheduleapp.data.local.WeekCacheEntity
import java.time.LocalDate

data class ScheduleUiState(
    val groupId: Int = 44964,
    val selectedDateIso: String = LocalDate.now().toString(),
    val cachedWeek: WeekCacheEntity? = null,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null
)
