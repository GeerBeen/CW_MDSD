package com.example.coursework.server.routes

import com.example.coursework.server.model.ErrorResponseDto
import com.example.coursework.server.model.SyncPayloadDto
import com.example.coursework.server.service.EnergyServerService
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route

/**
 * Маршрутизація REST API серверної частини додатку.
 */
fun Route.energyRoutes(service: EnergyServerService) {
    route("/api") {
        get("/health") {
            call.respond(HttpStatusCode.OK, service.getHealth())
        }

        post("/sync") {
            val payload = call.receive<SyncPayloadDto>()
            val result = service.processSyncUpload(payload)
            call.respond(HttpStatusCode.OK, result)
        }

        get("/sync/{deviceId}") {
            val deviceId = call.parameters["deviceId"]
                ?: return@get call.respond(HttpStatusCode.BadRequest, ErrorResponseDto("Відсутній deviceId"))
            call.respond(HttpStatusCode.OK, service.getSyncSnapshot(deviceId))
        }

        get("/appliances/{deviceId}") {
            val deviceId = call.parameters["deviceId"]
                ?: return@get call.respond(HttpStatusCode.BadRequest, ErrorResponseDto("Відсутній deviceId"))
            call.respond(HttpStatusCode.OK, service.getAppliances(deviceId))
        }

        get("/logs/{deviceId}") {
            val deviceId = call.parameters["deviceId"]
                ?: return@get call.respond(HttpStatusCode.BadRequest, ErrorResponseDto("Відсутній deviceId"))
            call.respond(HttpStatusCode.OK, service.getLogs(deviceId))
        }

        get("/analytics/{deviceId}") {
            val deviceId = call.parameters["deviceId"]
                ?: return@get call.respond(HttpStatusCode.BadRequest, ErrorResponseDto("Відсутній deviceId"))
            call.respond(HttpStatusCode.OK, service.getAnalytics(deviceId))
        }
    }
}
