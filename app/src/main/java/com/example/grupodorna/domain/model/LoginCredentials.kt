package com.example.grupodorna.domain.model

class LoginCredentials(val username: String, val password: String) {
    init {
        require(username.isNotBlank() && password.isNotEmpty()) { "Login fields must not be empty" }
    }

    override fun toString(): String = "LoginCredentials([REDACTED])"
}
