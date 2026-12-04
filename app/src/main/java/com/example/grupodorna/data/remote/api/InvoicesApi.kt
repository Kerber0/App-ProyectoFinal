package com.example.grupodorna.data.remote.api

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.*

// Resource is selected exclusively by the repository from the two documented invoice paths.
interface InvoicesApi {
    @GET("empresas/{empresa}/{recurso}")
    suspend fun list(@Path("empresa") company: Long, @Path("recurso") resource: String,
        @Query("page") page: Int, @Query("size") size: Int, @Query("sort") sort: String,
        @Query("q") query: String?, @Query("estado") state: String?, @Query("desde") from: String?,
        @Query("hasta") until: String?, @Query("cliente") client: Long?, @Query("proveedor") supplier: Long?,
        @Query("obra") work: Long?): Response<DirectoryPageDto<InvoiceDto>>
    @GET("empresas/{empresa}/{recurso}/{id}")
    suspend fun detail(@Path("empresa") company: Long, @Path("recurso") resource: String,
        @Path("id") id: Long): Response<InvoiceDto>
    @GET("empresas/{empresa}/{recurso}/{id}/lineas")
    suspend fun lines(@Path("empresa") company: Long, @Path("recurso") resource: String,
        @Path("id") id: Long, @Query("page") page: Int, @Query("size") size: Int,
        @Query("sort") sort: String): Response<DirectoryPageDto<InvoiceLineDto>>
    @GET("empresas/{empresa}/{recurso}/{id}/saldo")
    suspend fun balance(@Path("empresa") company: Long, @Path("recurso") resource: String,
        @Path("id") id: Long): Response<InvoiceBalanceDto>
}
@Serializable data class InvoiceThirdDto(val id: Long, val codigo: String, val nombre: String?)
@Serializable data class InvoiceDto(val id: Long, val empresaId: Long, val tipo: String, val numero: String, val fecha: String,
    val fechaVencimiento: String?, val estadoOriginal: String, val tercero: InvoiceThirdDto,
    val obraId: Long?, val subtotal: String, val descuento: String, val impuestos: String, val total: String)
@Serializable data class InvoiceLineDto(val id: Long, val facturaId: Long, val descripcion: String?,
    val cantidad: String?, val precio: String?, val descuento: String?, val iva: String?, val importe: String?)
@Serializable data class InvoiceBalanceDto(val facturaId: Long, val tipo: String, val total: String,
    val movimientosRegistrados: String, val saldoAritmetico: String, val regla: String)
