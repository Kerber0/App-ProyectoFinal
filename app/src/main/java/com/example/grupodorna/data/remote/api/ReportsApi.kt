package com.example.grupodorna.data.remote.api

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.*

/** Resource names are fixed by the repository's ReportKind mapping, never caller-provided URLs. */
interface ReportsApi {
    @GET("empresas/{empresa}/informes/grupo")
    suspend fun group(@Path("empresa") company: Long, @Query("desde") from: String,
        @Query("hasta") until: String): Response<GroupReportDto>
    @GET("empresas/{empresa}/informes/{recurso}")
    suspend fun billing(@Path("empresa") company: Long, @Path("recurso") resource: String,
        @Query("desde") from: String, @Query("hasta") until: String): Response<ReportDto<BillingValuesDto>>
    @GET("empresas/{empresa}/informes/{recurso}")
    suspend fun movements(@Path("empresa") company: Long, @Path("recurso") resource: String,
        @Query("desde") from: String, @Query("hasta") until: String): Response<ReportDto<MovementValuesDto>>
    @GET("empresas/{empresa}/informes/{recurso}")
    suspend fun balances(@Path("empresa") company: Long, @Path("recurso") resource: String,
        @Query("desde") from: String, @Query("hasta") until: String): Response<ReportDto<BalanceValuesDto>>
    @GET("empresas/{empresa}/informes/{recurso}")
    suspend fun statusCounts(@Path("empresa") company: Long, @Path("recurso") resource: String,
        @Query("desde") from: String, @Query("hasta") until: String): Response<StatusReportDto>
    @GET("empresas/{empresa}/informes/flujo-caja-diario")
    suspend fun dailyCashFlow(@Path("empresa") company: Long, @Query("desde") from: String,
        @Query("hasta") until: String): Response<DailyCashFlowDto>
    @GET("empresas/{empresa}/informes/grupo/flujo-caja-diario")
    suspend fun groupDailyCashFlow(@Path("empresa") company: Long, @Query("desde") from: String,
        @Query("hasta") until: String): Response<DailyCashFlowDto>
}
@Serializable data class StatusItemDto(val id: Long, val estado: String, val color: String, val orden: Int, val cantidad: Long)
@Serializable data class StatusReportDto(val empresaId: Long, val tipo: String, val desde: String,
    val hasta: String, val criterio: String, val total: Long, val estados: List<StatusItemDto>)
@Serializable data class ReportDto<T>(val empresaId: Long, val tipo: String, val desde: String,
    val hasta: String, val criterio: String, val meses: List<ReportMonthDto<T>>, val totales: T)
@Serializable data class ReportMonthDto<T>(val mes: String, val valores: T)
@Serializable data class BillingValuesDto(val facturas: Long, val subtotal: String, val descuento: String,
    val impuestos: String, val total: String)
@Serializable data class MovementValuesDto(val movimientos: Long, val importe: String)
@Serializable data class BalanceValuesDto(val facturas: Long, val totalFacturas: String,
    val movimientosRegistrados: String, val saldoAritmetico: String)
@Serializable data class GroupReportDto(val desde: String, val hasta: String, val criterio: String,
    val empresas: List<GroupCompanyDto>, val totales: EconomicTotalsDto)
@Serializable data class GroupCompanyDto(val empresaId: Long, val empresaNombre: String,
    val valores: EconomicTotalsDto)
@Serializable data class EconomicTotalsDto(val facturacionClientes: BillingValuesDto,
    val facturacionProveedores: BillingValuesDto, val cobrosRegistrados: MovementValuesDto,
    val pagosRegistrados: MovementValuesDto, val pendienteCobro: BalanceValuesDto,
    val pendientePago: BalanceValuesDto, val previsionEntradas: String, val previsionSalidas: String,
    val flujoCajaRegistrado: String, val flujoCajaPrevisto: String)
@Serializable data class DailyCashFlowDayDto(
    val fecha: String,
    val cobrosMovimientos: Long,
    val cobros: String,
    val pagosMovimientos: Long,
    val pagos: String,
    val flujoNeto: String
)
@Serializable data class DailyCashFlowTotalsDto(
    val cobrosMovimientos: Long,
    val cobros: String,
    val pagosMovimientos: Long,
    val pagos: String,
    val flujoNeto: String
)
@Serializable data class DailyCashFlowDto(
    val empresaId: Long,
    val ambito: String,
    val desde: String,
    val hasta: String,
    val criterio: String,
    val dias: List<DailyCashFlowDayDto>,
    val totales: DailyCashFlowTotalsDto
)
