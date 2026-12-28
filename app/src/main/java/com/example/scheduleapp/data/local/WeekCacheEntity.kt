package com.example.scheduleapp.data.local

import androidx.room.Entity
import androidx.room.Index

/**
 * @essence строка таблицы кэша расписания в SQLite (Room).
 * @why хранить снимок недели по ключу группы и начала недели, чтобы не терять данные для будущего экрана деталей и календаря/нагруженности, а также знать время обновления.
 */
@Entity(
    tableName = "week_cache",
    primaryKeys = ["groupId", "weekStart"],
    indices = [Index(value = ["fetchedAtMillis"])]
)
data class WeekCacheEntity(
    val groupId: Int, // ID группы (часть составного ключа).
    val weekStart: String, // начало недели в едином формате (например, `2026-12-07`, часть составного ключа).
    val rawJson: String, // сохранённый JSON ответа (или сериализованный снапшот), чтобы не раздувать схему раньше времени.
    val fetchedAtMillis: Long // метка времени получения (epoch ms) для строки «обновлено ...».
)
