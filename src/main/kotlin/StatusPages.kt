package com.example

import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.requestvalidation.RequestValidationException
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.plugins.statuspages.statusFile
import io.ktor.server.response.respond
import io.ktor.server.response.respondText

fun Application.configureStatusPages() {
    install(StatusPages) {
        status(HttpStatusCode.TooManyRequests) { call, code ->
            val retryAfter = call.response.headers["Retry-After"]
            call.respondText( text =  "slow down bitch $retryAfter seconds ", status = code)
        }
        exception <RequestValidationException>{ call, cause ->
            call.respond(HttpStatusCode.BadRequest, mapOf("errors" to cause.reasons))
        }
        exception<Throwable>{ call, cause ->
           call.respondText("500 : ${cause.message}", status = HttpStatusCode.InternalServerError)
       }
//        status(HttpStatusCode.Unauthorized){call , cause ->
//            call.respondText("you are Unauthorized", status = HttpStatusCode.Unauthorized)
//
//        }
        status(HttpStatusCode.BadRequest){call , cause ->
            call.respondText("Baddie Baddie", status = HttpStatusCode.Unauthorized)

        }
//        statusFile(
//            HttpStatusCode.BadRequest ,
//            HttpStatusCode.Unauthorized,
//            filePattern = "error#.html"
//        )
    }
}