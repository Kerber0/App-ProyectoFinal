package com.example.grupodorna.data.remote.api

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.*

interface EmployeesApi {
    @GET("empresas/{empresa}/operarios")
    suspend fun list(@Path("empresa") company: Long, @Query("page") page: Int, @Query("size") size: Int,
        @Query("sort") sort: String, @Query("q") query: String?): Response<DirectoryPageDto<EmployeeDto>>
    @GET("empresas/{empresa}/operarios/{id}")
    suspend fun detail(@Path("empresa") company: Long, @Path("id") id: Long): Response<EmployeeDto>
    @GET("empresas/{empresa}/operarios/{id}/asignaciones")
    suspend fun assignments(@Path("empresa") company: Long, @Path("id") id: Long,
        @Query("page") page: Int, @Query("size") size: Int, @Query("desde") from: String,
        @Query("hasta") until: String): Response<DirectoryPageDto<EmployeeAssignmentDto>>
}
@Serializable data class EmployeeDto(val id: Long, val codigo: String, val nombre: String?,
    val categoria: String?, val fechaAlta: String, val fechaBaja: String?)
@Serializable data class EmployeeAssignmentDto(val id: Long, val operarioId: Long, val obraId: Long,
    val desde: String, val hasta: String?, val cancelada: Boolean)
