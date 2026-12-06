package com.example.grupodorna.data.remote.api

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.*

interface AbsencesApi {
    @GET("empresas/{empresa}/mi-trabajo/empleado")
    suspend fun ownEmployee(@Path("empresa") company: Long): Response<OwnEmployeeDto>
    @GET("empresas/{empresa}/mi-trabajo/ausencias")
    suspend fun own(@Path("empresa") company: Long, @Query("page") page: Int,
        @Query("size") size: Int, @Query("desde") from: String,
        @Query("hasta") until: String): Response<DirectoryPageDto<OwnAbsenceDto>>
}
@Serializable data class OwnEmployeeDto(val id: Long, val codigo: String, val nombre: String?)
@Serializable data class OwnAbsenceDto(val id: Long, val operarioId: Long, val desde: String,
    val hasta: String, val tipo: String, val cancelada: Boolean)
