# `interface RuzApiService`
- Файл: `data/remote/RuzApiService.kt`
- Суть: контракт HTTP API для Retrofit; описывает GET `/api/v1/ruz/scheduler/{groupId}`.
- Зачем: сказать Retrofit, какой запрос собрать; реализацию генерирует сам Retrofit (`retrofit.create(...)`).
- Поля: нет.
- Методы:
  - `suspend fun getScheduler(groupId: Int, date: String)` -> `ScheduleWeekDto`

# `interface ScheduleRemoteSource`
- Файл: `domain/ScheduleRemoteSource.kt`
- Суть: граница сетевого слоя, независимая от Retrofit.
- Зачем: абстрагировать сеть от репозитория и зафиксировать форму успеха/ошибки.
- Поля: нет.
- Методы:
  - `suspend fun fetchWeek(groupId: Int, date: String)` -> `Result<ScheduleWeekDto>`

# `class RetrofitScheduleRemoteSource`
- Файл: `data/remote/RetrofitScheduleRemoteSource.kt`
- Суть: реализация `ScheduleRemoteSource` поверх Retrofit.
- Зачем: вызвать `RuzApiService` и безопасно обернуть/нормализовать ошибки сети и парсинга.
- Конструктор / приватные поля:
  - `private val api: RuzApiService` (реализация генерируется Retrofit).
- Методы: только из `ScheduleRemoteSource` (в шпаргалке не дублируем).

# `data class ScheduleWeekDto`
- Файл: `data/remote/ScheduleWeekDto.kt`
- Суть: модель JSON-ответа RUZ API для расписания недели.
- Зачем: десериализация ответа `kotlinx.serialization` на границе сети.
- Публичные поля:
  - `week: WeekInfoDto`
  - `days: List<ScheduleDayDto>`
  - `group: GroupDto?`
- Приватные поля / методы: нет.


# `data class WeekCacheEntity`
- Файл: `data/local/WeekCacheEntity.kt`
- Суть: строка таблицы кэша расписания в SQLite (Room).
- Зачем: хранить снимок недели по ключу группы и начала недели, чтобы не терять данные для будущего экрана деталей и календаря/нагруженности, а также знать время обновления.
- Публичные поля:
  - `groupId: Int` — ID группы (часть составного ключа).
  - `weekStart: String` — начало недели в едином формате (например, `2026-12-07`, часть составного ключа).
  - `rawJson: String` — сохранённый JSON ответа (или сериализованный снапшот), чтобы не раздувать схему раньше времени.
  - `fetchedAtMillis: Long` — метка времени получения (epoch ms) для строки «обновлено ...».
- Приватные поля / методы: нет.

# `interface WeekCacheDao`
- Файл: `data/local/WeekCacheDao.kt`
- Суть: контракт запросов к таблице кэша недель для Room.
- Зачем: выдавать реактивный поток данных, записывать/обновлять неделю и удалять протухшие записи; реализацию генерирует Room через KSP.
- Поля: нет.
- Методы:
  - `observeWeek(groupId: Int, weekStart: String)` -> `Flow<WeekCacheEntity?>`
  - `upsertWeek(entity: WeekCacheEntity)` -> `Unit` (`suspend`)
  - `deleteOlderThan(cutoffMillis: Long)` -> `Int` (или `Unit`, `suspend`)

# `abstract class ScheduleDatabase`
- Файл: `data/local/ScheduleDatabase.kt`
- Суть: точка входа в локальную SQLite-базу Room.
- Зачем: связать сущности (`WeekCacheEntity`), версию схемы и выдать DAO; инстанс создаётся один раз через `Room.databaseBuilder(...)`.
- Публичные поля: нет.
- Методы:
  - `weekCacheDao()` -> `WeekCacheDao` (абстрактный, реализацию генерирует Room).

# `interface ScheduleRepository`
- Файл: `domain/ScheduleRepository.kt`
- Суть: полный контракт работы с расписанием (наблюдение, обновление, предзагрузка).
- Методы:
  - `observeWeek(groupId: Int, weekStart: String)` -> `Flow<WeekCacheEntity?>`
  - `refreshWeek(groupId: Int, date: String)` -> `Result<Unit>`
  - `prefetchWeek(groupId: Int, date: String)` -> `Unit` (тихий прогрев кэша)

# `class OfflineFirstScheduleRepository`
- Файл: `data/repository/OfflineFirstScheduleRepository.kt`
- Доп. приватные поля (конструктор):
  - `private val maxCachedWeeksPerGroup: Int = 6`
- Логика при `refreshWeek`:
  1. Запросить сеть через `remoteSource.fetchWeek(...)`.
  2. При успехе записать `WeekCacheEntity`, подрезать хвост старше `maxCacheAgeDays`.
  3. При ошибке вернуть `Result.failure`, не трогая существующие строки.



# `data class CacheSettings`
- Файл: `domain/CacheSettings.kt`
- Суть: параметры политики кэша без расчётов.
- Зачем: хранить пороги жизни и обновления в одном месте.
- Публичные поля:
  - `maxCacheAgeDays: Int = 30`
  - `refreshPeriodDays: Int = 1`
- Методы: нет.

# `core/DateUtils.kt`
- Файл: `core/DateUtils.kt`
- Суть: общие чистые функции работы с датами.
- Зачем: нормализовать любую дату к понедельнику недели для ключей и сравнений.
- Функции:
  - `mondayOfWeek(dateIso: String)` -> `String`

---

# Словарь
- **Интерфейс** — список обязательств (сигнатур) без реализации.
- **DTO** — структура данных для сериализации/десериализации внешнего формата (JSON).
- **Constructor Injection** — передача зависимостей в класс через параметры конструктора.
- **Entity** — описание строки таблицы в локальной БД (Room).
- **DAO** — интерфейс запросов к БД; реализацию генерирует Room.
- **Flow** — холодный асинхронный поток значений; Room переотправляет его при изменении строки в таблице.
- **RoomDatabase** — абстрактный класс Room, управляющий соединением с SQLite, версиями схемы и выдачей DAO.
- **KSP** — Kotlin Symbol Processing; кодогенератор, по которому Room собирает реализации DAO и БД без рефлексии.



