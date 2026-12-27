package com.example.scheduleapp

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.Room
import com.example.scheduleapp.data.local.ScheduleDatabase
import com.example.scheduleapp.data.local.SimpleSettingsStore
import com.example.scheduleapp.data.remote.RetrofitScheduleRemoteSource
import com.example.scheduleapp.data.remote.RuzApiService
import com.example.scheduleapp.data.repository.OfflineFirstScheduleRepository
import com.example.scheduleapp.domain.SettingsStore
import com.example.scheduleapp.ui.ScheduleDebugScreen
import com.example.scheduleapp.ui.ScheduleViewModel
import com.example.scheduleapp.ui.theme.ScheduleAppTheme
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory


class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val settingsStore: SettingsStore by lazy {
        SimpleSettingsStore(appContext)
    }

}
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = Room.databaseBuilder(
            applicationContext,
            ScheduleDatabase::class.java,
            "schedule.db"
        ).build()

        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

        val retrofit = Retrofit.Builder()
            .baseUrl("https://ruz.spbstu.ru/")
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

        val api = retrofit.create(RuzApiService::class.java)
        val remoteSource = RetrofitScheduleRemoteSource(api)
        val repository = OfflineFirstScheduleRepository(
            remoteSource = remoteSource,
            cacheDao = db.weekCacheDao(),
            json = json
        )

        val viewModelFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ScheduleViewModel(repository) as T
            }
        }

        setContent {
            ScheduleAppTheme {
                val viewModel: ScheduleViewModel = viewModel(factory = viewModelFactory)
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ScheduleDebugScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
