package com.example.grupodorna.domain.repository

import com.example.grupodorna.domain.model.SessionState
import kotlinx.coroutines.flow.Flow

interface SessionStateProvider {
    val sessionState: Flow<SessionState>
}
