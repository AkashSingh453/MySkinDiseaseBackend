package com.example

import com.example.Auths.JWTConfig
import com.example.Auths.jwtAuthentication
import com.example.data.DatabaseFactory
import com.example.data.UserDataSource
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.*
import kotlinx.serialization.json.Json

fun main(args: Array<String>) {
    io.ktor.server.netty.EngineMain.main(args)
}

fun Application.module() {

    val httpClient = HttpClient(CIO){
        install(ContentNegotiation) {
            json(Json{
                ignoreUnknownKeys = true
            })
        }
    }

    val jwt = environment.config.config("ktor.jwt")
    val realm = jwt.property("realm").getString()
    val issuer = jwt.property("issuer").getString()
    val audience = jwt.property("audience").getString()
    val expiry = jwt.property("expiry").getString().toLong()
    val secret = jwt.property("secret").getString()
    val config = JWTConfig(
        realm = realm,
        issuer = issuer,
        audience = audience,
        expiry = expiry,
        secret = secret
    )

    val databaseFactory = DatabaseFactory()
    UserDataSource(databaseFactory.database)

    databaseFactory.database

    configureMonitoring()
    configureStatusPages()
    configureRateLimit()
    configureResouces()
    configureRequestValidation()
  //  configureBasicAuthentication()
    // configureDigestAuthentication()
 //   configureBearerAuthentication()
    configureSessions()
   // configureSessionAuthentication()
    jwtAuthentication(config , httpClient)
    configureSSE()
    configureWebSockets()
    configureRouting(config , httpClient)
    configureSerialization()
    PartialContent()
    AutoHeadResponse()
}
