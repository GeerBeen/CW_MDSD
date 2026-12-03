package com.example.coursework.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.coursework.domain.model.Appliance
import com.example.coursework.domain.model.ConsumptionLog
import com.example.coursework.domain.model.LogSourceType
import com.example.coursework.domain.model.MeterReading
import com.example.coursework.domain.model.RoomType

@Entity(tableName = "appliances")
data class ApplianceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val room: String,
    @ColumnInfo(name = "power_watts")
    val powerWatts: Int,
    @ColumnInfo(name = "standby_watts")
    val standbyWatts: Int = 0,
    @ColumnInfo(name = "is_active_now")
    val isActiveNow: Boolean = false,
    @ColumnInfo(name = "active_since_timestamp")
    val activeSinceTimestamp: Long? = null,
    @ColumnInfo(name = "daily_schedule_hours")
    val dailyScheduleHours: Double = 0.0,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "consumption_logs",
    foreignKeys = [
        ForeignKey(
            entity = ApplianceEntity::class,
            parentColumns = ["id"],
            childColumns = ["appliance_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["appliance_id"]),
        Index(value = ["date_timestamp"])
    ]
)
data class ConsumptionLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "appliance_id")
    val applianceId: Long,
    @ColumnInfo(name = "appliance_name")
    val applianceName: String,
    val room: String,
    @ColumnInfo(name = "date_timestamp")
    val dateTimestamp: Long,
    @ColumnInfo(name = "duration_hours")
    val durationHours: Double,
    @ColumnInfo(name = "day_kwh")
    val dayKwh: Double,
    @ColumnInfo(name = "night_kwh")
    val nightKwh: Double,
    @ColumnInfo(name = "total_kwh")
    val totalKwh: Double,
    @ColumnInfo(name = "cost_uah")
    val costUah: Double,
    @ColumnInfo(name = "source_type")
    val sourceType: String
)

@Entity(
    tableName = "meter_readings",
    indices = [Index(value = ["date_timestamp"])]
)
data class MeterReadingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "date_timestamp")
    val dateTimestamp: Long,
    @ColumnInfo(name = "day_value_kwh")
    val dayValueKwh: Double,
    @ColumnInfo(name = "night_value_kwh")
    val nightValueKwh: Double,
    val note: String
)

fun ApplianceEntity.toDomain() = Appliance(
    id = id,
    name = name,
    room = runCatching { RoomType.valueOf(room) }.getOrDefault(RoomType.OTHER),
    powerWatts = powerWatts,
    standbyWatts = standbyWatts,
    isActiveNow = isActiveNow,
    activeSinceTimestamp = activeSinceTimestamp,
    dailyScheduleHours = dailyScheduleHours,
    updatedAt = updatedAt
)

fun Appliance.toEntity() = ApplianceEntity(
    id = id,
    name = name,
    room = room.name,
    powerWatts = powerWatts,
    standbyWatts = standbyWatts,
    isActiveNow = isActiveNow,
    activeSinceTimestamp = activeSinceTimestamp,
    dailyScheduleHours = dailyScheduleHours,
    updatedAt = updatedAt
)

fun ConsumptionLogEntity.toDomain() = ConsumptionLog(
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

fun ConsumptionLog.toEntity() = ConsumptionLogEntity(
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

fun MeterReadingEntity.toDomain() = MeterReading(
    id = id,
    dateTimestamp = dateTimestamp,
    dayValueKwh = dayValueKwh,
    nightValueKwh = nightValueKwh,
    note = note
)

fun MeterReading.toEntity() = MeterReadingEntity(
    id = id,
    dateTimestamp = dateTimestamp,
    dayValueKwh = dayValueKwh,
    nightValueKwh = nightValueKwh,
    note = note
)
