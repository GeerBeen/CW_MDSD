package com.example.coursework.server

import com.example.coursework.server.db.ServerDatabase
import com.example.coursework.server.model.ErrorResponseDto
import com.example.coursework.server.repository.ServerRepository
import com.example.coursework.server.routes.energyRoutes
import com.example.coursework.server.service.EnergyServerService
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.gson.gson
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import io.ktor.server.routing.routing

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
    embeddedServer(Netty, port = port, host = "0.0.0.0") {
        configureEnergyServer()
    }.start(wait = true)
}

fun Application.configureEnergyServer(jdbcUrl: String = "jdbc:sqlite:energy_server.db") {
    val database = ServerDatabase(jdbcUrl)
    val repository = ServerRepository(database)
    val service = EnergyServerService(repository)

    install(CallLogging)
    install(ContentNegotiation) {
        gson {
            setPrettyPrinting()
        }
    }
    install(StatusPages) {
        exception<IllegalArgumentException> { call, cause ->
            call.respond(HttpStatusCode.BadRequest, ErrorResponseDto(cause.message ?: "Некоректні дані"))
        }
        exception<Throwable> { call, cause ->
            call.respond(HttpStatusCode.InternalServerError, ErrorResponseDto(cause.message ?: "Внутрішня помилка сервера"))
        }
    }

    routing {
        energyRoutes(service)
    }
}
