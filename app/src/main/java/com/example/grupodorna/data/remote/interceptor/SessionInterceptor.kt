package com.example.grupodorna.data.remote.interceptor

import com.example.grupodorna.data.repository.RemoteAuthRepository
import java.io.IOException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Interceptor
import okhttp3.Response

class SessionInterceptor(private val auth: RemoteAuthRepository) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response = runBlocking {
        val request = chain.request()
        if (!auth.accepts(request.url)) throw IOException("Untrusted API origin")
        val lease = auth.lease() ?: throw IOException("Session unavailable")
        var response = chain.proceed(request.newBuilder().header("Authorization", lease.bearer).build())
        if (!auth.isCurrent(lease)) {
            response.close()
            throw IOException("Session changed")
        }
        if (response.code == 401) {
            response.close()
            val refreshed = withTimeoutOrNull(10_000L) { auth.refreshAfterUnauthorized(lease) } ?: throw IOException("Session expired")
            response = chain.proceed(request.newBuilder().header("Authorization", refreshed.bearer).build())
            if (!auth.isCurrent(refreshed)) {
                response.close()
                throw IOException("Session changed")
            }
            if (response.code == 401) auth.reject(refreshed)
        }
        // 403 belongs to the resource's permission handling; it never triggers token refresh.
        response
    }
}
