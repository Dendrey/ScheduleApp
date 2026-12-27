package com.example.scheduleapp.domain

import com.example.scheduleapp.data.local.WeekCacheEntity
import com.example.scheduleapp.data.repository.WeekLoadResult
import kotlinx.coroutines.flow.Flow

interface ScheduleRepository {
    fun observeWeek(groupId: Int, weekStart: String): Flow<WeekCacheEntity?>

    suspend fun getWeek(
        groupId: Int,
        date: String,
        forceRefresh: Boolean = false
    ): WeekLoadResult<WeekCacheEntity>

    suspend fun prefetchNextWeeks(
        groupId: Int,
        startDateIso: String
    )
}