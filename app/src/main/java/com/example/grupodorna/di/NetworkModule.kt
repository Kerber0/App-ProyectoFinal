package com.example.grupodorna.di

import com.example.grupodorna.BuildConfig
import com.example.grupodorna.data.remote.api.ApiService
import com.example.grupodorna.data.remote.interceptor.AcceptJsonInterceptor
import com.example.grupodorna.data.remote.interceptor.SessionInterceptor
import com.example.grupodorna.data.repository.RemoteAuthRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import javax.inject.Named
import kotlinx.serialization.json.Json
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Dispatcher

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideJson(): Json = Json { ignoreUnknownKeys = true }

    @Provides
    @Singleton
    @Named("authHttp")
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .connectionPool(ConnectionPool(5, 15, TimeUnit.SECONDS))
        .retryOnConnectionFailure(false)
        .followRedirects(false)
        .followSslRedirects(false)
        .addInterceptor(AcceptJsonInterceptor())
        .apply { NetworkLogging.install(this) }
        .build()

    @Provides
    @Singleton
    @Named("authApi")
    fun provideAuthApiService(@Named("authHttp") client: OkHttpClient, json: Json): ApiService =
        ApiService(client, json, BuildConfig.API_BASE_URL, BuildConfig.DEBUG)

    @Provides
    @Singleton
    fun provideProtectedClient(@Named("authHttp") client: OkHttpClient, auth: RemoteAuthRepository): OkHttpClient =
        client.newBuilder().dispatcher(Dispatcher()).addInterceptor(SessionInterceptor(auth)).build()

    @Provides
    @Singleton
    fun provideApiService(client: OkHttpClient, json: Json): ApiService =
        ApiService(client, json, BuildConfig.API_BASE_URL, BuildConfig.DEBUG)
}
