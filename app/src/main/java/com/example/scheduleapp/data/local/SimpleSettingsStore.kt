// Файл: data/local/SimpleSettingsStore.kt
package com.example.scheduleapp.data.local

import android.content.Context
import com.example.scheduleapp.domain.SettingsStore
import com.example.scheduleapp.domain.UserSettings
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import androidx.core.content.edit
/**
 * @essence простая реализация `SettingsStore`, сохраняющая весь объект `UserSettings` одной JSON-строкой в `SharedPreferences`.
 * @why быстро получить рабочее сохранение настроек без `DataStore`, `Flow` и ручного перечисления ключей на каждое новое поле.
 */
class SimpleSettingsStore(context: Context) : SettingsStore {
    private val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    override fun get(): UserSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return UserSettings()
        return runCatching { json.decodeFromString<UserSettings>(raw) }
            .getOrDefault(UserSettings())
    }

    override fun update(transform: (UserSettings) -> UserSettings) {
        val updated = transform(get())
        prefs.edit { putString(KEY_SETTINGS, json.encodeToString(updated)) }
    }

    private companion object {
        const val KEY_SETTINGS = "user_settings"
    }
}