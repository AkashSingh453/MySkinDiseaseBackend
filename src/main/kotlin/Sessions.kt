package com.example

import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.client.plugins.api.Send.install
import io.ktor.server.sessions.Sessions
import io.ktor.server.sessions.cookie
import kotlinx.serialization.Serializable
import kotlinx.serialization.Serializer

fun Application.configureSessions() {
    install(Sessions){
        cookie<UserSession>("user_session"){
            cookie.path = "/"
            cookie.maxAgeInSeconds = 300

        }
    }
}

@Serializable
data class UserSession(val username: String)