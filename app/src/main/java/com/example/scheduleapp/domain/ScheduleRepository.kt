package com.example.scheduleapp.domain

import com.example.scheduleapp.data.local.WeekCacheEntity
import com.example.scheduleapp.data.repository.WeekLoadResult
import kotlinx.coroutines.flow.Flow
/**
 * @essence контракт работы с расписанием в offline-first режиме — подписка на изменения кэша, загрузка с учётом свежести и фоновая предзагрузка.
 * @why дать `ViewModel` единую границу без привязки к `OfflineFirstScheduleRepository`, `rawJson` и правилам TTL.
 */
interface ScheduleRepository {
    fun observeWeek(groupId: Int, weekStart: String): Flow<WeekCacheEntity?> // (реактивный поток из Room как источник правды, если нужно обновлять экран при фоновых записях)

    suspend fun getWeek(
        groupId: Int,
        date: String,
        forceRefresh: Boolean = false
    ): WeekLoadResult<WeekCacheEntity> // (проверка давности, запрос в сеть при необходимости, статус `ACTUAL` / `EXPIRED` / `NOT_EXIST`, данные и признак пустой недели)

    suspend fun prefetchNextWeeks(
        groupId: Int,
        startDateIso: String
    ) //  (прогрев следующих недель; число недель берётся из `CacheSettings.prefetchWeeksCount`, без дублирования константы в сигнатуре)
}