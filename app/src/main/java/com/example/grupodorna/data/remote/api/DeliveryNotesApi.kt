package com.example.grupodorna.data.remote.api

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.*

// recurso is fixed by the repository to albaranes-cliente or albaranes-proveedor (local OpenAPI).
interface DeliveryNotesApi {
    @GET("empresas/{empresa}/{recurso}")
    suspend fun list(@Path("empresa") company: Long, @Path("recurso") resource: String,
        @Query("page") page: Int, @Query("size") size: Int, @Query("sort") sort: String,
        @Query("q") query: String?, @Query("estado") state: String?, @Query("desde") from: String?,
        @Query("hasta") until: String?, @Query("cliente") client: Long?, @Query("proveedor") supplier: Long?,
        @Query("factura") invoice: Long?): Response<DirectoryPageDto<DeliveryNoteDto>>
    @GET("empresas/{empresa}/{recurso}/{id}")
    suspend fun detail(@Path("empresa") company: Long, @Path("recurso") resource: String,
        @Path("id") id: Long): Response<DeliveryNoteDto>
    @GET("empresas/{empresa}/{recurso}/{id}/lineas")
    suspend fun lines(@Path("empresa") company: Long, @Path("recurso") resource: String,
        @Path("id") id: Long, @Query("page") page: Int, @Query("size") size: Int,
        @Query("sort") sort: String): Response<DirectoryPageDto<DeliveryLineDto>>
}
@Serializable data class DeliveryThirdDto(val id: Long, val codigo: String, val nombre: String?)
@Serializable data class DeliveryNoteDto(val id: Long, val tipo: String, val numero: String, val fecha: String,
    val estado: String, val tercero: DeliveryThirdDto, val subtotal: String, val descuento: String,
    val impuestos: String, val total: String, val facturaId: Long?)
@Serializable data class DeliveryLineDto(val id: Long, val albaranId: Long, val tipo: String,
    val referenciaArticulo: String?, val descripcion: String?, val cantidad: String, val precio: String,
    val descuento: String, val iva: String, val importe: String?)
