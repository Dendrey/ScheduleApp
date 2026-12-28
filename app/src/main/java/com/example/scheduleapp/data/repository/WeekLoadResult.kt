package com.example.scheduleapp.data.repository
/**
 * @essence шаблонный класс выдачи расписания
 * @why
 */
data class WeekLoadResult<T>(
    val status: WeekCacheStatus, // статус кеша
    val data: T?, //  сами данные
    val isEmptyCache: Boolean = false, // является ли строка данных в базе пустой (на всякий случай)
    val error: Throwable? = null // ошибка (при наличии) для соотвествующего уведомления
)

enum class WeekCacheStatus {
    ACTUAL,
    EXPIRED,
    NOT_EXIST
}