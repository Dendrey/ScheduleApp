package com.example.scheduleapp.data.remote

import com.example.scheduleapp.domain.ScheduleRemoteSource

/**
 * @essence реализация `ScheduleRemoteSource` поверх Retrofit.
 * @why вызвать `RuzApiService` и безопасно обернуть/нормализовать ошибки сети и парсинга.
 */
class RetrofitScheduleRemoteSource(
    private val api: RuzApiService
) : ScheduleRemoteSource {
    /**
     * (реализация генерируется Retrofit).
     */
    override suspend fun fetchWeek(groupId: Int, date: String): Result<ScheduleWeekDto> =
        runCatching { api.getSchedule(groupId = groupId, date = date) }
}