package com.example.grupodorna.data.remote.api

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.*

// Read-only contracts from the local OpenAPI 0.20.5-candidato.
interface QuotesApi {
    @GET("empresas/{empresa}/presupuestos")
    suspend fun list(@Path("empresa") company: Long, @Query("page") page: Int, @Query("size") size: Int,
        @Query("sort") sort: String, @Query("q") query: String?, @Query("estado") state: String?,
        @Query("cliente") client: Long?, @Query("obra") work: Long?): Response<DirectoryPageDto<QuoteSummaryDto>>
    @GET("empresas/{empresa}/presupuestos/{id}")
    suspend fun detail(@Path("empresa") company: Long, @Path("id") id: Long): Response<QuoteDetailDto>
    @GET("empresas/{empresa}/presupuestos/{id}/lineas")
    suspend fun lines(@Path("empresa") company: Long, @Path("id") id: Long, @Query("page") page: Int,
        @Query("size") size: Int, @Query("sort") sort: String): Response<DirectoryPageDto<QuoteLineDto>>
}
@Serializable data class QuoteSummaryDto(val id: Long, val numero: String, val fecha: String,
    val estado: String, val clienteId: Long, val obraId: Long?, val total: String)
@Serializable data class QuoteDetailDto(val id: Long, val numero: String, val fecha: String,
    val estado: String, val clienteId: Long, val obraId: Long?, val total: String,
    val validez: String?, val subtotal: String, val descuento: String, val impuestos: String, val formatoLineas: String)
@Serializable data class QuoteLineDto(val id: Long, val presupuestoId: Long, val descripcion: String,
    val cantidad: String, val precio: String, val descuento: String, val iva: String, val importe: String)
