package com.example.Auths

import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.UserIdPrincipal
import io.ktor.server.auth.digest
import java.security.MessageDigest

const val Realm = "Access protected routes"


// username:realm:password

val userTable : Map<String , ByteArray> = mapOf(
    "admin" to getMD5digest("admin:${Realm}:password") ,
    "user" to getMD5digest("user:${Realm}:123")
)

fun getMD5digest(value : String) : ByteArray{
    return MessageDigest
        .getInstance("SHA-256")
        .digest(value.toByteArray())
}

fun Application.configureDigestAuthentication() {
    install(Authentication) {
        digest("digest-auth") {
            realm = Realm
            algorithmName = "SHA-256"
            digestProvider { userName, realm ->
                    userTable[userName]
            }

            validate { credentials ->
                if (credentials.userName.isNotBlank()){
                    UserIdPrincipal(credentials.userName)
                }else {
                    null
                }
            }
        }
    }
}