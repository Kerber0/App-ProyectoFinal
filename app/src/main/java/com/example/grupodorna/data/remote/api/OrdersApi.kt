package com.example.grupodorna.data.remote.api

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.*

// Local OpenAPI 0.20.5-candidato: read-only purchase orders, no inferred date filters.
interface OrdersApi {
    @GET("empresas/{empresa}/pedidos-proveedor")
    suspend fun list(@Path("empresa") company: Long, @Query("page") page: Int, @Query("size") size: Int,
        @Query("sort") sort: String, @Query("q") query: String?, @Query("estado") state: String?,
        @Query("proveedor") supplier: Long?): Response<DirectoryPageDto<PurchaseOrderDto>>
    @GET("empresas/{empresa}/pedidos-proveedor/{id}")
    suspend fun detail(@Path("empresa") company: Long, @Path("id") id: Long): Response<PurchaseOrderDto>
    @GET("empresas/{empresa}/pedidos-proveedor/{id}/lineas")
    suspend fun lines(@Path("empresa") company: Long, @Path("id") id: Long, @Query("page") page: Int,
        @Query("size") size: Int, @Query("sort") sort: String): Response<DirectoryPageDto<PurchaseOrderLineDto>>
}
@Serializable data class PurchaseSupplierDto(val id: Long, val codigo: String, val nombre: String?)
@Serializable data class PurchaseOrderDto(val id: Long, val numero: String, val fecha: String, val estado: String,
    val proveedor: PurchaseSupplierDto, val subtotal: String, val descuento: String, val impuestos: String, val total: String)
@Serializable data class PurchaseOrderLineDto(val id: Long, val pedidoId: Long, val referenciaArticulo: String,
    val descripcion: String?, val cantidad: String, val precioCoste: String, val descuento: String, val iva: String, val importe: String)
