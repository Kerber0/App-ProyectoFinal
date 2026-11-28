package com.example.grupodorna.domain.repository

import com.example.grupodorna.domain.model.AuthResult
import com.example.grupodorna.domain.model.LoginCredentials
import com.example.grupodorna.domain.model.AuthFailure
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val isLoginAvailable: Boolean

    // Authenticated requires a server-validated session persisted through SessionManager.
    suspend fun login(credentials: LoginCredentials): AuthResult
    val sessionFailure: StateFlow<AuthFailure?>
    suspend fun restore()
    suspend fun logout()
}
