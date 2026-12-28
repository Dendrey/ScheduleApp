package com.example.scheduleapp.domain

import com.example.scheduleapp.data.remote.ScheduleWeekDto

/**
 * @essence граница сетевого слоя, независимая от Retrofit.
 * @why абстрагировать сеть от репозитория и зафиксировать форму успеха/ошибки.
 */
interface ScheduleRemoteSource {
    suspend fun fetchWeek(groupId: Int, date: String): Result<ScheduleWeekDto>
}