package com.example.grupodorna.domain.repository

import kotlinx.coroutines.flow.Flow

/** Network capability only; never proof of ERP reachability, session validity or data freshness. */
// UNVALIDATED still has INTERNET capability; LOCAL_ONLY does not.
enum class ConnectivityStatus { UNKNOWN, UNAVAILABLE, LOCAL_ONLY, UNVALIDATED, VALIDATED }
interface ConnectivityObserver { val status: Flow<ConnectivityStatus> }
