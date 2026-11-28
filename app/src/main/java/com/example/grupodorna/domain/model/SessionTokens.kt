package com.example.grupodorna.domain.model

class SessionTokens(val accessToken: String, val refreshToken: String) {
    init {
        require(accessToken.isNotBlank() && refreshToken.isNotBlank()) { "Session tokens must not be blank" }
    }

    override fun toString(): String = "SessionTokens([REDACTED])"
}
