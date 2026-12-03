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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.coursework.domain.calculator.EnergyCalculator
import com.example.coursework.ui.theme.StatusOk
import com.example.coursework.ui.theme.StatusWarn
import com.example.coursework.ui.viewmodel.EnergyUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ToolTab(val title: String) {
    METER("Лічильник"),
    AUTONOMY("Автономність"),
    WHAT_IF("Що, якщо")
}

@Composable
fun ToolsScreen(
    state: EnergyUiState,
    onAddMeterReading: (Double, Double, String) -> Unit
) {
    var activeTab by remember { mutableStateOf(ToolTab.METER) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Інструменти",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ToolTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.title) }
                    )
                }
            }
        }

        when (activeTab) {
            ToolTab.METER -> item {
                MeterReconciliationSection(
                    state = state,
                    onAddReading = onAddMeterReading
                )
            }

            ToolTab.AUTONOMY -> item {
                AutonomySection(state = state)
            }

            ToolTab.WHAT_IF -> item {
                WhatIfSection(state = state)
            }
        }
    }
}

@Composable
private fun MeterReconciliationSection(
    state: EnergyUiState,
    onAddReading: (Double, Double, String) -> Unit
) {
    var dayInput by remember { mutableStateOf("") }
    var nightInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    val sdf = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        state.meterReconciliation?.let { rec ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Звірка з лічильником", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Реально за лічильником:", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            String.format(Locale.US, "%.1f кВт·год", rec.actualKwh),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Розрахунково за приладами:", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            String.format(Locale.US, "%.1f кВт·год", rec.calculatedKwh),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Розбіжність / Похибка:", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = String.format(
                                Locale.US,
                                "%+.1f кВт·год (%.1f%%)",
                                rec.differenceKwh,
                                rec.errorPercent
                            ),
                            color = if (rec.errorPercent <= 10.0) StatusOk else StatusWarn,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Новий показник лічильника", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = dayInput,
                    onValueChange = { dayInput = it },
                    label = { Text("День / Загальний, кВт·год") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.tariff.isTwoZone) {
                    OutlinedTextField(
                        value = nightInput,
                        onValueChange = { nightInput = it },
                        label = { Text("Ніч, кВт·год") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Коментар") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val d = dayInput.replace(",", ".").toDoubleOrNull() ?: return@Button
                        val n = nightInput.replace(",", ".").toDoubleOrNull() ?: 0.0
                        onAddReading(d, n, noteInput.trim())
                        dayInput = ""
                        nightInput = ""
                        noteInput = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Зберегти показник")
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Історія показників", style = MaterialTheme.typography.titleMedium)
                state.meterReadings.forEach { r ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(sdf.format(Date(r.dateTimestamp)), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            String.format(Locale.US, "%.1f кВт·год", r.totalValueKwh),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutonomySection(state: EnergyUiState) {
    var capacityText by remember { mutableStateOf("1024") }
    var efficiencyText by remember { mutableStateOf("85") }
    var selectedIds by remember(state.appliances) {
        mutableStateOf(
            state.appliances
                .filter { it.powerWatts <= 200 }
                .map { it.id }
                .toSet()
        )
    }

    val selectedDevices = state.appliances.filter { it.id in selectedIds }
    val capacityWh = capacityText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val eff = efficiencyText.replace(",", ".").toDoubleOrNull()?.coerceIn(50.0, 100.0) ?: 85.0
    val result = EnergyCalculator.calculateAutonomy(selectedDevices, capacityWh, eff)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Прогноз автономної роботи",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = result.formattedRuntime,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Навантаження: ${result.totalPowerWatts} Вт • Корисна ємність: ${String.format(Locale.US, "%.0f", result.usableWh)} Вт·год",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Параметри зарядної станції", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("256", "512", "1024", "2048").forEach { preset ->
                        FilterChip(
                            selected = capacityText == preset,
                            onClick = { capacityText = preset },
                            label = { Text("$preset Вт·год") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = capacityText,
                        onValueChange = { capacityText = it },
                        label = { Text("Ємність, Вт·год") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = efficiencyText,
                        onValueChange = { efficiencyText = it },
                        label = { Text("ККД, %") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Оберіть прилади для живлення", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                state.appliances.forEach { app ->
                    val checked = app.id in selectedIds
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selectedIds = if (isChecked) selectedIds + app.id else selectedIds - app.id
                                }
                            )
                            Text(text = app.name, style = MaterialTheme.typography.bodyLarge)
                        }
                        Text(
                            text = "${app.powerWatts} Вт",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WhatIfSection(state: EnergyUiState) {
    var currentWattsText by remember { mutableStateOf("1800") }
    var newWattsText by remember { mutableStateOf("1200") }
    var dailyHoursText by remember { mutableStateOf("2.5") }
    var priceText by remember { mutableStateOf("6500") }

    val result = EnergyCalculator.calculateWhatIf(
        currentPowerWatts = currentWattsText.toIntOrNull() ?: 0,
        newPowerWatts = newWattsText.toIntOrNull() ?: 0,
        dailyHours = dailyHoursText.replace(",", ".").toDoubleOrNull() ?: 0.0,
        tariffRateUah = state.tariff.dayRateUah,
        replacementCostUah = priceText.replace(",", ".").toDoubleOrNull() ?: 0.0
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Річна економія при заміні",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = String.format(Locale.US, "%.0f грн / рік", result.savedAnnualUah),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = String.format(
                        Locale.US,
                        "Економія: %.0f кВт·год/рік",
                        result.savedAnnualKwh
                    ) + (result.paybackMonths?.let {
                        String.format(Locale.US, " • Окупність: %.1f міс.", it)
                    } ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Параметри порівняння", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = currentWattsText,
                    onValueChange = { currentWattsText = it },
                    label = { Text("Поточний прилад, Вт") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newWattsText,
                    onValueChange = { newWattsText = it },
                    label = { Text("Новий енергоефективний, Вт") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dailyHoursText,
                    onValueChange = { dailyHoursText = it },
                    label = { Text("Робота на добу, год") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Вартість нового приладу, грн") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
