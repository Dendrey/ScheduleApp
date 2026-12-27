package com.example.scheduleapp.data.repository

data class WeekLoadResult<T>(
    val status: WeekCacheStatus,
    val data: T?,
    val isEmptyCache: Boolean = false,
    val error: Throwable? = null
)

enum class WeekCacheStatus {
    ACTUAL,
    EXPIRED,
    NOT_EXIST
}