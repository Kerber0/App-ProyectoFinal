package com.example.grupodorna.data.remote.interceptor

import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.Interceptor
import okhttp3.Response

// Diagnostic implementation is compiled only into debug, never into release.
internal class NetworkDiagnosticsInterceptor(private val log: (String) -> Unit) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val start = System.nanoTime()
        return try {
            chain.proceed(chain.request()).also { response ->
                val elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)
                // Never include URLs, headers, bodies or exception messages.
                log("HTTP ${chain.request().method} ${response.code} ${elapsed}ms")
            }
        } catch (exception: IOException) {
            log("HTTP request failed")
            throw exception
        }
    }
}
