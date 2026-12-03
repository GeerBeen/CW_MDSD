package com.example.coursework.data.repository

import com.example.coursework.data.local.AppDatabase
import com.example.coursework.data.local.SettingsPreferences
import com.example.coursework.data.local.entity.toDomain
import com.example.coursework.data.local.entity.toEntity
import com.example.coursework.data.remote.RetrofitClient
import com.example.coursework.data.remote.dto.SyncPayloadDto
import com.example.coursework.data.remote.dto.toDomain
import com.example.coursework.data.remote.dto.toDto
import com.example.coursework.domain.calculator.EnergyCalculator
import com.example.coursework.domain.model.Appliance
import com.example.coursework.domain.model.ConsumptionLog
import com.example.coursework.domain.model.LogSourceType
import com.example.coursework.domain.model.MeterReading
import com.example.coursework.domain.model.RoomType
import com.example.coursework.domain.model.TariffSettings
import com.example.coursework.domain.model.WeatherInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

sealed class SyncState {
    data object Idle : SyncState()
    data object Loading : SyncState()
    data class Success(val message: String, val timestamp: Long) : SyncState()
    data class Error(val message: String) : SyncState()
}

/**
 * Репозиторій даних (Single Source of Truth):
 * локальна БД Room + SharedPreferences + Open-Meteo API + синхронізація з Ktor-сервером.
 */
