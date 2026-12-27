package com.example.scheduleapp.data.remote

import com.example.scheduleapp.domain.ScheduleRemoteSource

class RetrofitScheduleRemoteSource(
    private val api: RuzApiService
) : ScheduleRemoteSource {

    override suspend fun fetchWeek(groupId: Int, date: String): Result<ScheduleWeekDto> =
        runCatching { api.getSchedule(groupId = groupId, date = date) }
}