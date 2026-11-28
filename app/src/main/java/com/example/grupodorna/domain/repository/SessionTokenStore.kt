package com.example.grupodorna.domain.repository

import com.example.grupodorna.domain.model.SessionTokens

class SecureSessionStorageException : Exception("Secure session storage unavailable")

interface SessionTokenStore {
    suspend fun read(): SessionTokens?
    suspend fun write(tokens: SessionTokens)
    suspend fun clear()
}
