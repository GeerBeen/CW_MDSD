package com.example.coursework.data.remote.dto

import com.example.coursework.domain.model.Appliance
import com.example.coursework.domain.model.ConsumptionLog
import com.example.coursework.domain.model.LogSourceType
import com.example.coursework.domain.model.MeterReading
import com.example.coursework.domain.model.RoomType
import com.google.gson.annotations.SerializedName

/**
 * DTO-моделі для обміну даними із сервером Ktor та стороннім сервісом Open-Meteo.
 */
data class ApplianceDto(
    @SerializedName("id") val id: Long,
    @SerializedName("name") val name: String,
    @SerializedName("room") val room: String,
    @SerializedName("power_watts") val powerWatts: Int,
    @SerializedName("standby_watts") val standbyWatts: Int,
    @SerializedName("daily_schedule_hours") val dailyScheduleHours: Double,
    @SerializedName("updated_at") val updatedAt: Long
)

data class ConsumptionLogDto(
    @SerializedName("id") val id: Long,
    @SerializedName("appliance_id") val applianceId: Long,
    @SerializedName("appliance_name") val applianceName: String,
    @SerializedName("room") val room: String,
    @SerializedName("date_timestamp") val dateTimestamp: Long,
    @SerializedName("duration_hours") val durationHours: Double,
    @SerializedName("day_kwh") val dayKwh: Double,
    @SerializedName("night_kwh") val nightKwh: Double,
    @SerializedName("total_kwh") val totalKwh: Double,
    @SerializedName("cost_uah") val costUah: Double,
    @SerializedName("source_type") val sourceType: String
)

data class MeterReadingDto(
    @SerializedName("id") val id: Long,
    @SerializedName("date_timestamp") val dateTimestamp: Long,
    @SerializedName("day_value_kwh") val dayValueKwh: Double,
    @SerializedName("night_value_kwh") val nightValueKwh: Double,
    @SerializedName("note") val note: String
)

data class SyncPayloadDto(
    @SerializedName("device_id") val deviceId: String,
    @SerializedName("appliances") val appliances: List<ApplianceDto>,
    @SerializedName("logs") val logs: List<ConsumptionLogDto>,
    @SerializedName("meter_readings") val meterReadings: List<MeterReadingDto>
)

data class SyncResponseDto(
    @SerializedName("status") val status: String,
    @SerializedName("device_id") val deviceId: String,
    @SerializedName("synced_appliances") val syncedAppliances: Int,
    @SerializedName("synced_logs") val syncedLogs: Int,
    @SerializedName("synced_readings") val syncedReadings: Int,
    @SerializedName("server_timestamp") val serverTimestamp: Long
)

data class HealthResponseDto(
    @SerializedName("status") val status: String,
    @SerializedName("database") val database: String,
    @SerializedName("devices_count") val devicesCount: Int
)

data class GeocodingResponseDto(
    @SerializedName("results") val results: List<GeocodingResultDto>?
)

data class GeocodingResultDto(
    @SerializedName("name") val name: String,
    @SerializedName("latitude") val latitude: Double,
    @SerializedName("longitude") val longitude: Double
)

data class OpenMeteoResponseDto(
    @SerializedName("current") val current: CurrentWeatherDto?
)

data class CurrentWeatherDto(
    @SerializedName("temperature_2m") val temperature2m: Double,
    @SerializedName("weather_code") val weatherCode: Int
)

fun Appliance.toDto() = ApplianceDto(
    id = id,
    name = name,
    room = room.name,
    powerWatts = powerWatts,
    standbyWatts = standbyWatts,
    dailyScheduleHours = dailyScheduleHours,
    updatedAt = updatedAt
)

fun ApplianceDto.toDomain() = Appliance(
    id = id,
    name = name,
    room = runCatching { RoomType.valueOf(room) }.getOrDefault(RoomType.OTHER),
    powerWatts = powerWatts,
    standbyWatts = standbyWatts,
    dailyScheduleHours = dailyScheduleHours,
    updatedAt = updatedAt
)

fun ConsumptionLog.toDto() = ConsumptionLogDto(
    id = id,
    applianceId = applianceId,
    applianceName = applianceName,
    room = room.name,
    dateTimestamp = dateTimestamp,
    durationHours = durationHours,
    dayKwh = dayKwh,
    nightKwh = nightKwh,
    totalKwh = totalKwh,
    costUah = costUah,
    sourceType = sourceType.name
)

fun ConsumptionLogDto.toDomain() = ConsumptionLog(
    id = id,
    applianceId = applianceId,
    applianceName = applianceName,
    room = runCatching { RoomType.valueOf(room) }.getOrDefault(RoomType.OTHER),
    dateTimestamp = dateTimestamp,
    durationHours = durationHours,
    dayKwh = dayKwh,
    nightKwh = nightKwh,
    totalKwh = totalKwh,
    costUah = costUah,
    sourceType = runCatching { LogSourceType.valueOf(sourceType) }.getOrDefault(LogSourceType.MANUAL)
)

fun MeterReading.toDto() = MeterReadingDto(
    id = id,
    dateTimestamp = dateTimestamp,
    dayValueKwh = dayValueKwh,
    nightValueKwh = nightValueKwh,
    note = note
)

fun MeterReadingDto.toDomain() = MeterReading(
    id = id,
    dateTimestamp = dateTimestamp,
    dayValueKwh = dayValueKwh,
    nightValueKwh = nightValueKwh,
    note = note
)
