package com.example.scheduleapp.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface RuzApiService {
    @GET("api/v1/ruz/scheduler/{groupId}") // Указываем путь (все, что идет после базового адреса сайта).
    suspend fun getSchedule(
        @Path("groupId") groupId: Int,  // Подставится вместо {groupId}
        @Query("date") date: String // Добавится в конец как ?date=2026-9-7
    ): ScheduleWeekDto
}