package com.example.grupodorna.data.remote.api

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.*

// docs/api/openapi_dorna_api5.json, 0.20.5-candidato; read-only contracts.
interface ClientsApi {
    @GET("empresas/{empresa}/clientes")
    suspend fun list(@Path("empresa") company: Long, @Query("page") page: Int,
        @Query("size") size: Int, @Query("sort") sort: String, @Query("q") query: String?): Response<ClientsPageDto<ClientSummaryDto>>
    @GET("empresas/{empresa}/clientes/{id}")
    suspend fun detail(@Path("empresa") company: Long, @Path("id") client: Long): Response<ClientDetailDto>
    @GET("empresas/{empresa}/clientes/{id}/contactos")
    suspend fun contacts(@Path("empresa") company: Long, @Path("id") client: Long,
        @Query("page") page: Int, @Query("size") size: Int, @Query("sort") sort: String): Response<ClientsPageDto<ClientContactDto>>
    @GET("empresas/{empresa}/clientes/{id}/direcciones")
    suspend fun addresses(@Path("empresa") company: Long, @Path("id") client: Long,
        @Query("page") page: Int, @Query("size") size: Int, @Query("sort") sort: String): Response<ClientsPageDto<ClientAddressDto>>
}
typealias ClientsPageDto<T> = DirectoryPageDto<T>
@Serializable data class ClientSummaryDto(val id: Long, val codigo: String, val nombre: String?, val activo: Boolean)
@Serializable data class ClientDetailDto(val id: Long, val codigo: String, val nombre: String?,
    val tipoEntidad: String, val nifCif: String?, val telefono: String?, val movil: String?, val email: String?, val activo: Boolean,
    val observaciones: String? = null, val ibanEnmascarado: String? = null)
@Serializable data class ClientContactDto(val id: Long, val nombre: String, val apellidos: String?, val cargo: String?,
    val telefono: String?, val movil: String?, val email: String?, val principal: Boolean,
    val departamento: String? = null, val observaciones: String? = null)
@Serializable data class ClientAddressDto(val id: Long, val direccion: String, val codigoPostal: String?,
    val poblacion: String?, val provincia: String?, val pais: String, val principal: Boolean,
    val tipoDireccion: String? = null, val telefono: String? = null, val observaciones: String? = null)
