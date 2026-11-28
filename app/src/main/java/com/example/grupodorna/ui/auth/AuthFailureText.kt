package com.example.grupodorna.ui.auth

import androidx.annotation.StringRes
import com.example.grupodorna.R
import com.example.grupodorna.domain.model.AuthFailure

@StringRes
internal fun AuthFailure.messageRes(): Int = when (this) {
    AuthFailure.INTEGRATION_PENDING -> R.string.login_pending
    AuthFailure.INVALID_CREDENTIALS -> R.string.login_invalid_credentials
    AuthFailure.CONNECTION -> R.string.network_connection
    AuthFailure.TIMEOUT -> R.string.network_timeout
    AuthFailure.SECURE_STORAGE -> R.string.login_secure_storage_error
    AuthFailure.UNEXPECTED -> R.string.network_unexpected
    AuthFailure.FORBIDDEN -> R.string.network_forbidden
    AuthFailure.SESSION_EXPIRED -> R.string.network_unauthorized
    AuthFailure.RATE_LIMITED -> R.string.network_rate_limited
    AuthFailure.INVALID_INPUT -> R.string.login_invalid_input
    AuthFailure.LOGOUT_NOT_REVOKED -> R.string.logout_not_revoked
}
