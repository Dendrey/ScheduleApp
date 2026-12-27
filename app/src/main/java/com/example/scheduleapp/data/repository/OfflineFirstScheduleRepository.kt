package com.example.scheduleapp.data.repository

import com.example.scheduleapp.core.mondayOfWeek
import com.example.scheduleapp.data.local.WeekCacheDao
import com.example.scheduleapp.data.local.WeekCacheEntity
import com.example.scheduleapp.core.CacheSettings
import com.example.scheduleapp.domain.ScheduleRemoteSource
import com.example.scheduleapp.domain.ScheduleRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.days

class OfflineFirstScheduleRepository(
    private val remoteSource: ScheduleRemoteSource,
    private val cacheDao: WeekCacheDao,
    private val json: Json,
    private val settings: CacheSettings = CacheSettings(),
    private val clockMillis: () -> Long = System::currentTimeMillis
) : ScheduleRepository {

    override fun observeWeek(groupId: Int, weekStart: String): Flow<WeekCacheEntity?> =
        cacheDao.observeWeek(groupId = groupId, weekStart = mondayOfWeek(weekStart))

    override suspend fun refreshWeek(groupId: Int, date: String): Result<Unit> {
        val monday = mondayOfWeek(date)
        return remoteSource.fetchWeek(groupId = groupId, date = date).mapCatching { dto ->
            val now = clockMillis()
            val entity = WeekCacheEntity(
                groupId = groupId,
                weekStart = monday,
                rawJson = json.encodeToString(dto),
                fetchedAtMillis = now
            )
            cacheDao.upsertWeek(entity)
            cacheDao.deleteOlderThan(now - settings.maxCacheAgeDays.days.inWholeMilliseconds)
        }
    }

    override suspend fun prefetchWeek(groupId: Int, date: String) {
        runCatching { refreshWeek(groupId = groupId, date = date) }
    }

    suspend fun prefetchNextWeeks(
        groupId: Int,
        startDateIso: String,
        weeksCount: Int = 2
    ) {
        var cursor = LocalDate.parse(mondayOfWeek(startDateIso))
        val ttlMillis = settings.refreshPeriodDays.days.inWholeMilliseconds

        repeat(weeksCount) {
            cursor = cursor.plusWeeks(1)
            val nextWeekStart = cursor.toString()
            val cached = cacheDao.getWeek(groupId = groupId, weekStart = nextWeekStart)

            val isFresh = cached != null && (clockMillis() - cached.fetchedAtMillis) <= ttlMillis
            if (!isFresh) {
                prefetchWeek(groupId = groupId, date = nextWeekStart)
            }
        }
    }

}
