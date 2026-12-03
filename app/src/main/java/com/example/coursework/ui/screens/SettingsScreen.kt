package com.example.coursework.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.coursework.data.repository.SyncState
import com.example.coursework.domain.model.TariffSettings
import com.example.coursework.ui.theme.StatusDanger
import com.example.coursework.ui.theme.StatusOk
import com.example.coursework.ui.viewmodel.EnergyUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    state: EnergyUiState,
    onSaveSettings: (TariffSettings) -> Unit,
    onSyncToServer: () -> Unit,
    onRestoreFromServer: () -> Unit,
    onBuildCsv: () -> String
) {
    val context = LocalContext.current
    var isTwoZone by remember(state.tariff) { mutableStateOf(state.tariff.isTwoZone) }
    var dayRate by remember(state.tariff) { mutableStateOf(state.tariff.dayRateUah.toString()) }
    var budget by remember(state.tariff) { mutableStateOf(state.tariff.monthlyBudgetUah.toString()) }
    var city by remember(state.tariff) { mutableStateOf(state.tariff.cityName) }
    var serverUrl by remember(state.tariff) { mutableStateOf(state.tariff.serverUrl) }
    var savedBanner by remember { mutableStateOf(false) }
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Налаштування",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        // Тарифи та бюджет
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Тариф та ліміти", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Двозонний тариф", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Ніч 23:00–07:00 за коефіцієнтом 0.5",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = isTwoZone, onCheckedChange = { isTwoZone = it })
                    }
                    OutlinedTextField(
                        value = dayRate,
                        onValueChange = { dayRate = it },
                        label = { Text("Базовий тариф, грн/кВт·год") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = budget,
                        onValueChange = { budget = it },
                        label = { Text("Місячний бюджет, грн") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Інтеграції та синхронізація
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Інтеграції та синхронізація", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Ідентифікатор пристрою — ${state.deviceId}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("Місто") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text("URL сервера синхронізації") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveSettings(
                                state.tariff.copy(
                                    isTwoZone = isTwoZone,
                                    dayRateUah = dayRate.replace(",", ".").toDoubleOrNull() ?: state.tariff.dayRateUah,
                                    monthlyBudgetUah = budget.replace(",", ".").toDoubleOrNull() ?: state.tariff.monthlyBudgetUah,
                                    cityName = city.trim().ifBlank { "Київ" },
                                    serverUrl = serverUrl.trim()
                                )
                            )
                            savedBanner = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Зберегти налаштування")
                    }
                    if (savedBanner) {
                        Text(
                            text = "Налаштування збережено, погоду оновлено.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSyncToServer,
                            enabled = state.syncState !is SyncState.Loading,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Надіслати")
                        }
                        OutlinedButton(
                            onClick = onRestoreFromServer,
                            enabled = state.syncState !is SyncState.Loading,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Відновити")
                        }
                    }

                    when (val sync = state.syncState) {
                        is SyncState.Idle -> Unit
                        is SyncState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Виконується синхронізація...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        is SyncState.Success -> {
                            Text(
                                text = "${sync.message} • ${timeFormat.format(Date(sync.timestamp))}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = StatusOk
                            )
                        }

                        is SyncState.Error -> {
                            Text(
                                text = sync.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = StatusDanger
                            )
                        }
                    }
                }
            }
        }

        // Експорт CSV
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Експорт звіту", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Вивантаження історії споживання у форматі CSV — ${state.logs.size} записів.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            val csv = onBuildCsv()
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_SUBJECT, "Звіт енергоспоживання")
                                putExtra(Intent.EXTRA_TEXT, csv)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Поділитися CSV-звітом"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Експортувати CSV")
                    }
                }
            }
        }
    }
}
