package com.example.coursework.server.repository

import com.example.coursework.server.db.ServerDatabase
import com.example.coursework.server.model.ApplianceDto
import com.example.coursework.server.model.ConsumptionLogDto
import com.example.coursework.server.model.MeterReadingDto
import com.example.coursework.server.model.ServerAnalyticsDto
import com.example.coursework.server.model.SyncPayloadDto

/**
 * Шар доступу до серверної БД SQLite: транзакційне збереження синхронізації,
 * вибірка приладів, записів споживання, показників лічильника та агрегованої аналітики.
 */
class ServerRepository(private val database: ServerDatabase) {

    fun countDevices(): Int {
        database.getConnection().use { conn ->
            conn.createStatement().use { st ->
                st.executeQuery("SELECT COUNT(*) FROM devices").use { rs ->
                    return if (rs.next()) rs.getInt(1) else 0
                }
            }
        }
    }

    fun saveSyncPayload(payload: SyncPayloadDto, serverTimestamp: Long) {
        database.getConnection().use { conn ->
            conn.autoCommit = false
            try {
                // Upsert device record
                conn.prepareStatement(
                    "INSERT INTO devices(device_id, last_sync_at) VALUES(?, ?) " +
                        "ON CONFLICT(device_id) DO UPDATE SET last_sync_at = excluded.last_sync_at"
                ).use { ps ->
                    ps.setString(1, payload.deviceId)
                    ps.setLong(2, serverTimestamp)
                    ps.executeUpdate()
                }

                // Replace synced snapshot for this device transactionally
                for (table in listOf("consumption_logs", "appliances", "meter_readings")) {
                    conn.prepareStatement("DELETE FROM $table WHERE device_id = ?").use { ps ->
                        ps.setString(1, payload.deviceId)
                        ps.executeUpdate()
                    }
                }

                conn.prepareStatement(
                    """
                    INSERT INTO appliances(device_id, id, name, room, power_watts, standby_watts, daily_schedule_hours, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent()
                ).use { ps ->
                    for (app in payload.appliances) {
                        ps.setString(1, payload.deviceId)
                        ps.setLong(2, app.id)
                        ps.setString(3, app.name)
                        ps.setString(4, app.room)
                        ps.setInt(5, app.powerWatts)
                        ps.setInt(6, app.standbyWatts)
                        ps.setDouble(7, app.dailyScheduleHours)
                        ps.setLong(8, app.updatedAt)
                        ps.addBatch()
                    }
                    ps.executeBatch()
                }

                conn.prepareStatement(
                    """
                    INSERT INTO consumption_logs(
                        device_id, id, appliance_id, appliance_name, room,
                        date_timestamp, duration_hours, day_kwh, night_kwh, total_kwh, cost_uah, source_type
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent()
                ).use { ps ->
                    for (log in payload.logs) {
                        ps.setString(1, payload.deviceId)
                        ps.setLong(2, log.id)
                        ps.setLong(3, log.applianceId)
                        ps.setString(4, log.applianceName)
                        ps.setString(5, log.room)
                        ps.setLong(6, log.dateTimestamp)
                        ps.setDouble(7, log.durationHours)
                        ps.setDouble(8, log.dayKwh)
                        ps.setDouble(9, log.nightKwh)
                        ps.setDouble(10, log.totalKwh)
                        ps.setDouble(11, log.costUah)
                        ps.setString(12, log.sourceType)
                        ps.addBatch()
                    }
                    ps.executeBatch()
                }

                conn.prepareStatement(
                    """
                    INSERT INTO meter_readings(device_id, id, date_timestamp, day_value_kwh, night_value_kwh, note)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """.trimIndent()
                ).use { ps ->
                    for (r in payload.meterReadings) {
                        ps.setString(1, payload.deviceId)
                        ps.setLong(2, r.id)
                        ps.setLong(3, r.dateTimestamp)
                        ps.setDouble(4, r.dayValueKwh)
                        ps.setDouble(5, r.nightValueKwh)
                        ps.setString(6, r.note)
                        ps.addBatch()
                    }
                    ps.executeBatch()
                }

                conn.commit()
            } catch (e: Exception) {
                conn.rollback()
                throw e
            }
        }
    }

    fun getAppliances(deviceId: String): List<ApplianceDto> {
        val result = mutableListOf<ApplianceDto>()
        database.getConnection().use { conn ->
            conn.prepareStatement("SELECT * FROM appliances WHERE device_id = ? ORDER BY id ASC").use { ps ->
                ps.setString(1, deviceId)
                ps.executeQuery().use { rs ->
                    while (rs.next()) {
                        result += ApplianceDto(
                            id = rs.getLong("id"),
                            name = rs.getString("name"),
                            room = rs.getString("room"),
                            powerWatts = rs.getInt("power_watts"),
                            standbyWatts = rs.getInt("standby_watts"),
                            dailyScheduleHours = rs.getDouble("daily_schedule_hours"),
                            updatedAt = rs.getLong("updated_at")
                        )
                    }
                }
            }
        }
        return result
    }

    fun getLogs(deviceId: String): List<ConsumptionLogDto> {
        val result = mutableListOf<ConsumptionLogDto>()
        database.getConnection().use { conn ->
            conn.prepareStatement("SELECT * FROM consumption_logs WHERE device_id = ? ORDER BY date_timestamp DESC").use { ps ->
                ps.setString(1, deviceId)
                ps.executeQuery().use { rs ->
                    while (rs.next()) {
                        result += ConsumptionLogDto(
                            id = rs.getLong("id"),
                            applianceId = rs.getLong("appliance_id"),
                            applianceName = rs.getString("appliance_name"),
                            room = rs.getString("room"),
                            dateTimestamp = rs.getLong("date_timestamp"),
                            durationHours = rs.getDouble("duration_hours"),
                            dayKwh = rs.getDouble("day_kwh"),
                            nightKwh = rs.getDouble("night_kwh"),
                            totalKwh = rs.getDouble("total_kwh"),
                            costUah = rs.getDouble("cost_uah"),
                            sourceType = rs.getString("source_type")
                        )
                    }
                }
            }
        }
        return result
    }

    fun getMeterReadings(deviceId: String): List<MeterReadingDto> {
        val result = mutableListOf<MeterReadingDto>()
        database.getConnection().use { conn ->
            conn.prepareStatement("SELECT * FROM meter_readings WHERE device_id = ? ORDER BY date_timestamp DESC").use { ps ->
                ps.setString(1, deviceId)
                ps.executeQuery().use { rs ->
                    while (rs.next()) {
                        result += MeterReadingDto(
                            id = rs.getLong("id"),
                            dateTimestamp = rs.getLong("date_timestamp"),
                            dayValueKwh = rs.getDouble("day_value_kwh"),
                            nightValueKwh = rs.getDouble("night_value_kwh"),
                            note = rs.getString("note")
                        )
                    }
                }
            }
        }
        return result
    }

    fun loadSyncPayload(deviceId: String): SyncPayloadDto = SyncPayloadDto(
        deviceId = deviceId,
        appliances = getAppliances(deviceId),
        logs = getLogs(deviceId),
        meterReadings = getMeterReadings(deviceId)
    )

    fun getAnalytics(deviceId: String): ServerAnalyticsDto {
        database.getConnection().use { conn ->
            var appCount = 0
            conn.prepareStatement("SELECT COUNT(*) FROM appliances WHERE device_id = ?").use { ps ->
                ps.setString(1, deviceId)
                ps.executeQuery().use { rs -> if (rs.next()) appCount = rs.getInt(1) }
            }

            var logsCount = 0
            var totalKwh = 0.0
            var totalCost = 0.0
            conn.prepareStatement(
                "SELECT COUNT(*), COALESCE(SUM(total_kwh), 0.0), COALESCE(SUM(cost_uah), 0.0) " +
                    "FROM consumption_logs WHERE device_id = ?"
            ).use { ps ->
                ps.setString(1, deviceId)
                ps.executeQuery().use { rs ->
                    if (rs.next()) {
                        logsCount = rs.getInt(1)
                        totalKwh = rs.getDouble(2)
                        totalCost = rs.getDouble(3)
                    }
                }
            }

            var topRoom: String? = null
            conn.prepareStatement(
                "SELECT room FROM consumption_logs WHERE device_id = ? GROUP BY room ORDER BY SUM(total_kwh) DESC LIMIT 1"
            ).use { ps ->
                ps.setString(1, deviceId)
                ps.executeQuery().use { rs -> if (rs.next()) topRoom = rs.getString(1) }
            }

            return ServerAnalyticsDto(
                deviceId = deviceId,
                appliancesCount = appCount,
                logsCount = logsCount,
                totalKwh = totalKwh,
                totalCostUah = totalCost,
                topRoom = topRoom
            )
        }
    }
}
