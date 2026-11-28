package com.example.grupodorna.data.remote.interceptor

import okhttp3.Interceptor
import okhttp3.Response

class AcceptJsonInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val outgoing = if (request.header("Accept") == null) {
            request.newBuilder().header("Accept", "application/json").build()
        } else request
        return chain.proceed(outgoing)
    }
}
