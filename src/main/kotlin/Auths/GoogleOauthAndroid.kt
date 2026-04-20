package com.example.Auths

import kotlinx.serialization.Serializable

@Serializable
data class GoogleTokenRequest(val idToken: String)

@Serializable
data class OauthResponse(
    val userId: String,
    val email: String,
    val name: String,
    val token: String
)