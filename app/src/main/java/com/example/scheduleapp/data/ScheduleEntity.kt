package com.example.scheduleapp.data

import androidx.room.*

// 1. Таблица в БД для хранения расписания конкретной недели
@Entity(tableName = "weekly_schedules")
data class WeeklyScheduleEntity(
    @PrimaryKey val weekStartDate: String, // Ключ: дата начала недели, например "2026-09-07"
    val jsonContent: String,              // Сырой JSON от сервера
    val lastUpdatedTimestamp: Long        // Время последнего успешного скачивания (в миллисекундах)
)

// 2. DAO (Интерфейс для работы с БД)
@Dao
interface ScheduleDao {
    @Query("SELECT * FROM weekly_schedules WHERE weekStartDate = :startDate")
    suspend fun getScheduleForWeek(startDate: String): WeeklyScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: WeeklyScheduleEntity)

    // Удалить старое расписание (старше 30 дней), чтобы не засорять память
    @Query("DELETE FROM weekly_schedules WHERE lastUpdatedTimestamp < :threshold")
    suspend fun clearOldSchedules(threshold: Long)
}

// 3. Главный класс базы данных
@Database(entities = [WeeklyScheduleEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun scheduleDao(): ScheduleDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: android.content.Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "schedule_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}