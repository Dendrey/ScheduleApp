# Контракты и структура проекта

## `AppContainer`
- **Объявление:** `class AppContainer`
- **Файл:** `MainActivity.kt`
- **Поля и свойства:**
  - `val settingsStore: SettingsStore by lazy`

## `AuditoryDto`
- **Объявление:** `data class AuditoryDto`
- **Файл:** `data/remote/ScheduleWeekDto.kt`
- **Поля и свойства:**
  - `val id: Int`
  - `val name: String`
  - `val building: BuildingDto?`

## `BuildingDto`
- **Объявление:** `data class BuildingDto`
- **Файл:** `data/remote/ScheduleWeekDto.kt`
- **Поля и свойства:**
  - `val id: Int`
  - `val name: String`
  - `val abbr: String`
  - `val address: String`

## `CacheSettings`
- **Объявление:** `data class CacheSettings`
- **Файл:** `core/CacheSettings.kt`
- **Суть:** параметры политики кэша без расчётов.
- **Зачем:** хранить пороги жизни и обновления в одном месте.
- **Поля и свойства:**
  - `val maxCacheAgeDays: Int` — срок хранения кеша расписания
  - `val refreshPeriodDays: Int` — Частота обновления кеша
  - `val prefetchWeeksCount: Int` — Длина периода предзагрузки

## `FacultyDto`
- **Объявление:** `data class FacultyDto`
- **Файл:** `data/remote/ScheduleWeekDto.kt`
- **Поля и свойства:**
  - `val id: Int`
  - `val name: String`
  - `val abbr: String`

## `GroupDto`
- **Объявление:** `data class GroupDto`
- **Файл:** `data/remote/ScheduleWeekDto.kt`
- **Поля и свойства:**
  - `val id: Int`
  - `val name: String`
  - `val level: Int`
  - `val type: String`
  - `val kind: Int`
  - `val spec: String`
  - `val year: Int`
  - `val faculty: FacultyDto?`

## `LessonDto`
- **Объявление:** `data class LessonDto`
- **Файл:** `data/remote/ScheduleWeekDto.kt`
- **Поля и свойства:**
  - `val subject: String`
  - `val type: Int`
  - `val parity: Int`
  - `val typeObj: LessonTypeDto?`
  - `val groups: List<GroupDto>`
  - `val teachers: List<TeacherDto>`
  - `val auditories: List<AuditoryDto>`

## `LessonTypeDto`
- **Объявление:** `data class LessonTypeDto`
- **Файл:** `data/remote/ScheduleWeekDto.kt`
- **Поля и свойства:**
  - `val id: Int`
  - `val name: String`
  - `val abbr: String`

## `MainActivity`
- **Объявление:** `class MainActivity`
- **Файл:** `MainActivity.kt`
- **Функции**:
  - `override fun onCreate(savedInstanceState: Bundle?)`

## `OfflineFirstScheduleRepository`
- **Объявление:** `class OfflineFirstScheduleRepository`
- **Файл:** `data/repository/OfflineFirstScheduleRepository.kt`
- **Суть:** реализация `ScheduleRepository`, которая сама решает, когда идти в сеть, сохраняет снапшоты в Room и не роняет офлайн-сценарий при ошибках сети.
- **Функции**:
  - `override fun observeWeek(groupId: Int, weekStart: String): Flow<WeekCacheEntity?>`
  - `override suspend fun getWeek( groupId: Int, date: String, forceRefresh: Boolean ): WeekLoadResult<WeekCacheEntity>` — * **Логика `getWeek`:** 1. Приводит `date` к понедельнику (`mondayOfWeek`) и сверяет `fetchedAtMillis` с `settings.refreshPeriodDays`.\n 2. Если кэш свежий и `forceRefresh == false` — возвращает `ACTUAL` и сохранённую запись (с проверкой, не пустая ли неделя).\n 3. Иначе запрашивает сеть по понедельнику, при успехе делает `upsertWeek` и чистит записи старше `settings.maxCacheAgeDays`, возвращая `ACTUAL`. 4. При ошибке сети: если кэш есть — не затирает его и возвращает `EXPIRED` с данными; если кэша нет — возвращает `NOT_EXIST`.
  - `override suspend fun prefetchNextWeeks( groupId: Int, startDateIso: String )`

