package com.example.coursework.server.service

import com.example.coursework.server.model.ApplianceDto
import com.example.coursework.server.model.ConsumptionLogDto
import com.example.coursework.server.model.HealthResponseDto
import com.example.coursework.server.model.ServerAnalyticsDto
import com.example.coursework.server.model.SyncPayloadDto
import com.example.coursework.server.model.SyncResponseDto
import com.example.coursework.server.repository.ServerRepository

/**
 * Сервісний шар серверної архітектури: валідація запитів та координація операцій із БД.
 */
class EnergyServerService(private val repository: ServerRepository) {

    fun getHealth(): HealthResponseDto = HealthResponseDto(
        status = "OK",
        database = "SQLite",
        devicesCount = repository.countDevices()
    )

    fun processSyncUpload(payload: SyncPayloadDto): SyncResponseDto {
        require(payload.deviceId.isNotBlank()) { "device_id не може бути порожнім" }
        val now = System.currentTimeMillis()
        repository.saveSyncPayload(payload, now)
        return SyncResponseDto(
            status = "SYNCED",
            deviceId = payload.deviceId,
            syncedAppliances = payload.appliances.size,
            syncedLogs = payload.logs.size,
            syncedReadings = payload.meterReadings.size,
            serverTimestamp = now
        )
    }

    fun getSyncSnapshot(deviceId: String): SyncPayloadDto {
        require(deviceId.isNotBlank()) { "device_id не може бути порожнім" }
        return repository.loadSyncPayload(deviceId)
    }

    fun getAppliances(deviceId: String): List<ApplianceDto> = repository.getAppliances(deviceId)

    fun getLogs(deviceId: String): List<ConsumptionLogDto> = repository.getLogs(deviceId)

    fun getAnalytics(deviceId: String): ServerAnalyticsDto = repository.getAnalytics(deviceId)
}
