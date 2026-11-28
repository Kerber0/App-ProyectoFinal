package com.example.grupodorna.core.ui

import androidx.annotation.StringRes
import com.example.grupodorna.R
import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.error.NetworkError.Kind

@StringRes
fun NetworkError.messageRes(): Int = when (kind) {
    Kind.NOT_CONFIGURED -> R.string.network_not_configured
    Kind.CONNECTION -> R.string.network_connection
    Kind.TIMEOUT -> R.string.network_timeout
    Kind.TLS -> R.string.network_tls
    Kind.UNAUTHORIZED -> R.string.network_authorization_required
    Kind.FORBIDDEN -> R.string.network_forbidden
    Kind.NOT_FOUND -> R.string.network_not_found
    Kind.RATE_LIMITED -> R.string.network_rate_limited
    Kind.SERVER -> R.string.network_server
    Kind.INVALID_RESPONSE -> R.string.network_invalid_response
    Kind.HTTP, Kind.UNEXPECTED -> R.string.network_unexpected
}
