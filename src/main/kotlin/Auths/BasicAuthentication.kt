package com.example.Auths

import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.UserHashedTableAuth
import io.ktor.server.auth.basic
import io.ktor.util.getDigestFunction

fun Application.configureBasicAuthentication() {
    val hashedUserTable = CreateHashUserTable()
    install(Authentication) {
        basic("basic-auth") {
            validate { credentials ->
//                val username = credentials.name
//                val password = credentials.password
//
//                if( username == "admin" && password == "password"){
//                    UserIdPrincipal(username)
//                }else{
//                    null
//                }
                hashedUserTable.authenticate(credentials)
            }
        }
    }
}


fun CreateHashUserTable() : UserHashedTableAuth{
     val digestFunction = getDigestFunction("SHA-256"){
         "ktor${it.length}"
     }

    return UserHashedTableAuth(
        digester = digestFunction,
        table = mapOf(
            "admin" to digestFunction("password"),
            "user" to digestFunction("123")
        )
    )
}