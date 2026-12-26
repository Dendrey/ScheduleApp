
package com.example.scheduleapp.data

import android.content.Context
import com.example.scheduleapp.data.utils.ONE_DAY_IN_MILLIS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.time.LocalDate

data class ScheduleResult(
    val response: ScheduleResponse?,
    val errorMessage: String? = null,
    val isFromCache: Boolean = false,
    val cachedAtMillis: Long? = null
)

class ScheduleRepository(context: Context) {

    private val dao = AppDatabase.getDatabase(context).scheduleDao()
    private val json = Json {
        ignoreUnknownKeys = true
    }

    private var currentSettings = UserSettings()

    /**
     * Главная точка входа: возвращает расписание на запрашиваемую дату.
     * Автоматически запускает фоновую предзагрузку следующих недель.
     */
    suspend fun getSchedule(
        groupId: String,
        date: String,
        forceRefresh: Boolean = false
    ): ScheduleResult {

        val monday = getMondayOfWeek(date)
        val cachedEntity = dao.getScheduleForWeek(monday)

        val shouldFetchRemote = forceRefresh ||
                cachedEntity == null ||
                isCacheExpired(cachedEntity.lastUpdatedTimestamp)

        if (shouldFetchRemote) {
            val remoteResult = fetchAndSaveWeek(groupId, date, monday)

            if (remoteResult.isSuccess) {
                // Тихая предзагрузка следующих двух недель
                CoroutineScope(Dispatchers.IO).launch {
                    prefetchNextWeeks(groupId, date, weeksToPrefetch = 2)
                }

                return ScheduleResult(
                    response = remoteResult.getOrNull(),
                    isFromCache = false,
                    cachedAtMillis = System.currentTimeMillis()
                )
            }

            // При ошибке сети используем кэш, даже если он устарел
            if (cachedEntity != null) {
                return ScheduleResult(
                    response = json.decodeFromString<ScheduleResponse>(
                        cachedEntity.jsonContent
                    ),
                    errorMessage = "Не удалось обновить расписание. Показаны сохраненные данные.",
                    isFromCache = true,
                    cachedAtMillis = cachedEntity.lastUpdatedTimestamp
                )
            }

            return ScheduleResult(
                response = null,
                errorMessage = "Нет сохраненных данных и отсутствует подключение к сети."
            )
        }

        // Сеть не потребовалась — возвращаем кэш
        return ScheduleResult(
            response = json.decodeFromString<ScheduleResponse>(
                cachedEntity!!.jsonContent
            ),
            isFromCache = true,
            cachedAtMillis = cachedEntity.lastUpdatedTimestamp
        )
    }

    // --- ПРИВАТНЫЕ ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ---

    /**
     * Загружает расписание с сервера, сохраняет в БД.
     */
    private suspend fun fetchAndSaveWeek(
        groupId: String,
        date: String,
        monday: String
    ): Result<ScheduleResponse> {
        return try {
            val response = Network.api.getSchedule(groupId, date)
            val jsonString = json.encodeToString(
                ScheduleResponse.serializer(),
                response
            )

            dao.insertSchedule(
                WeeklyScheduleEntity(
                    weekStartDate = monday,
                    jsonContent = jsonString,
                    lastUpdatedTimestamp = System.currentTimeMillis()
                )
            )

            clearOldCache()
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Фоновая предзагрузка следующих недель.
     */
    private suspend fun prefetchNextWeeks(
        groupId: String,
        startDate: String,
        weeksToPrefetch: Int
    ) {
        var currentDate = LocalDate.parse(startDate)

        repeat(weeksToPrefetch) {
            currentDate = currentDate.plusWeeks(1)
            val nextDateStr = currentDate.toString()
            val monday = getMondayOfWeek(nextDateStr)

            val cached = dao.getScheduleForWeek(monday)

            if (cached == null || isCacheExpired(cached.lastUpdatedTimestamp)) {
                fetchAndSaveWeek(groupId, nextDateStr, monday)
            }
        }
    }

    /**
     * Удаляет записи старше заданного количества дней.
     */
    private suspend fun clearOldCache() {
        val cacheThresholdMs =
            currentSettings.cachedDaysNumber * ONE_DAY_IN_MILLIS

        val oldEnough = System.currentTimeMillis() - cacheThresholdMs
        dao.clearOldSchedules(oldEnough)
    }

    private fun getMondayOfWeek(dateStr: String): String {
        val localDate = LocalDate.parse(dateStr)

        return localDate.minusDays(
            (localDate.dayOfWeek.value - 1).toLong()
        ).toString()
    }

    fun isCacheExpired(lastUpdated: Long): Boolean {
        val timeToExpire =
            ONE_DAY_IN_MILLIS * currentSettings.refreshPeriodDays

        return (System.currentTimeMillis() - lastUpdated) > timeToExpire
    }
}