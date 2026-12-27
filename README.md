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
  - `getWeek(groupId: Int, weekStart: String)` -> `WeekCacheEntity`  Для проверки TTL и предзагрузки нужен одноразовый suspend-запрос без подписки на поток

# `abstract class ScheduleDatabase`
- Файл: `data/local/ScheduleDatabase.kt`
- Суть: точка входа в локальную SQLite-базу Room.
- Зачем: связать сущности (`WeekCacheEntity`), версию схемы и выдать DAO; инстанс создаётся один раз через `Room.databaseBuilder(...)`.
- Публичные поля: нет.
- Методы:
  - `weekCacheDao()` -> `WeekCacheDao` (абстрактный, реализацию генерирует Room).

# `interface ScheduleRepository`
* **Файл:** `domain/ScheduleRepository.kt`
* **Суть:** контракт работы с расписанием в offline-first режиме — подписка на изменения кэша, загрузка с учётом свежести и фоновая предзагрузка.
* **Зачем:** дать `ViewModel` единую границу без привязки к `OfflineFirstScheduleRepository`, `rawJson` и правилам TTL.
* **Поля:** нет.
* **Методы:**
  * `observeWeek(groupId: Int, weekStart: String)` -> `Flow<WeekCacheEntity?>` (реактивный поток из Room как источник правды, если нужно обновлять экран при фоновых записях)
  * `getWeek(groupId: Int, date: String, forceRefresh: Boolean = false)` -> `WeekLoadResult<WeekCacheEntity>` (проверка давности, запрос в сеть при необходимости, статус `ACTUAL` / `EXPIRED` / `NOT_EXIST`, данные и признак пустой недели)
  * `prefetchNextWeeks(groupId: Int, startDateIso: String)` -> `Unit` (прогрев следующих недель; число недель берётся из `CacheSettings.prefetchWeeksCount`, без дублирования константы в сигнатуре)



# `class OfflineFirstScheduleRepository`

* **Файл:** `data/repository/OfflineFirstScheduleRepository.kt`
* **Суть:** реализация `ScheduleRepository`, которая сама решает, когда идти в сеть, сохраняет снапшоты в Room и не роняет офлайн-сценарий при ошибках сети.


* **Конструктор / приватные поля:**
  * `private val remoteSource: ScheduleRemoteSource`
  * `private val cacheDao: WeekCacheDao`
  * `private val json: Json`
  * `private val settings: CacheSettings = CacheSettings()`
  * `private val clockMillis: () -> Long = System::currentTimeMillis`


* **Логика `getWeek`:**
1. Приводит `date` к понедельнику (`mondayOfWeek`) и сверяет `fetchedAtMillis` с `settings.refreshPeriodDays`.
2. Если кэш свежий и `forceRefresh == false` — возвращает `ACTUAL` и сохранённую запись (с проверкой, не пустая ли неделя).
3. Иначе запрашивает сеть по понедельнику, при успехе делает `upsertWeek` и чистит записи старше `settings.maxCacheAgeDays`, возвращая `ACTUAL`.
4. При ошибке сети: если кэш есть — не затирает его и возвращает `EXPIRED` с данными; если кэша нет — возвращает `NOT_EXIST`.


* **Внутренние методы:**
* `private suspend fun prefetchWeek(groupId: Int, monday: String)` — тихий прогрев одной недели с подавлением ошибок.

# `data class WeekLoadResult<T>`
* **Файл**: `domain/WeekLoadResult.kt`
* **Суть:** шаблонный класс выдачи расписания
* **Поля:**
  * `val status: WeekCacheStatus` -- статус кеша
  * `val data: T?` -- сами данные
  * `val isEmptyCache: Boolean = false` -- является ли строка данных в базе пустой (на всякий случай)
  * `val error: Throwable? = null` -- ошибка (при наличии) для соотвествующего уведомления 


# `data class CacheSettings`
- Файл: `domain/CacheSettings.kt`
- Суть: параметры политики кэша без расчётов.
- Зачем: хранить пороги жизни и обновления в одном месте.
- Публичные поля:
  - `maxCacheAgeDays: Int` -- время хранения кеша
  - `refreshPeriodDays: Int` -- частота обновления кеша на актуальный период
  - `val prefetchWeeksCount: Int` -- размер "актуального периода" который поддерживается регулярными обновлениями кеша
- Методы: нет.

# `core/DateUtils.kt`
- Файл: `core/DateUtils.kt`
- Суть: общие чистые функции работы с датами.
- Зачем: нормализовать любую дату к понедельнику недели для ключей и сравнений.
- Функции:
  - `mondayOfWeek(dateIso: String)` -> `String` — перобразует день в начало соотвестующей недели
  - `addWeeks(dateIso: String, weeks: Int)` -> `String` — как предыдущая, но плюс сдвиг на несколько недель.



# `data class UserSettings`

* Файл: `domain/UserSettings.kt`
* Суть: единая сериализуемая модель пользовательских настроек (группа и параметры кэша/предзагрузки, позже сюда же добавятся флаги UI).
* Зачем: хранить все параметры приложения в одном объекте и не плодить отдельные классы вроде `CacheSettings`.
* Поля: `groupId: Int = 44964`, `maxCacheAgeDays: Int = 30`, `refreshPeriodDays: Int = 1`, `prefetchWeeksCount: Int = 2`.
* Методы: нет (стандартные методы `data class` + сериализация через `@Serializable`).

# `interface SettingsStore`

* Файл: `domain/SettingsStore.kt`
* Суть: минимальный контракт синхронного чтения и обновления `UserSettings`.
* Зачем: отделить логику приложения от способа хранения — сейчас под ним работает `SharedPreferences + JSON`, позже можно безболезненно подменить на `DataStore` или реактивный вариант.
* Поля: нет.
* Методы:
* `fun get()` -> `UserSettings`
* `fun update(transform: (UserSettings) -> UserSettings)` -> `Unit`



# `class SimpleSettingsStore`

* Файл: `data/local/SimpleSettingsStore.kt`
* Суть: простая реализация `SettingsStore`, сохраняющая весь объект `UserSettings` одной JSON-строкой в `SharedPreferences`.
* Зачем: быстро получить рабочее сохранение настроек без `DataStore`, `Flow` и ручного перечисления ключей на каждое новое поле.
* Поля: `prefs: SharedPreferences` (файл `"app_settings"`), `json: Json` (с `ignoreUnknownKeys = true`), константа `KEY_SETTINGS = "user_settings"`.
* Методы:
* `override fun get()` -> `UserSettings`
* `override fun update(transform: (UserSettings) -> UserSettings)` -> `Unit` (с записью через `prefs.edit { putString(...) }`).



# `class AppContainer`

* Файл: `app/AppContainer.kt`
* Суть: простой ручной контейнер зависимостей, создающий единственный экземпляр `SettingsStore` на приложение.
* Зачем: не создавать новое хранилище в каждом экране или `ViewModel` и иметь одну точку, где позже можно заменить `SimpleSettingsStore` на другую реализацию.
* Поля: `appContext: Context`, `val settingsStore: SettingsStore` (`by lazy { SimpleSettingsStore(appContext) }`).
* Методы: нет.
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



