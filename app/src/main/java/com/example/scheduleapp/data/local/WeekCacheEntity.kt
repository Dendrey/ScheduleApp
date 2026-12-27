package com.example.scheduleapp.data.local

import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "week_cache",
    primaryKeys = ["groupId", "weekStart"],
    indices = [Index(value = ["fetchedAtMillis"])]
)
data class WeekCacheEntity(
    val groupId: Int,
    val weekStart: String,
    val rawJson: String,
    val fetchedAtMillis: Long
)
