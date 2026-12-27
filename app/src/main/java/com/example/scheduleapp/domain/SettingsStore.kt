// Файл: domain/SettingsStore.kt
package com.example.scheduleapp.domain

interface SettingsStore {
    fun get(): UserSettings
    fun update(transform: (UserSettings) -> UserSettings)
}