package com.example.coursework.server.model

import com.google.gson.annotations.SerializedName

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
    @SerializedName("appliances") val appliances: List<ApplianceDto> = emptyList(),
    @SerializedName("logs") val logs: List<ConsumptionLogDto> = emptyList(),
    @SerializedName("meter_readings") val meterReadings: List<MeterReadingDto> = emptyList()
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

data class ServerAnalyticsDto(
    @SerializedName("device_id") val deviceId: String,
    @SerializedName("appliances_count") val appliancesCount: Int,
    @SerializedName("logs_count") val logsCount: Int,
    @SerializedName("total_kwh") val totalKwh: Double,
    @SerializedName("total_cost_uah") val totalCostUah: Double,
    @SerializedName("top_room") val topRoom: String?
)

data class ErrorResponseDto(
    @SerializedName("error") val error: String
)
