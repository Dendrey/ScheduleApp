package com.example.scheduleapp.core

data class CacheSettings(
    val maxCacheAgeDays: Int = 30,
    val refreshPeriodDays: Int = 1
)
