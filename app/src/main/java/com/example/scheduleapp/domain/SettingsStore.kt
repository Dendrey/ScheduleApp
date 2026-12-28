// Файл: domain/SettingsStore.kt
package com.example.scheduleapp.domain
/**
 * @essence минимальный контракт синхронного чтения и обновления `UserSettings`.
 * @why отделить логику приложения от способа хранения — сейчас под ним работает `SharedPreferences + JSON`, позже можно безболезненно подменить на `DataStore` или реактивный вариант.
 */
interface SettingsStore {
    fun get(): UserSettings
    fun update(transform: (UserSettings) -> UserSettings)
}