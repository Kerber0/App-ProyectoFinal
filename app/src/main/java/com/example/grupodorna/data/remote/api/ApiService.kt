package com.example.grupodorna.data.remote.api

import com.example.grupodorna.core.network.ApiNotConfiguredException
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.core.network.apiCall
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

// Creates concrete Retrofit contracts only when requested; no Dorna endpoints are assumed.
class ApiService(client: OkHttpClient, json: Json, baseUrl: String, allowLocalHttp: Boolean = false) {
    private val configuredUrl = baseUrl.toHttpUrlOrNull()?.takeIf { url ->
        (url.isHttps || (allowLocalHttp && url.host in setOf("10.0.2.2", "localhost", "127.0.0.1"))) &&
            url.username.isEmpty() && url.password.isEmpty() && url.query == null &&
            url.fragment == null && url.encodedPath.endsWith("/")
    }
    val isConfigured: Boolean get() = configuredUrl != null

    fun accepts(url: HttpUrl): Boolean = configuredUrl?.let {
        url.scheme == it.scheme && url.host == it.host && url.port == it.port &&
            url.encodedPath.startsWith(it.encodedPath)
    } == true

    private val retrofit by lazy {
        val url = configuredUrl ?: throw ApiNotConfiguredException()
        Retrofit.Builder()
            .baseUrl(url)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    suspend fun <S : Any, T : Any> execute(
        contract: Class<S>,
        request: suspend S.() -> Response<T>
    ): ApiResult<T> = apiCall { request(retrofit.create(contract)) }
}
