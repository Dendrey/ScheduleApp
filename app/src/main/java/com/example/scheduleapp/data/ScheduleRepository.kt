package com.example.scheduleapp.data

import android.content.Context
import com.example.scheduleapp.data.utils.ONE_DAY_IN_MILLIS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okhttp3.internal.userAgent
import java.time.LocalDate

class ScheduleRepository(context: Context) {
    private val dao = AppDatabase.getDatabase(context).scheduleDao()
    private val json = Json { ignoreUnknownKeys = true }

    private var currentSettings = UserSettings()

    /**
     * Главная точка входа: возвращает расписание на запрашиваемую дату.
     * Автоматически запускает фоновую предзагрузку следующих недель.
     */
    suspend fun getSchedule(
        groupId: String,
        date: String,
        forceRefresh: Boolean = false
    ): Pair<ScheduleResponse?, String?> {
        val monday = getMondayOfWeek(date)
        val cachedEntity = dao.getScheduleForWeek(monday)

        val shouldFetchRemote = forceRefresh ||
                cachedEntity == null ||
                isCacheExpired(cachedEntity.lastUpdatedTimestamp)

        var errorMessage: String? = null

        if (shouldFetchRemote) {
            val remoteResult = fetchAndSaveWeek(groupId, date, monday)
            if (remoteResult.isSuccess) {
                // В фоне запускаем тихую предзагрузку на 2 недели вперед
                CoroutineScope(Dispatchers.IO).launch {
                    prefetchNextWeeks(groupId, date, weeksToPrefetch = 2)
                }
                return Pair(remoteResult.getOrNull(), null)
            } else {
                errorMessage = "Не удалось обновить расписание. Показаны сохраненные данные."
            }
        }

        // Если сеть не требовалась или произошла ошибка — отдаем данные из кэша
        return if (cachedEntity != null) {
            val parsedResponse = json.decodeFromString<ScheduleResponse>(cachedEntity.jsonContent)
            Pair(parsedResponse, errorMessage)
        } else {
            Pair(null, errorMessage ?: "Нет сохраненных данных и отсутствует подключение к сети.")
        }
    }

    // --- ПРИВАТНЫЕ ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ---

    /**
     * Загружает расписание с сервера, сохраняет в БД и очищает устаревшие записи.
     */
    private suspend fun fetchAndSaveWeek(
        groupId: String,
        date: String,
        monday: String
    ): Result<ScheduleResponse> {
        return try {
            val response = Network.api.getSchedule(groupId, date)
            val jsonString = json.encodeToString(ScheduleResponse.serializer(), response)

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
     * Фоновая предзагрузка следующих недель (не выбрасывает ошибок пользователю)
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
     * Удаляет из БД записи старше заданного в настройках количества дней.
     */
    private suspend fun clearOldCache() {
        val cacheThresholdMs = currentSettings.cachedDaysNumber * ONE_DAY_IN_MILLIS
        val oldEnough = System.currentTimeMillis() - cacheThresholdMs
        dao.clearOldSchedules(oldEnough)
    }

    private fun getMondayOfWeek(dateStr: String): String {
        val localDate = LocalDate.parse(dateStr)
        return localDate.minusDays((localDate.dayOfWeek.value - 1).toLong()).toString()
    }

    fun isCacheExpired(lastUpdated: Long): Boolean {
        val timeToExpire = ONE_DAY_IN_MILLIS * currentSettings.refreshPeriodDays
        return (System.currentTimeMillis() - lastUpdated) > timeToExpire
    }
}