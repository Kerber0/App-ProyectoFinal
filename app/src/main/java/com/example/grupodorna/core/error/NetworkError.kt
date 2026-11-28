package com.example.grupodorna.core.error

data class NetworkError(val kind: Kind, val httpStatus: Int? = null, val retryAfterSeconds: Long? = null) {
    enum class Kind {
        NOT_CONFIGURED, CONNECTION, TIMEOUT, TLS,
        UNAUTHORIZED, FORBIDDEN, NOT_FOUND, RATE_LIMITED, SERVER, HTTP,
        INVALID_RESPONSE, UNEXPECTED
    }
}
