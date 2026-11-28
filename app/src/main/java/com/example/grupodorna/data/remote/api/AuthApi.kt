package com.example.grupodorna.data.remote.api

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

// Relative to the OpenAPI server /api/v1. No bearer on login or refresh.
interface AuthApi {
    @POST("auth/login") suspend fun login(@Body body: LoginDto): Response<TokensDto>
    @POST("auth/refresh") suspend fun refresh(@Body body: RefreshDto): Response<TokensDto>
    @POST("auth/logout") suspend fun logout(@Header("Authorization") bearer: String): Response<Unit>
    @GET("auth/me") suspend fun me(@Header("Authorization") bearer: String? = null): Response<ProfileDto>
    @GET("auth/me/roles") suspend fun roles(): Response<List<OwnRoleDto>>
}

@Serializable
data class OwnRoleDto(val empresa: Long?, val rol: Long, val nombre: String, val global: Boolean)

@Serializable
class LoginDto(val usuario: String, val password: String) {
    override fun toString() = "LoginDto([REDACTED])"
}

@Serializable
class RefreshDto(val refreshToken: String) {
    override fun toString() = "RefreshDto([REDACTED])"
}

@Serializable
class TokensDto(val accessToken: String, val refreshToken: String, val tokenType: String, val expiresIn: Long) {
    override fun toString() = "TokensDto([REDACTED])"
}

@Serializable
class ProfileDto(val id: Long, val usuario: String) {
    override fun toString() = "ProfileDto([REDACTED])"
}