## `RetrofitScheduleRemoteSource`
- **Объявление:** `class RetrofitScheduleRemoteSource`
- **Файл:** `data/remote/RetrofitScheduleRemoteSource.kt`
- **Суть:** реализация `ScheduleRemoteSource` поверх Retrofit.
- **Зачем:** вызвать `RuzApiService` и безопасно обернуть/нормализовать ошибки сети и парсинга.
- **Функции**:
  - `override suspend fun fetchWeek(groupId: Int, date: String): Result<ScheduleWeekDto>` — (реализация генерируется Retrofit).

## `RuzApiService`
- **Объявление:** `interface RuzApiService`
- **Файл:** `data/remote/RuzApiService.kt`
- **Суть:** Суть: контракт HTTP API для Retrofit; описывает GET `/api/v1/ruz/scheduler/{groupId}`.
- **Зачем:** Зачем: сказать Retrofit, какой запрос собрать; реализацию генерирует сам Retrofit (`retrofit.create(...)`).
- **Функции**:
  - `suspend fun getSchedule( @Path("groupId") groupId: Int, @Query("date") date: String ): ScheduleWeekDto`

## `ScheduleDatabase`
- **Объявление:** `abstract class ScheduleDatabase`
- **Файл:** `data/local/ScheduleDatabase.kt`
- **Функции**:
  - `abstract fun weekCacheDao(): WeekCacheDao` — (абстрактный, реализацию генерирует Room).

## `ScheduleDayDto`
- **Объявление:** `data class ScheduleDayDto`
- **Файл:** `data/remote/ScheduleWeekDto.kt`
- **Поля и свойства:**
  - `val weekday: Int`
  - `val date: String`
  - `val lessons: List<LessonDto>`

## `ScheduleRemoteSource`
- **Объявление:** `interface ScheduleRemoteSource`
- **Файл:** `domain/ScheduleRemoteSource.kt`
- **Суть:** граница сетевого слоя, независимая от Retrofit.
- **Зачем:** абстрагировать сеть от репозитория и зафиксировать форму успеха/ошибки.
- **Функции**:
  - `suspend fun fetchWeek(groupId: Int, date: String): Result<ScheduleWeekDto>`

## `ScheduleRepository`
- **Объявление:** `interface ScheduleRepository`
- **Файл:** `domain/ScheduleRepository.kt`
- **Суть:** контракт работы с расписанием в offline-first режиме — подписка на изменения кэша, загрузка с учётом свежести и фоновая предзагрузка.
- **Зачем:** дать `ViewModel` единую границу без привязки к `OfflineFirstScheduleRepository`, `rawJson` и правилам TTL.
- **Функции**:
  - `fun observeWeek(groupId: Int, weekStart: String): Flow<WeekCacheEntity?>` — (реактивный поток из Room как источник правды, если нужно обновлять экран при фоновых записях)
  - `suspend fun getWeek( groupId: Int, date: String, forceRefresh: Boolean` — (проверка давности, запрос в сеть при необходимости, статус `ACTUAL` / `EXPIRED` / `NOT_EXIST`, данные и признак пустой недели)
  - `suspend fun prefetchNextWeeks( groupId: Int, startDateIso: String )` — (прогрев следующих недель; число недель берётся из `CacheSettings.prefetchWeeksCount`, без дублирования константы в сигнатуре)

## `ScheduleUiState`
- **Объявление:** `data class ScheduleUiState`
- **Файл:** `ui/ScheduleUiState.kt`
- **Поля и свойства:**
  - `val groupId: Int`
  - `val selectedDateIso: String`
  - `val cachedWeek: WeekCacheEntity?`
  - `val isRefreshing: Boolean`
  - `val errorMessage: String?`

