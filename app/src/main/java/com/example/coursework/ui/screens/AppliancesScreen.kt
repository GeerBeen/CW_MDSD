package com.example.coursework.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.coursework.domain.model.Appliance
import com.example.coursework.domain.model.AppliancePresets
import com.example.coursework.domain.model.RoomType
import com.example.coursework.ui.theme.StatusDanger
import com.example.coursework.ui.theme.StatusOk
import com.example.coursework.ui.viewmodel.EnergyUiState

@Composable
fun AppliancesScreen(
    state: EnergyUiState,
    onAddOrUpdate: (Appliance) -> Unit,
    onDelete: (Long) -> Unit,
    onToggleTimer: (Long) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedRoom by remember { mutableStateOf<RoomType?>(null) }
    var editingAppliance by remember { mutableStateOf<Appliance?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = state.appliances.filter { app ->
        val matchesQuery = query.isBlank() || app.name.contains(query, ignoreCase = true)
        val matchesRoom = selectedRoom == null || app.room == selectedRoom
        matchesQuery && matchesRoom
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Каталог приладів",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Пошук приладу...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedRoom == null,
                        onClick = { selectedRoom = null },
                        label = { Text("Усі — ${state.appliances.size}") }
                    )
                    RoomType.entries.forEach { room ->
                        FilterChip(
                            selected = selectedRoom == room,
                            onClick = { selectedRoom = if (selectedRoom == room) null else room },
                            label = { Text(room.displayName) }
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { app ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = app.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${app.room.displayName} • ${app.powerWatts} Вт" +
                                    if (app.standbyWatts > 0) ", очік. ${app.standbyWatts} Вт" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (app.dailyScheduleHours > 0.0) {
                                Text(
                                    text = "Графік: ${app.dailyScheduleHours} год/день",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(onClick = { onToggleTimer(app.id) }) {
                            Icon(
                                imageVector = if (app.isActiveNow) Icons.Default.StopCircle else Icons.Default.PlayCircle,
                                contentDescription = if (app.isActiveNow) "Стоп" else "Старт",
                                tint = if (app.isActiveNow) StatusDanger else StatusOk,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        IconButton(onClick = { editingAppliance = app }) {
                            Icon(Icons.Default.Edit, contentDescription = "Редагувати")
                        }
                        IconButton(onClick = { onDelete(app.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Видалити")
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Default.Add, contentDescription = "Додати прилад")
        }
    }

    if (showAddDialog || editingAppliance != null) {
        ApplianceEditorDialog(
            initial = editingAppliance,
            onDismiss = {
                showAddDialog = false
                editingAppliance = null
            },
            onSave = { saved ->
                onAddOrUpdate(saved)
                showAddDialog = false
                editingAppliance = null
            }
        )
    }
}

@Composable
private fun ApplianceEditorDialog(
    initial: Appliance?,
    onDismiss: () -> Unit,
    onSave: (Appliance) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var room by remember { mutableStateOf(initial?.room ?: RoomType.KITCHEN) }
    var power by remember { mutableStateOf(initial?.powerWatts?.toString() ?: "") }
    var standby by remember { mutableStateOf(initial?.standbyWatts?.toString() ?: "0") }
    var schedule by remember { mutableStateOf(initial?.dailyScheduleHours?.toString() ?: "0.0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Новий прилад" else "Редагувати прилад") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (initial == null) {
                    Text("Швидкі пресети:", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppliancePresets.defaultList.take(5).forEach { preset ->
                            SuggestionChip(
                                onClick = {
                                    name = preset.name
                                    room = preset.room
                                    power = preset.powerWatts.toString()
                                    standby = preset.standbyWatts.toString()
                                    schedule = preset.dailyScheduleHours.toString()
                                },
                                label = { Text(preset.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Назва приладу") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RoomType.entries.forEach { r ->
                        FilterChip(
                            selected = room == r,
                            onClick = { room = r },
                            label = { Text(r.displayName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = power,
                    onValueChange = { power = it },
                    label = { Text("Потужність, Вт") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = standby,
                    onValueChange = { standby = it },
                    label = { Text("Режим очікування, Вт") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = schedule,
                    onValueChange = { schedule = it },
                    label = { Text("Регулярний графік, год/день") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val p = power.toIntOrNull() ?: 0
                if (name.isNotBlank() && p > 0) {
                    onSave(
                        Appliance(
                            id = initial?.id ?: 0L,
                            name = name.trim(),
                            room = room,
                            powerWatts = p,
                            standbyWatts = standby.toIntOrNull() ?: 0,
                            isActiveNow = initial?.isActiveNow ?: false,
                            activeSinceTimestamp = initial?.activeSinceTimestamp,
                            dailyScheduleHours = schedule.replace(",", ".").toDoubleOrNull() ?: 0.0
                        )
                    )
                }
            }) {
                Text("Зберегти")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Скасувати") }
        }
    )
}