class EnergyRepository(
    private val db: AppDatabase,
    private val prefs: SettingsPreferences
) {

    private val applianceDao = db.applianceDao()
    private val logDao = db.consumptionLogDao()
    private val meterDao = db.meterReadingDao()

    val appliances: Flow<List<Appliance>> = applianceDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val logs: Flow<List<ConsumptionLog>> = logDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val meterReadings: Flow<List<MeterReading>> = meterDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    private val _tariffSettings = MutableStateFlow(prefs.loadTariffSettings())
    val tariffSettings: StateFlow<TariffSettings> = _tariffSettings.asStateFlow()

    private val _weatherInfo = MutableStateFlow(
        WeatherInfo(
            cityName = _tariffSettings.value.cityName,
            temperatureC = 2.0,
            description = "Очікування оновлення",
            energyTip = RetrofitClient.buildEnergyTip(2.0)
        )
    )
    val weatherInfo: StateFlow<WeatherInfo> = _weatherInfo.asStateFlow()

    private val _syncState = MutableStateFlow<SyncState>(
        prefs.getLastSyncTimestamp().let { ts ->
            if (ts > 0L) SyncState.Success("Остання синхронізація збережена", ts) else SyncState.Idle
        }
    )
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    val deviceId: String = prefs.getOrCreateDeviceId()

    suspend fun seedIfEmpty() = withContext(Dispatchers.IO) {
        if (applianceDao.count() > 0) return@withContext
        val now = System.currentTimeMillis()
        val seededAppliances = listOf(
            Appliance(1L, "Бойлер 80 л", RoomType.BATHROOM, 1800, 15, isActiveNow = true, activeSinceTimestamp = now - TimeUnit.MINUTES.toMillis(42), dailyScheduleHours = 2.5),
            Appliance(2L, "Холодильник", RoomType.KITCHEN, 150, 0, isActiveNow = false, dailyScheduleHours = 8.0),
            Appliance(3L, "Пральна машина", RoomType.BATHROOM, 1900, 2, isActiveNow = false, dailyScheduleHours = 0.6),
            Appliance(4L, "Ноутбук", RoomType.OFFICE, 65, 2, isActiveNow = true, activeSinceTimestamp = now - TimeUnit.HOURS.toMillis(2), dailyScheduleHours = 6.0),
            Appliance(5L, "Електрочайник", RoomType.KITCHEN, 2000, 0, isActiveNow = false, dailyScheduleHours = 0.35),
            Appliance(6L, "Wi-Fi роутер", RoomType.LIVING_ROOM, 12, 0, isActiveNow = true, activeSinceTimestamp = now - TimeUnit.HOURS.toMillis(5), dailyScheduleHours = 24.0),
            Appliance(7L, "Телевізор LED", RoomType.LIVING_ROOM, 95, 3, isActiveNow = false, dailyScheduleHours = 3.0),
            Appliance(8L, "Обігрівач", RoomType.BEDROOM, 1500, 0, isActiveNow = false, dailyScheduleHours = 1.5)
        )
        applianceDao.insertAll(seededAppliances.map { it.toEntity() })

        val tariff = _tariffSettings.value
        val dayMs = TimeUnit.DAYS.toMillis(1)
        val seededLogs = mutableListOf<ConsumptionLog>()
        for (daysAgo in 0..13) {
            val ts = now - daysAgo * dayMs
            seededAppliances.forEachIndexed { idx, app ->
                val baseHours = if (app.dailyScheduleHours > 0.0) app.dailyScheduleHours else 0.5
                val variation = 0.85 + ((daysAgo + idx) % 4) * 0.1
                val hours = baseHours * variation
                val kwh = EnergyCalculator.calculateKwh(app.powerWatts, hours)
                val nightShare = if (app.id == 1L || app.id == 2L || app.id == 6L) 0.35 else 0.10
                val nightKwh = kwh * nightShare
                val dayKwh = kwh - nightKwh
                val cost = EnergyCalculator.calculateCostUah(dayKwh, nightKwh, tariff)
                seededLogs += ConsumptionLog(
                    id = 0L,
                    applianceId = app.id,
                    applianceName = app.name,
                    room = app.room,
                    dateTimestamp = ts,
                    durationHours = hours,
                    dayKwh = dayKwh,
                    nightKwh = nightKwh,
                    totalKwh = kwh,
                    costUah = cost,
                    sourceType = if (daysAgo % 3 == 0 && idx == 0) LogSourceType.TIMER else LogSourceType.SCHEDULE
                )
            }
        }
        logDao.insertAll(seededLogs.map { it.toEntity() })

        val seededReadings = listOf(
            MeterReading(0L, now - 1 * dayMs, 4286.4, 1612.8, "Поточний контрольний знімок"),
            MeterReading(0L, now - 15 * dayMs, 4192.0, 1564.2, "Початок періоду")
        )
        meterDao.insertAll(seededReadings.map { it.toEntity() })
    }

    suspend fun addOrUpdateAppliance(appliance: Appliance) = withContext(Dispatchers.IO) {
        val updated = appliance.copy(updatedAt = System.currentTimeMillis())
        if (updated.id == 0L) {
            applianceDao.insert(updated.toEntity())
        } else {
            applianceDao.update(updated.toEntity())
        }
    }

    suspend fun deleteAppliance(applianceId: Long) = withContext(Dispatchers.IO) {
        applianceDao.deleteById(applianceId)
    }

    suspend fun toggleTimer(applianceId: Long) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val target = applianceDao.getById(applianceId)?.toDomain() ?: return@withContext
        if (!target.isActiveNow) {
            applianceDao.updateTimerState(applianceId, true, now, now)
        } else {
            val start = target.activeSinceTimestamp ?: (now - TimeUnit.MINUTES.toMillis(30))
            val (dayH, nightH) = EnergyCalculator.splitDayNightHours(start, now)
            val totalH = (dayH + nightH).coerceAtLeast(0.05)
            val tariff = _tariffSettings.value
            val dayKwh = EnergyCalculator.calculateKwh(target.powerWatts, dayH)
            val nightKwh = EnergyCalculator.calculateKwh(target.powerWatts, nightH)
            val totalKwh = dayKwh + nightKwh
            val cost = EnergyCalculator.calculateCostUah(dayKwh, nightKwh, tariff)

            logDao.insert(
                ConsumptionLog(
                    id = 0L,
                    applianceId = target.id,
                    applianceName = target.name,
                    room = target.room,
                    dateTimestamp = now,
                    durationHours = totalH,
                    dayKwh = dayKwh,
                    nightKwh = nightKwh,
                    totalKwh = totalKwh,
                    costUah = cost,
                    sourceType = LogSourceType.TIMER
                ).toEntity()
            )
            applianceDao.updateTimerState(applianceId, false, null, now)
        }
    }

    suspend fun addManualLog(appliance: Appliance, durationHours: Double, isNightZone: Boolean) =
        withContext(Dispatchers.IO) {
            val tariff = _tariffSettings.value
            val kwh = EnergyCalculator.calculateKwh(appliance.powerWatts, durationHours)
            val dayKwh = if (isNightZone && tariff.isTwoZone) 0.0 else kwh
            val nightKwh = if (isNightZone && tariff.isTwoZone) kwh else 0.0
            val cost = EnergyCalculator.calculateCostUah(dayKwh, nightKwh, tariff)

            logDao.insert(
                ConsumptionLog(
                    id = 0L,
                    applianceId = appliance.id,
                    applianceName = appliance.name,
                    room = appliance.room,
                    dateTimestamp = System.currentTimeMillis(),
                    durationHours = durationHours,
                    dayKwh = dayKwh,
                    nightKwh = nightKwh,
                    totalKwh = kwh,
                    costUah = cost,
                    sourceType = LogSourceType.MANUAL
                ).toEntity()
            )
        }

    suspend fun addMeterReading(dayValue: Double, nightValue: Double, note: String) =
        withContext(Dispatchers.IO) {
            meterDao.insert(
                MeterReading(
                    id = 0L,
                    dateTimestamp = System.currentTimeMillis(),
                    dayValueKwh = dayValue,
                    nightValueKwh = nightValue,
                    note = note
                ).toEntity()
            )
        }

    fun updateTariffSettings(newSettings: TariffSettings) {
        prefs.saveTariffSettings(newSettings)
        _tariffSettings.value = newSettings
    }

    suspend fun refreshWeather() = withContext(Dispatchers.IO) {
        val city = _tariffSettings.value.cityName.ifBlank { "Київ" }
        try {
            val geo = RetrofitClient.geocodingApi.searchCity(name = city)
            val first = geo.results?.firstOrNull()
            val lat = first?.latitude ?: 50.4501
            val lon = first?.longitude ?: 30.5234
            val resolvedName = first?.name ?: city

            val forecast = RetrofitClient.forecastApi.getCurrentWeather(latitude = lat, longitude = lon)
            val current = forecast.current
            if (current != null) {
                _weatherInfo.value = WeatherInfo(
                    cityName = resolvedName,
                    temperatureC = current.temperature2m,
                    description = RetrofitClient.decodeWeatherCode(current.weatherCode),
                    energyTip = RetrofitClient.buildEnergyTip(current.temperature2m)
                )
            }
        } catch (_: Exception) {
            _weatherInfo.value = _weatherInfo.value.copy(
                cityName = city,
                description = "Офлайн-режим"
            )
        }
    }

    suspend fun syncToServer() = withContext(Dispatchers.IO) {
        _syncState.value = SyncState.Loading
        try {
            val api = RetrofitClient.backendApi(_tariffSettings.value.serverUrl)
            val payload = SyncPayloadDto(
                deviceId = deviceId,
                appliances = applianceDao.getAll().map { it.toDomain().toDto() },
                logs = logDao.getAll().map { it.toDomain().toDto() },
                meterReadings = meterDao.getAll().map { it.toDomain().toDto() }
            )
            val response = api.uploadSync(payload)
            prefs.saveLastSyncTimestamp(response.serverTimestamp)
            _syncState.value = SyncState.Success(
                message = "Синхронізовано: ${response.syncedAppliances} приладів, ${response.syncedLogs} записів",
                timestamp = response.serverTimestamp
            )
        } catch (e: Exception) {
            _syncState.value = SyncState.Error("Не вдалося підключитися до сервера: ${e.localizedMessage ?: "помилка мережі"}")
        }
    }

    suspend fun restoreFromServer() = withContext(Dispatchers.IO) {
        _syncState.value = SyncState.Loading
        try {
            val api = RetrofitClient.backendApi(_tariffSettings.value.serverUrl)
            val payload = api.downloadSync(deviceId)
            if (payload.appliances.isEmpty()) {
                _syncState.value = SyncState.Error("На сервері ще немає резервної копії для цього пристрою")
                return@withContext
            }
            logDao.deleteAll()
            applianceDao.deleteAll()
            meterDao.deleteAll()
            applianceDao.insertAll(payload.appliances.map { it.toDomain().toEntity() })
            logDao.insertAll(payload.logs.map { it.toDomain().toEntity() })
            meterDao.insertAll(payload.meterReadings.map { it.toDomain().toEntity() })
            val now = System.currentTimeMillis()
            prefs.saveLastSyncTimestamp(now)
            _syncState.value = SyncState.Success(
                message = "Відновлено: ${payload.appliances.size} приладів, ${payload.logs.size} записів",
                timestamp = now
            )
        } catch (e: Exception) {
            _syncState.value = SyncState.Error("Помилка відновлення: ${e.localizedMessage ?: "немає зв'язку"}")
        }
    }

    suspend fun buildCsvExport(): String = withContext(Dispatchers.IO) {
        val currentLogs = logDao.getAll().map { it.toDomain() }
        EnergyCalculator.buildCsvReport(currentLogs)
    }
}
