package com.example

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.*
import io.ktor.server.plugins.requestvalidation.*

fun Application.configureRequestValidation() {
    install(RequestValidation) {
        validate<Product> { body ->
            if( body.name.isBlank() ) ValidationResult.Invalid(HttpStatusCode.BadRequest.description)
            else if( body.name.startsWith("pp") ) ValidationResult.Invalid("pillle")
            else ValidationResult.Valid
        }
    }
}