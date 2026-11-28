package com.example.grupodorna.data.session

import com.example.grupodorna.domain.model.SessionState
import com.example.grupodorna.domain.model.SessionTokens
import com.example.grupodorna.domain.repository.SecureSessionStorageException
import com.example.grupodorna.domain.repository.SessionStateProvider
import com.example.grupodorna.domain.repository.SessionTokenStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
class SessionManager @Inject constructor(private val tokenStore: SessionTokenStore) : SessionStateProvider {
    private val state = MutableStateFlow(SessionState.SIGNED_OUT)
    override val sessionState = state.asStateFlow()
    private val mutex = Mutex()

    // Returns only a candidate for server validation; never signs in from disk alone.
    suspend fun storedTokensForValidation(): SessionTokens? = mutex.withLock {
        try {
            tokenStore.read()
        } catch (exception: SecureSessionStorageException) {
            state.value = SessionState.SIGNED_OUT
            throw exception
        }
    }

    suspend fun activateValidatedSession(tokens: SessionTokens) = mutex.withLock {
        try {
            tokenStore.write(tokens)
            state.value = SessionState.SIGNED_IN
        } catch (exception: CancellationException) {
            state.value = SessionState.SIGNED_OUT
            withContext(NonCancellable) {
                try { tokenStore.clear() } catch (_: SecureSessionStorageException) { /* Remain signed out. */ }
            }
            throw exception
        } catch (exception: SecureSessionStorageException) {
            state.value = SessionState.SIGNED_OUT
            throw exception
        }
    }

    suspend fun clearSession() = withContext(NonCancellable) {
        mutex.withLock {
            state.value = SessionState.SIGNED_OUT
            tokenStore.clear()
        }
    }
}
