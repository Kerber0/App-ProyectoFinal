package com.example.grupodorna.ui.clients

import com.example.grupodorna.core.error.NetworkError

enum class ClientsRefreshPhase { IDLE, RUNNING, ONLINE, STALE, COPY, FAILED, WAITING, CANCELLED, EXPIRED }
data class ClientsRefreshState(val phase: ClientsRefreshPhase = ClientsRefreshPhase.IDLE,
    val completedAtUtcMillis: Long? = null, val error: NetworkError.Kind? = null, val retryAfterSeconds: Long = 0)

/** Local age notice, not a server freshness guarantee or an authorization lease. */
internal const val CLIENTS_QUERY_AGE_MILLIS=15*60*1000L
