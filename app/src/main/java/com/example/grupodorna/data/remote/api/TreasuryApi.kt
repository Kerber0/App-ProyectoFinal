package com.example.grupodorna.data.remote.api

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.*

interface TreasuryApi {
    @GET("empresas/{empresa}/{recurso}")
    suspend fun movements(@Path("empresa") company: Long, @Path("recurso") resource: String,
        @Query("page") page: Int, @Query("size") size: Int, @Query("sort") sort: String,
        @Query("cliente") client: Long?, @Query("proveedor") supplier: Long?, @Query("obra") work: Long?,
        @Query("factura") invoice: Long?, @Query("desde") from: String?, @Query("hasta") until: String?): Response<DirectoryPageDto<TreasuryMovementDto>>
    @GET("empresas/{empresa}/{recurso}")
    suspend fun dues(@Path("empresa") company: Long, @Path("recurso") resource: String,
        @Query("page") page: Int, @Query("size") size: Int, @Query("sort") sort: String,
        @Query("cliente") client: Long?, @Query("proveedor") supplier: Long?, @Query("obra") work: Long?,
        @Query("desde") from: String?, @Query("hasta") until: String?): Response<DirectoryPageDto<TreasuryDueDto>>
    @GET("empresas/{empresa}/{recurso}/{id}")
    suspend fun movement(@Path("empresa") company: Long, @Path("recurso") resource: String,
        @Path("id") id: Long): Response<TreasuryMovementDto>
    @GET("empresas/{empresa}/tesoreria/prevision")
    suspend fun forecast(@Path("empresa") company: Long, @Query("desde") from: String,
        @Query("hasta") until: String, @Query("tipo") type: String, @Query("page") page: Int,
        @Query("size") size: Int): Response<TreasuryForecastDto>
}
@Serializable data class TreasuryMovementDto(val id: Long, val facturaId: Long, val fecha: String,
    val importe: String, val metodoPago: String?)
@Serializable data class TreasuryDueDto(val facturaId: Long, val tipo: String, val numero: String,
    val fechaVencimiento: String, val total: String, val movimientosRegistrados: String,
    val saldoAritmetico: String, val regla: String)
@Serializable data class TreasuryForecastDto(val empresaId: Long? = null, val desde: String? = null,
    val hasta: String? = null, val tipo: String? = null, val totalRegistros: Long? = null,
    val saldoFirmadoTotal: String? = null, val porCobrarFirmado: String? = null,
    val porPagarFirmado: String? = null, val page: Int? = null, val size: Int? = null,
    val items: List<TreasuryForecastItemDto>? = null)
@Serializable data class TreasuryForecastItemDto(val id: Long? = null, val documentoId: Long? = null,
    val facturaId: Long? = null, val terceroId: Long? = null, val tipo: String? = null,
    val posicion: Int? = null, val fecha: String? = null, val importe: String? = null,
    val aplicado: String? = null, val saldoFirmado: String? = null, val estadoTemporal: String? = null)
