package com.example.scheduleapp.data

import android.content.Context
import com.example.scheduleapp.data.utils.ONE_DAY_IN_MILLIS
import kotlinx.serialization.json.Json
import okhttp3.internal.userAgent
import java.time.LocalDate

class ScheduleRepository(context: Context) {
    private val dao = AppDatabase.getDatabase(context).scheduleDao()
    private val json = Json { ignoreUnknownKeys = true }

    private var currentSettings = UserSettings()

    // Проверка: нужно ли автоматически обновлять данные (прошел 1 день)
    fun isCacheExpired(lastUpdated: Long): Boolean {
        val timeToExpire = ONE_DAY_IN_MILLIS * currentSettings.refreshPeriodDays
        return (System.currentTimeMillis() - lastUpdated) > timeToExpire
    }

    // Получение расписания (сначала из БД, если нужно — из сети)
    suspend fun getSchedule(
        groupId: String,
        date: String,
        forceRefresh: Boolean = false
    ): Pair<ScheduleResponse?, String?> {
        // Определяем понедельник для запрашиваемой даты (чтобы сформировать ключ недели)
        val localDate = LocalDate.parse(date)
        val monday = localDate.minusDays((localDate.dayOfWeek.value - 1).toLong()).toString()

        val cachedEntity = dao.getScheduleForWeek(monday)
        var errorMessage: String? = null

        // Нужно ли идти в сеть?
        val shouldFetchRemote = forceRefresh ||
                cachedEntity == null ||
                isCacheExpired(cachedEntity.lastUpdatedTimestamp)

        if (shouldFetchRemote) {
            try {
                // Скачиваем свежие данные с сервера
                val response = Network.api.getSchedule(groupId, date)

                // Сериализуем и сохраняем в БД в фоне
                val jsonString = Json.encodeToString(ScheduleResponse.serializer(), response)
                dao.insertSchedule(
                    WeeklyScheduleEntity(
                        weekStartDate = monday,
                        jsonContent = jsonString,
                        lastUpdatedTimestamp = System.currentTimeMillis()
                    )
                )

                // Очищаем старый кэш (старше xxx дней) для экономии места
                val cacheThresholdMs = currentSettings.cachedDaysNumber * ONE_DAY_IN_MILLIS
                val oldEnough = System.currentTimeMillis() - cacheThresholdMs

                return Pair(response, null)
            } catch (e: Exception) {
                errorMessage = "Не удалось обновить расписание. Показаны сохраненные данные."
            }
        }

        // Если сеть не понадобилась или произошла ошибка — отдаем кэш
        return if (cachedEntity != null) {
            val parsedResponse = json.decodeFromString<ScheduleResponse>(cachedEntity.jsonContent)
            Pair(parsedResponse, errorMessage)
        } else {
            Pair(null, errorMessage ?: "Нет сохраненных данных и отсутствует подключение к сети.")
        }
    }
}