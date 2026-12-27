package com.example.scheduleapp.domain

import com.example.scheduleapp.data.local.WeekCacheEntity
import kotlinx.coroutines.flow.Flow

interface ScheduleRepository {
     fun observeWeek(groupId: Int, weekStart: String): Flow<WeekCacheEntity?>

    suspend fun refreshWeek(groupId: Int, date: String): Result<Unit>

    suspend fun prefetchWeek(groupId: Int, date: String)

}