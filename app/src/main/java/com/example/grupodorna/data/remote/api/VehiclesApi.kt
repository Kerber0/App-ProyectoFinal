package com.example.grupodorna.data.remote.api

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface VehiclesApi {
    @GET("empresas/{empresa}/vehiculos")
    suspend fun companyFleet(
        @Path("empresa") company: Long,
        @Query("page") page: Int,
        @Query("size") size: Int,
        @Query("sort") sort: String,
        @Query("q") query: String?
    ): Response<DirectoryPageDto<VehicleDto>>

    @GET("vehiculos")
    suspend fun groupFleet(
        @Query("page") page: Int,
        @Query("size") size: Int,
        @Query("sort") sort: String,
        @Query("q") query: String?,
        @Query("empresa") companyFilter: Long?
    ): Response<GroupFleetDto>
}

@Serializable
data class VehicleDto(
    val id: Long,
    val matricula: String,
    val marca: String,
    val modelo: String,
    val version: String? = null,
    val combustible: String? = null,
    val color: String? = null,
    val fechaMatriculacion: String? = null,
    val kilometros: Int,
    val fechaItv: String? = null,
    val fechaSeguro: String? = null,
    val numeroPoliza: String? = null,
    val companiaSeguro: String? = null,
    val observaciones: String? = null,
    val activo: Boolean,
    val empresaId: Long,
    val empresaNombre: String? = null
)

@Serializable
data class AuthorizedCompanyDto(
    val id: Long,
    val nombre: String
)

@Serializable
data class GroupFleetDto(
    val items: List<VehicleDto>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Long,
    val sort: String,
    val ambito: String,
    val grupoCompleto: Boolean,
    val empresasAutorizadas: List<AuthorizedCompanyDto>,
    val totalEmpresasGrupo: Int
)
