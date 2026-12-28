package com.example.scheduleapp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
/**
 * @essence точка входа в локальную SQLite-базу Room.
 * @why связать сущности (`WeekCacheEntity`), версию схемы и выдать DAO; инстанс создаётся один раз через `Room.databaseBuilder(...)`.
 */
@Database(
    entities = [WeekCacheEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ScheduleDatabase : RoomDatabase() {
    abstract fun weekCacheDao(): WeekCacheDao // (абстрактный, реализацию генерирует Room).
}
