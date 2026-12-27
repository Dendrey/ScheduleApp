package com.example.scheduleapp.domain

import com.example.scheduleapp.data.remote.ScheduleWeekDto

interface ScheduleRemoteSource {
    suspend fun fetchWeek(groupId: Int, date: String): Result<ScheduleWeekDto>
}