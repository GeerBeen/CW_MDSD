package com.example.coursework.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.coursework.data.repository.EnergyRepository
import com.example.coursework.data.repository.SyncState
import com.example.coursework.domain.calculator.EnergyCalculator
import com.example.coursework.domain.model.AnalyticsPeriod
import com.example.coursework.domain.model.Appliance
import com.example.coursework.domain.model.BreakdownItem
import com.example.coursework.domain.model.ConsumptionLog
import com.example.coursework.domain.model.DailyConsumptionPoint
import com.example.coursework.domain.model.ForecastSummary
import com.example.coursework.domain.model.MeterReading
import com.example.coursework.domain.model.MeterReconciliation
import com.example.coursework.domain.model.TariffSettings
import com.example.coursework.domain.model.WeatherInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class EnergyUiState(
    val appliances: List<Appliance> = emptyList(),
    val logs: List<ConsumptionLog> = emptyList(),
    val meterReadings: List<MeterReading> = emptyList(),
    val tariff: TariffSettings = TariffSettings(),
    val weather: WeatherInfo = WeatherInfo("Київ", 2.0, "Очікування оновлення", ""),
    val syncState: SyncState = SyncState.Idle,
    val deviceId: String = "",
    val selectedPeriod: AnalyticsPeriod = AnalyticsPeriod.WEEK,
    val todayKwh: Double = 0.0,
    val todayCostUah: Double = 0.0,
    val activePowerWatts: Int = 0,
    val forecast: ForecastSummary = ForecastSummary(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0),
    val dailyPoints: List<DailyConsumptionPoint> = emptyList(),
    val topAppliances: List<BreakdownItem> = emptyList(),
    val roomBreakdown: List<BreakdownItem> = emptyList(),
    val meterReconciliation: MeterReconciliation? = null
)

