package com.example.scheduleapp.data

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

object Network {
    // Крайне важная настройка!
    // Мы говорим парсеру: "Игнорируй поля в JSON, которые мы не описали в наших классах".
    // Если этого не сделать, приложение упадет, встретив неизвестное поле (например webinar_url).
    private val json = Json { ignoreUnknownKeys = true }

    private val contentType = "application/json".toMediaType()

    // Собираем Retrofit
    private val retrofit = Retrofit.Builder()
        .baseUrl("https://ruz.spbstu.ru/") // Базовый URL всегда должен заканчиваться на слэш!
        .addConverterFactory(json.asConverterFactory(contentType))
        .build()

    // Создаем готовую "пушку", через которую будем делать запросы
    val api: ScheduleApi = retrofit.create(ScheduleApi::class.java)
}