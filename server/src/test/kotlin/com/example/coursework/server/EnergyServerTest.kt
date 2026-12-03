package com.example.coursework.server

import com.example.coursework.server.model.ApplianceDto
import com.example.coursework.server.model.ConsumptionLogDto
import com.example.coursework.server.model.HealthResponseDto
import com.example.coursework.server.model.MeterReadingDto
import com.example.coursework.server.model.ServerAnalyticsDto
import com.example.coursework.server.model.SyncPayloadDto
import com.example.coursework.server.model.SyncResponseDto
import com.google.gson.Gson
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EnergyServerTest {

    private val gson = Gson()

    private fun withTempDb(block: (String) -> Unit) {
        val dbFile = File.createTempFile("energy_server_test_", ".db")
        try {
            block("jdbc:sqlite:${dbFile.absolutePath}")
        } finally {
            dbFile.delete()
        }
    }

    private fun samplePayload(deviceId: String = "test-device-01") = SyncPayloadDto(
        deviceId = deviceId,
        appliances = listOf(
            ApplianceDto(1L, "Бойлер 80 л", "BATHROOM", 1800, 15, 2.5, 1700000000L),
            ApplianceDto(2L, "Холодильник", "KITCHEN", 150, 0, 8.0, 1700000000L)
        ),
        logs = listOf(
            ConsumptionLogDto(10L, 1L, "Бойлер 80 л", "BATHROOM", 1700000100L, 2.5, 3.0, 1.5, 4.5, 16.2, "SCHEDULE"),
            ConsumptionLogDto(11L, 2L, "Холодильник", "KITCHEN", 1700000200L, 8.0, 0.8, 0.4, 1.2, 4.32, "SCHEDULE")
        ),
        meterReadings = listOf(
            MeterReadingDto(1L, 1700000300L, 4286.4, 1612.8, "Контрольний знімок")
        )
    )

    @Test
    fun healthEndpoint_returnsOkAndZeroDevicesInitially() = withTempDb { jdbcUrl ->
        testApplication {
            application { configureEnergyServer(jdbcUrl) }
            val response = client.get("/api/health")
            assertEquals(HttpStatusCode.OK, response.status)
            val body = gson.fromJson(response.bodyAsText(), HealthResponseDto::class.java)
            assertEquals("OK", body.status)
            assertEquals("SQLite", body.database)
            assertEquals(0, body.devicesCount)
        }
    }

    @Test
    fun syncUploadAndDownload_persistsAndRestoresFullSnapshot() = withTempDb { jdbcUrl ->
        testApplication {
            application { configureEnergyServer(jdbcUrl) }
            val payload = samplePayload()

            val uploadRes = client.post("/api/sync") {
                contentType(ContentType.Application.Json)
                setBody(gson.toJson(payload))
            }
            assertEquals(HttpStatusCode.OK, uploadRes.status)
            val syncResp = gson.fromJson(uploadRes.bodyAsText(), SyncResponseDto::class.java)
            assertEquals("SYNCED", syncResp.status)
            assertEquals(2, syncResp.syncedAppliances)
            assertEquals(2, syncResp.syncedLogs)
            assertEquals(1, syncResp.syncedReadings)

            val downloadRes = client.get("/api/sync/${payload.deviceId}")
            assertEquals(HttpStatusCode.OK, downloadRes.status)
            val restored = gson.fromJson(downloadRes.bodyAsText(), SyncPayloadDto::class.java)
            assertEquals(payload.deviceId, restored.deviceId)
            assertEquals(2, restored.appliances.size)
            assertEquals(2, restored.logs.size)
            assertEquals(1, restored.meterReadings.size)
        }
    }

    @Test
    fun syncUpload_withBlankDeviceId_returnsBadRequest() = withTempDb { jdbcUrl ->
        testApplication {
            application { configureEnergyServer(jdbcUrl) }
            val badPayload = samplePayload(deviceId = "   ")
            val response = client.post("/api/sync") {
                contentType(ContentType.Application.Json)
                setBody(gson.toJson(badPayload))
            }
            assertEquals(HttpStatusCode.BadRequest, response.status)
            assertTrue(response.bodyAsText().contains("device_id"))
        }
    }

    @Test
    fun analyticsEndpoint_aggregatesKwhCostAndTopRoom() = withTempDb { jdbcUrl ->
        testApplication {
            application { configureEnergyServer(jdbcUrl) }
            val payload = samplePayload()
            client.post("/api/sync") {
                contentType(ContentType.Application.Json)
                setBody(gson.toJson(payload))
            }

            val analyticsRes = client.get("/api/analytics/${payload.deviceId}")
            assertEquals(HttpStatusCode.OK, analyticsRes.status)
            val analytics = gson.fromJson(analyticsRes.bodyAsText(), ServerAnalyticsDto::class.java)
            assertEquals(2, analytics.appliancesCount)
            assertEquals(2, analytics.logsCount)
            assertEquals(5.7, analytics.totalKwh, 0.001)
            assertEquals(20.52, analytics.totalCostUah, 0.01)
            assertEquals("BATHROOM", analytics.topRoom)
        }
    }

    @Test
    fun resyncDevice_replacesPreviousSnapshotWithoutDuplicates() = withTempDb { jdbcUrl ->
        testApplication {
            application { configureEnergyServer(jdbcUrl) }
            val initial = samplePayload()
            client.post("/api/sync") {
                contentType(ContentType.Application.Json)
                setBody(gson.toJson(initial))
            }

            val updated = initial.copy(
                appliances = listOf(initial.appliances.first()),
                logs = listOf(initial.logs.first())
            )
            client.post("/api/sync") {
                contentType(ContentType.Application.Json)
                setBody(gson.toJson(updated))
            }

            val health = gson.fromJson(client.get("/api/health").bodyAsText(), HealthResponseDto::class.java)
            assertEquals(1, health.devicesCount)

            val restored = gson.fromJson(client.get("/api/sync/${initial.deviceId}").bodyAsText(), SyncPayloadDto::class.java)
            assertEquals(1, restored.appliances.size)
            assertEquals(1, restored.logs.size)
        }
    }
}
