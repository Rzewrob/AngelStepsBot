package com.crazy.web

import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.http.content.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.sql.Connection

class SubathonWebServer(private val connection: Connection) {

    private val subathonService = SubathonService(connection)

    fun start(port: Int = 8080) {
        embeddedServer(Netty, port = port) {
            install(ContentNegotiation) {
                json()
            }
            install(CORS) {
                anyHost()
            }
            routing {
                staticResources("/", "static")
                get("/") {
                    call.respondRedirect("/index.html")
                }
                route("/api") {
                    get("/stats") {
                        try {
                            call.respond(subathonService.getStats())
                        } catch (e: Exception) {
                            call.respondText("Error: ${e.message}", status = io.ktor.http.HttpStatusCode.InternalServerError)
                        }
                    }
                }
            }
        }.start(wait = false)
        println("** [INFO]: Subathon Web Server started on port $port")
    }
}
