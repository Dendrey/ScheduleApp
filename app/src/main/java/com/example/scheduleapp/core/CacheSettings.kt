package com.example.scheduleapp.core
/**
 * @essence параметры политики кэша без расчётов.
 * @why хранить пороги жизни и обновления в одном месте.
 * @property maxCacheAgeDays срок хранения кеша расписания
 */
data class CacheSettings(
    val maxCacheAgeDays: Int = 30,
    val refreshPeriodDays: Int = 1, // Частота обновления кеша
    /** Длина периода предзагрузки */
    val prefetchWeeksCount: Int = 2
)
