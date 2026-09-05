package com.example.scheduleapp.data

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface ScheduleApi {
    // Указываем путь (все, что идет после базового адреса сайта).
    // В фигурных скобках {groupId} мы обозначаем переменную часть пути.
    @GET("api/v1/ruz/scheduler/{groupId}")
    suspend fun getSchedule(
        @Path("groupId") groupId: String, // Подставится вместо {groupId}
        @Query("date") date: String       // Добавится в конец как ?date=2026-9-7
    ): ScheduleResponse
}