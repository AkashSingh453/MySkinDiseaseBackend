package com.example

import io.ktor.resources.Resources
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.resources.*

fun Application.configureResouces() {
    install(Resources)
}