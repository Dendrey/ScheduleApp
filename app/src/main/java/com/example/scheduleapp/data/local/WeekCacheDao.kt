package com.example.scheduleapp.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * @essence контракт запросов к таблице кэша недель для Room.
 * @why выдавать реактивный поток данных, записывать/обновлять неделю и удалять протухшие записи; реализацию генерирует Room через KSP.
 */
@Dao
interface WeekCacheDao {

    @Query(
        """
        SELECT * FROM week_cache
        WHERE groupId = :groupId AND weekStart = :weekStart
        LIMIT 1
        """
    )
    fun observeWeek(groupId: Int, weekStart: String): Flow<WeekCacheEntity?>


    @Query(
        """
    SELECT * FROM week_cache
    WHERE groupId = :groupId AND weekStart = :weekStart
    LIMIT 1
    """
    )
    suspend fun getWeek(groupId: Int, weekStart: String): WeekCacheEntity? // Для проверки TTL и предзагрузки нужен одноразовый suspend-запрос без подписки на поток


    @Upsert
    suspend fun upsertWeek(entity: WeekCacheEntity)

    @Query(
        """
        DELETE FROM week_cache
        WHERE fetchedAtMillis < :cutoffMillis
        """
    )
    suspend fun deleteOlderThan(cutoffMillis: Long): Int
}
