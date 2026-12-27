// Файл: domain/UserSettings.kt
package com.example.scheduleapp.domain

import kotlinx.serialization.Serializable

@Serializable
data class UserSettings(
    val groupId: Int = 44964,
    val maxCacheAgeDays: Int = 30,
    val refreshPeriodDays: Int = 1,
    val prefetchWeeksCount: Int = 2
)