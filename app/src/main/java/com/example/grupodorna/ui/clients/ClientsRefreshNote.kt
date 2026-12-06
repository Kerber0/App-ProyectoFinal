package com.example.grupodorna.ui.clients

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.grupodorna.R
import com.example.grupodorna.core.error.NetworkError
import java.text.DateFormat
import java.util.Date

@Composable
internal fun ClientsRefreshNote(state: ClientsRefreshState) {
    if(state.phase in setOf(ClientsRefreshPhase.ONLINE,ClientsRefreshPhase.STALE)) state.completedAtUtcMillis?.let {
        Text(stringResource(R.string.clients_refresh_date,DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT).format(Date(it))),
            style=MaterialTheme.typography.bodySmall)
    }
    val message=when(state.phase) {
        ClientsRefreshPhase.IDLE,ClientsRefreshPhase.RUNNING,ClientsRefreshPhase.ONLINE -> null
        ClientsRefreshPhase.STALE -> stringResource(R.string.clients_refresh_stale)
        ClientsRefreshPhase.COPY -> stringResource(R.string.clients_refresh_copy)
        ClientsRefreshPhase.CANCELLED -> stringResource(R.string.clients_refresh_cancelled)
        ClientsRefreshPhase.EXPIRED -> stringResource(R.string.clients_refresh_expired)
        ClientsRefreshPhase.WAITING -> stringResource(R.string.clients_refresh_wait,state.retryAfterSeconds)
        ClientsRefreshPhase.FAILED -> stringResource(when(state.error) {
            NetworkError.Kind.CONNECTION -> R.string.clients_refresh_connection_error
            NetworkError.Kind.TIMEOUT -> R.string.clients_refresh_timeout
            NetworkError.Kind.TLS -> R.string.clients_refresh_tls
            NetworkError.Kind.UNAUTHORIZED,NetworkError.Kind.FORBIDDEN,NetworkError.Kind.NOT_FOUND -> R.string.clients_refresh_denied
            NetworkError.Kind.RATE_LIMITED -> R.string.clients_refresh_wait_over
            NetworkError.Kind.NOT_CONFIGURED -> R.string.clients_refresh_not_configured
            NetworkError.Kind.INVALID_RESPONSE -> R.string.clients_refresh_invalid
            else -> R.string.clients_refresh_failed
        })
    }
    if(message!=null) Text(message,style=MaterialTheme.typography.bodySmall)
}
