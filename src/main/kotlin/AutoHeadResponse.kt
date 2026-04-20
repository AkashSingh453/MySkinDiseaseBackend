package com.example

import io.ktor.server.application.*
import io.ktor.server.plugins.autohead.*

fun Application.AutoHeadResponse(){
    install(AutoHeadResponse)
}