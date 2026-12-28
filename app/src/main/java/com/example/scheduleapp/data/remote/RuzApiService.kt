package com.example.scheduleapp.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * @essence Суть: контракт HTTP API для Retrofit; описывает GET `/api/v1/ruz/scheduler/{groupId}`.
 * @why Зачем: сказать Retrofit, какой запрос собрать; реализацию генерирует сам Retrofit (`retrofit.create(...)`).
 * @param @Path Подставится вместо {groupId}
 * @param @Query Добавится в конец как ?date=2026-9-7
 */
interface RuzApiService {
    @GET("api/v1/ruz/scheduler/{groupId}")
    suspend fun getSchedule(
        @Path("groupId") groupId: Int,
        @Query("date") date: String
    ): ScheduleWeekDto
}