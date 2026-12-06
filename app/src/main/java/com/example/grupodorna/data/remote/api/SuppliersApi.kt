package com.example.grupodorna.data.remote.api

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.*

// docs/api/openapi_dorna_api5.json 0.20.5-candidato: ficha y relaciones de proveedor de solo lectura.
interface SuppliersApi {
    @GET("empresas/{empresa}/proveedores")
    suspend fun list(@Path("empresa") company: Long, @Query("page") page: Int,
        @Query("size") size: Int, @Query("sort") sort: String, @Query("q") query: String?): Response<DirectoryPageDto<SupplierDto>>
    @GET("empresas/{empresa}/proveedores/{id}")
    suspend fun detail(@Path("empresa") company: Long, @Path("id") supplier: Long): Response<SupplierDetailDto>
    @GET("empresas/{empresa}/proveedores/{id}/contactos")
    suspend fun contacts(@Path("empresa") company: Long, @Path("id") supplier: Long,
        @Query("page") page: Int, @Query("size") size: Int, @Query("sort") sort: String): Response<DirectoryPageDto<ClientContactDto>>
    @GET("empresas/{empresa}/proveedores/{id}/direcciones")
    suspend fun addresses(@Path("empresa") company: Long, @Path("id") supplier: Long,
        @Query("page") page: Int, @Query("size") size: Int, @Query("sort") sort: String): Response<DirectoryPageDto<ClientAddressDto>>
}
@Serializable data class SupplierDto(val id: Long, val codigo: String, val nombre: String?, val tipo: String, val activo: Boolean)
@Serializable data class SupplierDetailDto(val id: Long, val codigo: String, val nombre: String?, val tipo: String,
    val activo: Boolean, val nifCif: String? = null, val telefono: String? = null, val movil: String? = null,
    val email: String? = null, val observaciones: String? = null, val ibanEnmascarado: String? = null)
