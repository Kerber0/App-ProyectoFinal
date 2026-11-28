package com.example.grupodorna.data.repository

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.data.remote.api.*
import com.example.grupodorna.data.session.SessionManager
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.AuthRepository
import com.example.grupodorna.domain.repository.SecureSessionStorageException
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import retrofit2.Response
import java.util.concurrent.atomic.AtomicLong

@Singleton
class RemoteAuthRepository @Inject constructor(
    @Named("authApi") private val api: ApiService,
    private val sessions: SessionManager
) : AuthRepository {
    // Network operations serialize separately from commits: logout can invalidate a pending login/refresh.
    private val operations = Mutex()
    private val commits = Mutex()
    private var generation = 0L
    private var revision = 0L
    private var active: Lease? = null
    private var revokedGeneration: Long? = null
    private var restored = false
    private val retryAfterMillis = AtomicLong(0)
    private val failure = MutableStateFlow<AuthFailure?>(null)
    override val sessionFailure = failure.asStateFlow()
    override val isLoginAvailable get() = api.isConfigured

    class Lease internal constructor(
        internal val generation: Long,
        internal val revision: Long,
        internal val tokens: SessionTokens,
        internal val expiresAtNanos: Long
    ) {
        val bearer get() = "Bearer ${tokens.accessToken}"
        override fun toString() = "SessionLease([REDACTED])"
    }

    fun accepts(url: HttpUrl) = api.accepts(url)

    override suspend fun login(credentials: LoginCredentials): AuthResult = operations.withLock {
        if (!isLoginAvailable) return@withLock AuthResult.Failure(AuthFailure.INTEGRATION_PENDING)
        if (credentials.username.isBlank() || credentials.username.length > 50 ||
            credentials.password.isEmpty() || credentials.password.length > 200) {
            return@withLock AuthResult.Failure(AuthFailure.INVALID_INPUT)
        }
        val expected = commits.withLock {
            clearLocked(null)
            restored = true
            generation
        }
        if (failure.value == AuthFailure.SECURE_STORAGE) return@withLock AuthResult.Failure(AuthFailure.SECURE_STORAGE)
        try {
            val result = request { login(LoginDto(credentials.username, credentials.password)) }
            when (result) {
                is ApiResult.Success -> {
                    val dto = result.data
                    if (!valid(dto)) return@withLock AuthResult.Failure(AuthFailure.UNEXPECTED)
                    val expiresAt = expiresAt(dto)
                    val profile = request { me("Bearer ${dto.accessToken}") }
                    if (profile !is ApiResult.Success) return@withLock AuthResult.Failure(reason(profile, true))
                    if (profile.data.usuario.isBlank()) return@withLock AuthResult.Failure(AuthFailure.UNEXPECTED)
                    if (commit(expected, dto, expiresAt)) AuthResult.Authenticated
                    else {
                        revokeCandidate(expected, dto)
                        AuthResult.Failure(AuthFailure.SESSION_EXPIRED)
                    }
                }
                else -> AuthResult.Failure(reason(result, true))
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: SecureSessionStorageException) {
            AuthResult.Failure(AuthFailure.SECURE_STORAGE)
        }
    }

    override suspend fun restore() = operations.withLock {
        val expected = commits.withLock {
            if (restored) return@withLock null
            restored = true
            generation
        } ?: return@withLock
        try {
            val stored = sessions.storedTokensForValidation() ?: return@withLock
            if (!isLoginAvailable) {
                failure.value = AuthFailure.INTEGRATION_PENDING
                return@withLock
            }
            val candidate = Lease(expected, -1, stored, 0)
            var profile = request { me(candidate.bearer) }
            var rotated: TokensDto? = null
            var rotatedExpiry = 0L
            if (isUnauthorized(profile)) {
                val refresh = request { refresh(RefreshDto(stored.refreshToken)) }
                if (refresh is ApiResult.Success && valid(refresh.data)) {
                    rotated = refresh.data
                    rotatedExpiry = expiresAt(refresh.data)
                    profile = request { me("Bearer ${refresh.data.accessToken}") }
                } else {
                    invalidate(expected, reason(refresh))
                    return@withLock
                }
            }
            if (profile is ApiResult.Success && profile.data.usuario.isNotBlank()) {
                // Stored access token has no trusted persisted TTL: validate it now, refresh before next request.
                if (rotated != null) {
                    if (!commit(expected, rotated, rotatedExpiry)) revokeCandidate(expected, rotated)
                }
                else commits.withLock {
                    if (generation == expected) {
                        sessions.activateValidatedSession(stored)
                        active = Lease(expected, ++revision, stored, 0)
                    }
                }
            } else invalidate(expected, reason(profile))
        } catch (cancelled: CancellationException) {
            // A rotating refresh may already have been consumed before cancellation.
            invalidate(expected, AuthFailure.SESSION_EXPIRED)
            throw cancelled
        } catch (_: SecureSessionStorageException) {
            invalidate(expected, AuthFailure.SECURE_STORAGE)
        }
    }

    suspend fun lease(): Lease? = operations.withLock {
        val current = commits.withLock { active } ?: return@withLock null
        if (System.nanoTime() < current.expiresAtNanos) current else rotate(current)
    }

    suspend fun refreshAfterUnauthorized(previous: Lease): Lease? = operations.withLock {
        val current = commits.withLock { active } ?: return@withLock null
        if (current.generation != previous.generation) return@withLock null
        // Another request already rotated this token. Reuse its result instead of refreshing twice.
        if (current.revision != previous.revision) current else rotate(current)
    }

    suspend fun isCurrent(lease: Lease): Boolean = commits.withLock {
        active != null && generation == lease.generation
    }

    suspend fun reject(lease: Lease) {
        commits.withLock {
            if (active?.revision == lease.revision && generation == lease.generation) {
                clearLocked(AuthFailure.SESSION_EXPIRED)
            }
        }
    }

    private suspend fun rotate(previous: Lease): Lease? {
        try {
            val result = request { refresh(RefreshDto(previous.tokens.refreshToken)) }
            if (result is ApiResult.Success && valid(result.data)) {
                try {
                    if (commit(previous.generation, result.data)) return commits.withLock { active }
                    revokeCandidate(previous.generation, result.data)
                } catch (_: SecureSessionStorageException) {
                    invalidate(previous.generation, AuthFailure.SECURE_STORAGE)
                }
            } else {
                // Ambiguous network failure may have consumed a rotating refresh token. Fail closed; never replay it.
                invalidate(previous.generation, reason(result))
            }
            return null
        } catch (cancelled: CancellationException) {
            invalidate(previous.generation, AuthFailure.SESSION_EXPIRED)
            throw cancelled
        }
    }

    override suspend fun logout() {
        val previous = withContext(NonCancellable) {
            commits.withLock {
                val old = active
                restored = true
                clearLocked(null)
                old
            }
        }
        if (previous != null) {
            // Revoke the captured old session only. Never attach tokens from a subsequent login.
            val revoked = operations.withLock {
                if (commits.withLock { revokedGeneration == previous.generation }) return@withLock true
                val result = request { logout(previous.bearer) }
                if (result is ApiResult.NoContent) true
                else if (isUnauthorized(result)) {
                    // An expired access token does not prove the refresh token/session was revoked.
                    val refresh = request { refresh(RefreshDto(previous.tokens.refreshToken)) }
                    refresh is ApiResult.Success && valid(refresh.data) && revokeCandidate(previous.generation, refresh.data)
                } else false
            }
            if (!revoked) {
                commits.withLock {
                    if (active == null && generation == previous.generation + 1) {
                        failure.value = AuthFailure.LOGOUT_NOT_REVOKED
                    }
                }
            }
        }
    }

    private suspend fun revokeCandidate(expected: Long, dto: TokensDto): Boolean {
        val revoked = request { logout("Bearer ${dto.accessToken}") } is ApiResult.NoContent
        if (revoked) commits.withLock { revokedGeneration = expected }
        return revoked
    }

    private fun expiresAt(dto: TokensDto) = System.nanoTime() + dto.expiresIn * 1_000_000_000

    private suspend fun commit(expected: Long, dto: TokensDto, deadline: Long = expiresAt(dto)): Boolean = commits.withLock {
        if (generation != expected) return@withLock false
        val tokens = SessionTokens(dto.accessToken, dto.refreshToken)
        sessions.activateValidatedSession(tokens)
        active = Lease(expected, ++revision, tokens, deadline)
        failure.value = null
        true
    }

    private suspend fun invalidate(expected: Long, reason: AuthFailure) = withContext(NonCancellable) {
        commits.withLock { if (generation == expected) clearLocked(reason) }
    }

    // Called only with commits held. SessionManager signs out even if secure storage fails to clear.
    private suspend fun clearLocked(reason: AuthFailure?) {
        generation++
        active = null
        failure.value = reason
        try { sessions.clearSession() } catch (_: SecureSessionStorageException) {
            failure.value = AuthFailure.SECURE_STORAGE
        }
    }

    private fun valid(dto: TokensDto) = dto.tokenType == "Bearer" && dto.expiresIn in 1..600 &&
        dto.accessToken.isNotBlank() && dto.accessToken.none { it.isWhitespace() || it.code < 32 || it.code > 126 } &&
        dto.refreshToken.isNotBlank() && dto.refreshToken.length <= 128

    private suspend fun <T : Any> request(call: suspend AuthApi.() -> Response<T>): ApiResult<T> {
        val now = System.nanoTime() / 1_000_000
        if (now < retryAfterMillis.get()) return ApiResult.Failure(NetworkError(NetworkError.Kind.RATE_LIMITED, 429))
        val result = api.execute(AuthApi::class.java, call)
        if (result is ApiResult.Failure && result.error.kind == NetworkError.Kind.RATE_LIMITED) {
            val delay = (result.error.retryAfterSeconds ?: 1).coerceAtMost(Int.MAX_VALUE.toLong()) * 1_000
            retryAfterMillis.set(System.nanoTime() / 1_000_000 + delay)
        }
        return result
    }

    private fun isUnauthorized(result: ApiResult<*>) =
        result is ApiResult.Failure && result.error.kind == NetworkError.Kind.UNAUTHORIZED

    private fun reason(result: ApiResult<*>, login: Boolean = false): AuthFailure {
        val kind = (result as? ApiResult.Failure)?.error?.kind
        return when (kind) {
            NetworkError.Kind.UNAUTHORIZED -> if (login) AuthFailure.INVALID_CREDENTIALS else AuthFailure.SESSION_EXPIRED
            NetworkError.Kind.FORBIDDEN -> AuthFailure.FORBIDDEN
            NetworkError.Kind.RATE_LIMITED -> AuthFailure.RATE_LIMITED
            NetworkError.Kind.CONNECTION -> AuthFailure.CONNECTION
            NetworkError.Kind.TIMEOUT -> AuthFailure.TIMEOUT
            NetworkError.Kind.NOT_CONFIGURED -> AuthFailure.INTEGRATION_PENDING
            else -> AuthFailure.UNEXPECTED
        }
    }
}
