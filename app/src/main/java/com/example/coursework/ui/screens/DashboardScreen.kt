package com.example.coursework.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.coursework.domain.model.Appliance
import com.example.coursework.ui.components.MetricCard
import com.example.coursework.ui.theme.StatusDanger
import com.example.coursework.ui.theme.StatusOk
import com.example.coursework.ui.theme.StatusWarn
import com.example.coursework.ui.viewmodel.EnergyUiState
import java.util.Locale

@Composable
fun DashboardScreen(
    state: EnergyUiState,
    onToggleTimer: (Long) -> Unit,
    onAddManualLog: (Appliance, Double, Boolean) -> Unit,
    onRefreshWeather: () -> Unit
) {
    var showQuickLogDialog by remember { mutableStateOf(false) }
    val activeAppliances = state.appliances.filter { it.isActiveNow }
    val budgetRatio = (state.forecast.budgetUsagePercent / 100.0).toFloat().coerceIn(0f, 1f)
    val budgetColor = when {
        state.forecast.budgetUsagePercent >= 100.0 -> StatusDanger
        state.forecast.budgetUsagePercent >= 80.0 -> StatusWarn
        else -> StatusOk
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ЕнергоМонітор",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = if (state.tariff.isTwoZone)
                            "Двозонний тариф • ${String.format(Locale.US, "%.2f", state.tariff.dayRateUah)} / ${String.format(Locale.US, "%.2f", state.tariff.nightRateUah)} грн"
                        else
                            "Єдиний тариф • ${String.format(Locale.US, "%.2f", state.tariff.dayRateUah)} грн/кВт·год",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showQuickLogDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Запис")
                }
            }
        }

        // KPI ряд
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "За сьогодні",
                    value = String.format(Locale.US, "%.1f кВт·год", state.todayKwh),
                    subtitle = String.format(Locale.US, "≈ %.0f грн", state.todayCostUah),
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Прогноз / міс",
                    value = String.format(Locale.US, "%.0f грн", state.forecast.projectedMonthCostUah),
                    subtitle = String.format(Locale.US, "%.0f кВт·год", state.forecast.projectedMonthKwh),
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Місячний бюджет та прогрес
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Місячний бюджет",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "%.0f / %.0f грн (%.0f%%)",
                                state.forecast.currentMonthCostUah,
                                state.tariff.monthlyBudgetUah,
                                state.forecast.budgetUsagePercent
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = budgetColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { budgetRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = budgetColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (state.forecast.projectedMonthCostUah > state.tariff.monthlyBudgetUah)
                            "Увага: за поточним темпом очікується перевищення бюджету."
                        else
                            "Темп витрат у межах місячного ліміту.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Погодний контекст (Open-Meteo)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Cloud,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${state.weather.cityName}: ${String.format(Locale.US, "%+.0f°C", state.weather.temperatureC)} • ${state.weather.description}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = state.weather.energyTip,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    IconButton(onClick = onRefreshWeather) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Оновити погоду",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Активні прилади (таймери)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Активні зараз — ${activeAppliances.size}",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${state.activePowerWatts} Вт",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        if (activeAppliances.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "Немає активних таймерів. Запустіть прилад у вкладці «Прилади».",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(activeAppliances, key = { it.id }) { app ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = app.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${app.room.displayName} • ${app.powerWatts} Вт",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onToggleTimer(app.id) }) {
                            Icon(
                                imageVector = Icons.Default.StopCircle,
                                contentDescription = "Зупинити таймер",
                                tint = StatusDanger,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQuickLogDialog && state.appliances.isNotEmpty()) {
        QuickManualLogDialog(
            appliances = state.appliances,
            isTwoZone = state.tariff.isTwoZone,
            onDismiss = { showQuickLogDialog = false },
            onSave = { appliance, hours, isNight ->
                onAddManualLog(appliance, hours, isNight)
                showQuickLogDialog = false
            }
        )
    }
}

@Composable
private fun QuickManualLogDialog(
    appliances: List<Appliance>,
    isTwoZone: Boolean,
    onDismiss: () -> Unit,
    onSave: (Appliance, Double, Boolean) -> Unit
) {
    var selected by remember { mutableStateOf(appliances.first()) }
    var hoursText by remember { mutableStateOf("1.5") }
    var isNight by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ручний запис споживання") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Оберіть прилад:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    appliances.forEach { app ->
                        FilterChip(
                            selected = selected.id == app.id,
                            onClick = { selected = app },
                            label = { Text(app.name) }
                        )
                    }
                }
                OutlinedTextField(
                    value = hoursText,
                    onValueChange = { hoursText = it },
                    label = { Text("Тривалість роботи, год") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isTwoZone) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Нічна зона 23:00–07:00")
                        Switch(checked = isNight, onCheckedChange = { isNight = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val hours = hoursText.replace(",", ".").toDoubleOrNull() ?: 1.0
                if (hours > 0.0) onSave(selected, hours, isNight)
            }) {
                Text("Зберегти")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Скасувати") }
        }
    )
}
