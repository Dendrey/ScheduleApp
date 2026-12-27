package com.example.scheduleapp.ui.schedule

import com.example.scheduleapp.data.local.WeekCacheEntity

data class ScheduleUiState(
    val groupId: Int = 44964,
    val selectedDateIso: String = "2026-12-07",
    val cachedWeek: WeekCacheEntity? = null,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null
)