class EnergyViewModel(
    private val repository: EnergyRepository
) : ViewModel() {

    private val selectedPeriodFlow = MutableStateFlow(AnalyticsPeriod.WEEK)

    init {
        viewModelScope.launch {
            repository.seedIfEmpty()
            repository.refreshWeather()
        }
    }

    val uiState: StateFlow<EnergyUiState> = combine(
        repository.appliances,
        repository.logs,
        repository.meterReadings,
        repository.tariffSettings,
        repository.weatherInfo,
        repository.syncState,
        selectedPeriodFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val appliances = values[0] as List<Appliance>
        @Suppress("UNCHECKED_CAST")
        val logs = values[1] as List<ConsumptionLog>
        @Suppress("UNCHECKED_CAST")
        val readings = values[2] as List<MeterReading>
        val tariff = values[3] as TariffSettings
        val weather = values[4] as WeatherInfo
        val syncState = values[5] as SyncState
        val period = values[6] as AnalyticsPeriod

        buildUiState(appliances, logs, readings, tariff, weather, syncState, period)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EnergyUiState(deviceId = repository.deviceId)
    )

    fun setAnalyticsPeriod(period: AnalyticsPeriod) {
        selectedPeriodFlow.value = period
    }

    fun addOrUpdateAppliance(appliance: Appliance) {
        viewModelScope.launch { repository.addOrUpdateAppliance(appliance) }
    }

    fun deleteAppliance(id: Long) {
        viewModelScope.launch { repository.deleteAppliance(id) }
    }

    fun toggleTimer(id: Long) {
        viewModelScope.launch { repository.toggleTimer(id) }
    }

    fun addManualLog(appliance: Appliance, durationHours: Double, isNightZone: Boolean) {
        viewModelScope.launch { repository.addManualLog(appliance, durationHours, isNightZone) }
    }

    fun addMeterReading(dayValue: Double, nightValue: Double, note: String) {
        viewModelScope.launch { repository.addMeterReading(dayValue, nightValue, note) }
    }

    fun updateTariff(settings: TariffSettings) {
        repository.updateTariffSettings(settings)
        viewModelScope.launch { repository.refreshWeather() }
    }

    fun refreshWeather() {
        viewModelScope.launch { repository.refreshWeather() }
    }

    fun syncToServer() {
        viewModelScope.launch { repository.syncToServer() }
    }

    fun restoreFromServer() {
        viewModelScope.launch { repository.restoreFromServer() }
    }

    fun buildCsvExport(): String = EnergyCalculator.buildCsvReport(uiState.value.logs)

    private fun buildUiState(
        appliances: List<Appliance>,
        logs: List<ConsumptionLog>,
        readings: List<MeterReading>,
        tariff: TariffSettings,
        weather: WeatherInfo,
        syncState: SyncState,
        period: AnalyticsPeriod
    ): EnergyUiState {
        val now = System.currentTimeMillis()
        val dayMs = TimeUnit.DAYS.toMillis(1)

        val todayLogs = logs.filter { now - it.dateTimestamp < dayMs }
        val todayKwh = todayLogs.sumOf { it.totalKwh }
        val todayCost = todayLogs.sumOf { it.costUah }
        val activePower = appliances.filter { it.isActiveNow }.sumOf { it.powerWatts }

        val periodDays = when (period) {
            AnalyticsPeriod.DAY -> 1
            AnalyticsPeriod.WEEK -> 7
            AnalyticsPeriod.MONTH -> 30
        }
        val periodLogs = logs.filter { now - it.dateTimestamp < periodDays * dayMs }

        val cal = Calendar.getInstance()
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH).coerceAtLeast(14)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val monthLogs = logs.filter { now - it.dateTimestamp < 30 * dayMs }
        val monthKwh = monthLogs.sumOf { it.totalKwh }
        val monthCost = monthLogs.sumOf { it.costUah }

        val forecast = EnergyCalculator.calculateMonthlyForecast(
            currentMonthKwh = monthKwh,
            currentMonthCostUah = monthCost,
            previousMonthKwh = 318.0,
            dayOfMonth = dayOfMonth,
            daysInMonth = daysInMonth,
            tariff = tariff
        )

        val sdf = SimpleDateFormat("dd.MM", Locale.getDefault())
        val chartDays = if (period == AnalyticsPeriod.DAY) 1 else 7
        val dailyPoints = (chartDays - 1 downTo 0).map { offset ->
            val start = now - (offset + 1) * dayMs
            val end = now - offset * dayMs
            val dayItems = logs.filter { it.dateTimestamp in start..end }
            DailyConsumptionPoint(
                label = sdf.format(Date(end)),
                kwh = dayItems.sumOf { it.totalKwh },
                costUah = dayItems.sumOf { it.costUah }
            )
        }

        val totalPeriodKwh = periodLogs.sumOf { it.totalKwh }.coerceAtLeast(0.001)
        val topAppliances = periodLogs
            .groupBy { it.applianceName }
            .map { (name, items) ->
                val kwh = items.sumOf { it.totalKwh }
                BreakdownItem(
                    label = name,
                    kwh = kwh,
                    costUah = items.sumOf { it.costUah },
                    sharePercent = (kwh / totalPeriodKwh) * 100.0
                )
            }
            .sortedByDescending { it.kwh }
            .take(5)

        val roomBreakdown = periodLogs
            .groupBy { it.room }
            .map { (room, items) ->
                val kwh = items.sumOf { it.totalKwh }
                BreakdownItem(
                    label = room.displayName,
                    kwh = kwh,
                    costUah = items.sumOf { it.costUah },
                    sharePercent = (kwh / totalPeriodKwh) * 100.0
                )
            }
            .sortedByDescending { it.kwh }

        val reconciliation = if (readings.size >= 2) {
            val latest = readings[0]
            val previous = readings[1]
            val actualDiff = (latest.totalValueKwh - previous.totalValueKwh).coerceAtLeast(0.0)
            EnergyCalculator.reconcileMeter(actualDiff, monthKwh)
        } else null

        return EnergyUiState(
            appliances = appliances,
            logs = logs,
            meterReadings = readings,
            tariff = tariff,
            weather = weather,
            syncState = syncState,
            deviceId = repository.deviceId,
            selectedPeriod = period,
            todayKwh = todayKwh,
            todayCostUah = todayCost,
            activePowerWatts = activePower,
            forecast = forecast,
            dailyPoints = dailyPoints,
            topAppliances = topAppliances,
            roomBreakdown = roomBreakdown,
            meterReconciliation = reconciliation
        )
    }

    class Factory(private val repository: EnergyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EnergyViewModel(repository) as T
        }
    }
}
