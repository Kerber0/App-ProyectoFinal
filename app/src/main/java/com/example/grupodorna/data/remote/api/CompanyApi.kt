package com.example.grupodorna.data.remote.api

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

interface CompanyApi {
    @GET("empresas") suspend fun companies(): Response<List<CompanyDto>>
    @GET("empresas/{empresa}/permisos")
    suspend fun permissions(@Path("empresa") company: Long): Response<List<PermissionDto>>
}

@Serializable
data class CompanyDto(val id: Long, val nombre: String)

@Serializable
data class PermissionDto(val permiso: String, val nivel: String)
