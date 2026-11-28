package com.example.grupodorna.domain.model

sealed interface AuthResult {
    data object Authenticated : AuthResult
    data class Failure(val reason: AuthFailure) : AuthResult
}

enum class AuthFailure {
    INTEGRATION_PENDING, INVALID_CREDENTIALS, CONNECTION, TIMEOUT, SECURE_STORAGE, UNEXPECTED,
    FORBIDDEN, SESSION_EXPIRED, RATE_LIMITED, INVALID_INPUT, LOGOUT_NOT_REVOKED
}