## `ScheduleViewModel`
- **Объявление:** `class ScheduleViewModel`
- **Файл:** `ui/ScheduleViewModel.kt`
- **Поля и свойства:**
  - `val uiState: StateFlow<ScheduleUiState>`
- **Функции**:
  - `fun loadWeek(groupId: Int, dateIso: String, forceRefresh: Boolean`

## `ScheduleWeekDto`
- **Объявление:** `data class ScheduleWeekDto`
- **Файл:** `data/remote/ScheduleWeekDto.kt`
- **Суть:** модель JSON-ответа RUZ API для расписания недели.
- **Зачем:** десериализация ответа `kotlinx.serialization` на границе сети.
- **Поля и свойства:**
  - `val week: WeekInfoDto`
  - `val days: List<ScheduleDayDto>`
  - `val group: GroupDto?`

## `SettingsStore`
- **Объявление:** `interface SettingsStore`
- **Файл:** `domain/SettingsStore.kt`
- **Функции**:
  - `fun get(): UserSettings`
  - `fun update(transform: (UserSettings) -> UserSettings)`

## `SimpleSettingsStore`
- **Объявление:** `class SimpleSettingsStore`
- **Файл:** `data/local/SimpleSettingsStore.kt`
- **Функции**:
  - `override fun get(): UserSettings`
  - `override fun update(transform: (UserSettings) -> UserSettings)`

## `TeacherDto`
- **Объявление:** `data class TeacherDto`
- **Файл:** `data/remote/ScheduleWeekDto.kt`
- **Поля и свойства:**
  - `val id: Int`
  - `val oid: Int`
  - `val grade: String`
  - `val chair: String`

## `UserSettings`
- **Объявление:** `data class UserSettings`
- **Файл:** `domain/UserSettings.kt`
- **Поля и свойства:**
  - `val groupId: Int`
  - `val maxCacheAgeDays: Int`
  - `val refreshPeriodDays: Int`
  - `val prefetchWeeksCount: Int`

## `WeekCacheDao`
- **Объявление:** `interface WeekCacheDao`
- **Файл:** `data/local/WeekCacheDao.kt`
- **Суть:** контракт запросов к таблице кэша недель для Room.
- **Зачем:** выдавать реактивный поток данных, записывать/обновлять неделю и удалять протухшие записи; реализацию генерирует Room через KSP.
- **Функции**:
  - `fun observeWeek(groupId: Int, weekStart: String): Flow<WeekCacheEntity?>`
  - `suspend fun getWeek(groupId: Int, weekStart: String): WeekCacheEntity?` — Для проверки TTL и предзагрузки нужен одноразовый suspend-запрос без подписки на поток
  - `suspend fun upsertWeek(entity: WeekCacheEntity)`
  - `suspend fun deleteOlderThan(cutoffMillis: Long): Int`

## `WeekCacheEntity`
- **Объявление:** `data class WeekCacheEntity`
- **Файл:** `data/local/WeekCacheEntity.kt`
- **Поля и свойства:**
  - `val groupId: Int` — ID группы (часть составного ключа).
  - `val weekStart: String` — начало недели в едином формате (например, `2026-12-07`, часть составного ключа).
  - `val rawJson: String` — сохранённый JSON ответа (или сериализованный снапшот), чтобы не раздувать схему раньше времени.
  - `val fetchedAtMillis: Long` — метка времени получения (epoch ms) для строки «обновлено ...».

## `WeekCacheStatus`
- **Объявление:** `enum class WeekCacheStatus`
- **Файл:** `data/repository/WeekLoadResult.kt`

## `WeekInfoDto`
- **Объявление:** `data class WeekInfoDto`
- **Файл:** `data/remote/ScheduleWeekDto.kt`

## `WeekLoadResult`
- **Объявление:** `data class WeekLoadResult`
- **Файл:** `data/repository/WeekLoadResult.kt`
- **Поля и свойства:**
  - `val status: WeekCacheStatus`
  - `val data: T?`
  - `val isEmptyCache: Boolean`
  - `val error: Throwable?`

