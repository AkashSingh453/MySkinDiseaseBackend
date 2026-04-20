package com.example.Auths

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.response.respondText
import java.util.Date

fun Application.jwtAuthentication(config: JWTConfig , httpClient: io.ktor.client.HttpClient) {
    install(Authentication) {
        jwt("jwt-auth") {
            realm = config.realm

            val jwtVerifier = JWT
                .require(Algorithm.HMAC256(config.secret))
                .withIssuer(config.issuer)
                .withAudience(config.audience)
                .build()

            verifier(jwtVerifier)

            validate { credential ->
                val username = credential.payload.getClaim("username").asString()
                if (!username.isNullOrBlank()) {
                    JWTPrincipal(credential.payload)
                }else{
                    null
                }
            }

            challenge { defaultScheme, realm ->
                call.respondText("Token Not Valid" , status = HttpStatusCode.Unauthorized)
            }
        }
        configureOAuthServer(httpClient)
    }
}

fun generateToken(config: JWTConfig , username: String): String {
    return JWT.create()
        .withAudience(config.audience)
        .withIssuer(config.issuer)
        .withClaim("username" , username)
        .withExpiresAt(Date(System.currentTimeMillis() + config.expiry))
        .sign(Algorithm.HMAC256(config.secret))
}

data class JWTConfig(
    val issuer: String,
    val audience: String,
    val realm: String,
    val secret: String,
    val expiry: Long
)