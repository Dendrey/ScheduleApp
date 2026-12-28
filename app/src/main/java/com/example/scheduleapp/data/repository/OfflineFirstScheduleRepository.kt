package com.example.scheduleapp.data.repository

import com.example.scheduleapp.core.addWeeks
import com.example.scheduleapp.core.mondayOfWeek
import com.example.scheduleapp.data.local.WeekCacheDao
import com.example.scheduleapp.data.local.WeekCacheEntity
import com.example.scheduleapp.core.CacheSettings
import com.example.scheduleapp.domain.ScheduleRemoteSource
import com.example.scheduleapp.domain.ScheduleRepository
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
/**
 * @essence реализация `ScheduleRepository`, которая сама решает, когда идти в сеть, сохраняет снапшоты в Room и не роняет офлайн-сценарий при ошибках сети.
 */
class OfflineFirstScheduleRepository(
    private val remoteSource: ScheduleRemoteSource,
    private val cacheDao: WeekCacheDao,
    private val json: Json,
    private val settings: CacheSettings = CacheSettings(),
    private val clockMillis: () -> Long = System::currentTimeMillis
) : ScheduleRepository {

    override fun observeWeek(groupId: Int, weekStart: String): Flow<WeekCacheEntity?> =
        cacheDao.observeWeek(groupId = groupId, weekStart = mondayOfWeek(weekStart))

    /**
     * * **Логика `getWeek`:**
     * 1. Приводит `date` к понедельнику (`mondayOfWeek`) и сверяет `fetchedAtMillis` с `settings.refreshPeriodDays`.
     * 2. Если кэш свежий и `forceRefresh == false` — возвращает `ACTUAL` и сохранённую запись (с проверкой, не пустая ли неделя).
     * 3. Иначе запрашивает сеть по понедельнику, при успехе делает `upsertWeek` и чистит записи старше `settings.maxCacheAgeDays`, возвращая `ACTUAL`.
     * 4. При ошибке сети: если кэш есть — не затирает его и возвращает `EXPIRED` с данными; если кэша нет — возвращает `NOT_EXIST`.
     */
    override suspend fun getWeek(
        groupId: Int,
        date: String,
        forceRefresh: Boolean
    ): WeekLoadResult<WeekCacheEntity> {
        val monday = mondayOfWeek(date)
        val now = clockMillis()
        val ttlMillis = TimeUnit.DAYS.toMillis(settings.refreshPeriodDays.toLong())
        val cached = cacheDao.getWeek(groupId = groupId, weekStart = monday)

        val isFresh = cached != null && (now - cached.fetchedAtMillis) <= ttlMillis
        if (!forceRefresh && isFresh) {
            return WeekLoadResult(
                status = WeekCacheStatus.ACTUAL,
                data = cached,
                isEmptyCache = isRawJsonEmptyWeek(cached.rawJson)
            )
        }

        val remoteResult = remoteSource.fetchWeek(groupId = groupId, date = monday)
        return remoteResult.fold(
            onSuccess = { dto ->
                val writeTime = clockMillis()
                val raw = json.encodeToString(dto)
                val entity = WeekCacheEntity(
                    groupId = groupId,
                    weekStart = monday,
                    rawJson = raw,
                    fetchedAtMillis = writeTime
                )
                cacheDao.upsertWeek(entity)
                cacheDao.deleteOlderThan(
                    writeTime - TimeUnit.DAYS.toMillis(settings.maxCacheAgeDays.toLong())
                )
                WeekLoadResult(
                    status = WeekCacheStatus.ACTUAL,
                    data = entity,
                    isEmptyCache = dto.days.isEmpty()
                )
            },
            onFailure = { error ->
                if (cached != null) {
                    WeekLoadResult(
                        status = WeekCacheStatus.EXPIRED,
                        data = cached,
                        isEmptyCache = isRawJsonEmptyWeek(cached.rawJson),
                        error = error
                    )
                } else {
                    WeekLoadResult(
                        status = WeekCacheStatus.NOT_EXIST,
                        data = null,
                        error = error
                    )
                }
            }
        )
    }

    override suspend fun prefetchNextWeeks(
        groupId: Int,
        startDateIso: String
    ) {
        val count = settings.prefetchWeeksCount
        val ttlMillis = TimeUnit.DAYS.toMillis(settings.refreshPeriodDays.toLong())

        for (offset in 1..count) {
            val nextMonday = addWeeks(startDateIso, offset)
            val cached = cacheDao.getWeek(groupId = groupId, weekStart = nextMonday)
            val isFresh = cached != null && (clockMillis() - cached.fetchedAtMillis) <= ttlMillis
            if (!isFresh) {
                prefetchWeek(groupId = groupId, monday = nextMonday)
            }
        }
    }

    private suspend fun prefetchWeek(groupId: Int, monday: String) {
        runCatching {
            getWeek(groupId = groupId, date = monday, forceRefresh = false)
        }
    }

    private fun isRawJsonEmptyWeek(rawJson: String): Boolean =
        runCatching {
            val dto = json.decodeFromString<com.example.scheduleapp.data.remote.ScheduleWeekDto>(rawJson)
            dto.days.isEmpty()
        }.getOrDefault(false)
}