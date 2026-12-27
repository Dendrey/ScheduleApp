package com.example.scheduleapp.ui.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ScheduleDebugScreen(
    viewModel: ScheduleViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val cached = state.cachedWeek

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Debug: Network + Room",
            style = MaterialTheme.typography.titleLarge
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    viewModel.loadWeek(
                        groupId = state.groupId,
                        dateIso = state.selectedDateIso,
                        forceRefresh = true
                    )
                },
                enabled = !state.isRefreshing
            ) {
                Text(if (state.isRefreshing) "Обновляю..." else "Refresh")
            }
        }

        Text("groupId: ${state.groupId} | date: ${state.selectedDateIso}")
        Text("error: ${state.errorMessage ?: "none"}")

        if (cached == null) {
            Text("Room (week_cache): EMPTY")
        } else {
            Text(
                "Room (week_cache): HIT | weekStart=${cached.weekStart} | " +
                        "fetchedAt=${cached.fetchedAtMillis} | jsonLen=${cached.rawJson.length}"
            )
            Text(
                text = cached.rawJson.take(1200),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
