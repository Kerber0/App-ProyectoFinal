package com.example.grupodorna.data.repository

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.data.remote.api.*
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.ReportsRepository
import java.math.BigDecimal
import javax.inject.Inject

class RemoteReportsRepository @Inject constructor(private val api: ApiService) : ReportsRepository {
    private fun invalid() = ApiResult.Failure(NetworkError(NetworkError.Kind.INVALID_RESPONSE))
    private fun decimal(value: String) = value.takeIf { Regex("-?[0-9]+\\.[0-9]{2}").matches(it) }?.let(::BigDecimal)
    private fun BillingValuesDto.model(): ReportValues? { return ReportValues.Billing(facturas,
        decimal(subtotal) ?: return null, decimal(descuento) ?: return null,
        decimal(impuestos) ?: return null, decimal(total) ?: return null) }
    private fun MovementValuesDto.model(): ReportValues? { return ReportValues.Movements(movimientos,decimal(importe) ?: return null) }
    private fun BalanceValuesDto.model(): ReportValues? { return ReportValues.Balances(facturas,
        decimal(totalFacturas) ?: return null, decimal(movimientosRegistrados) ?: return null,
        decimal(saldoAritmetico) ?: return null) }
    private fun EconomicTotalsDto.model(): GroupEconomicTotals? { return GroupEconomicTotals(
        facturacionClientes.model() as? ReportValues.Billing ?: return null,
        facturacionProveedores.model() as? ReportValues.Billing ?: return null,
        cobrosRegistrados.model() as? ReportValues.Movements ?: return null,
        pagosRegistrados.model() as? ReportValues.Movements ?: return null,
        pendienteCobro.model() as? ReportValues.Balances ?: return null,
        pendientePago.model() as? ReportValues.Balances ?: return null,
        decimal(previsionEntradas) ?: return null, decimal(previsionSalidas) ?: return null,
        decimal(flujoCajaRegistrado) ?: return null, decimal(flujoCajaPrevisto) ?: return null) }
    override suspend fun load(selection: ReportSelection): ApiResult<ReportResult> {
        if (!selection.isValid()) return invalid()
        val company=selection.companyId; val from=selection.from; val until=selection.until
        return when(selection.kind) {
            ReportKind.CLIENT_BILLING,ReportKind.SUPPLIER_BILLING -> convert(api.execute(ReportsApi::class.java) {
                billing(company,if(selection.kind==ReportKind.CLIENT_BILLING) "facturacion-cliente" else "facturacion-proveedor",from,until)
            },selection) { it.model() }
            ReportKind.COLLECTIONS,ReportKind.PAYMENTS -> convert(api.execute(ReportsApi::class.java) {
                movements(company,if(selection.kind==ReportKind.COLLECTIONS) "cobros" else "pagos",from,until)
            },selection) { it.model() }
            ReportKind.CLIENT_BALANCES,ReportKind.SUPPLIER_BALANCES -> convert(api.execute(ReportsApi::class.java) {
                balances(company,if(selection.kind==ReportKind.CLIENT_BALANCES) "saldos-cliente" else "saldos-proveedor",from,until)
            },selection) { it.model() }
        }
    }
    override suspend fun loadGroup(selection: GroupReportSelection): ApiResult<GroupReport> {
        if (!selection.isValid()) return invalid()
        return when (val response = api.execute(ReportsApi::class.java) {
            group(selection.requestCompanyId, selection.from, selection.until)
        }) {
            is ApiResult.Failure -> response
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> response.data.let { dto ->
                if (dto.desde != selection.from || dto.hasta != selection.until ||
                    dto.criterio != "AGREGADO_SIN_ELIMINACIONES_INTEREMPRESA" || dto.empresas.size != 4) return invalid()
                val totals = dto.totales.model() ?: return invalid()
                val companies = dto.empresas.map { company -> company.valores.model()?.let {
                    GroupCompanyReport(company.empresaId, company.empresaNombre, it)
                } }
                if (companies.any { it == null }) return invalid()
                GroupReport(selection, dto.criterio, companies.filterNotNull(), totals).let {
                    if (it.matches(selection)) ApiResult.Success(it) else invalid()
                }
            }
        }
    }
    private fun <T> convert(response: ApiResult<ReportDto<T>>, expected: ReportSelection,
        values: (T)->ReportValues?): ApiResult<ReportResult> = when(response) {
        is ApiResult.Failure -> response
        ApiResult.NoContent -> invalid()
        is ApiResult.Success -> {
            val dto=response.data
            val type=if(expected.kind in setOf(ReportKind.CLIENT_BILLING,ReportKind.COLLECTIONS,ReportKind.CLIENT_BALANCES)) "CLIENTE" else "PROVEEDOR"
            if(dto.empresaId!=expected.companyId || dto.tipo!=type || dto.desde!=expected.from || dto.hasta!=expected.until ||
                dto.criterio!=expected.kind.criterion.name || dto.meses.size !in 1..24) invalid()
            else {
                val totals=values(dto.totales)
                val rows=dto.meses.map { month -> values(month.valores)?.let { ReportMonth(month.mes,it) } }
                if(totals==null || rows.any { it==null }) invalid()
                else {
                    val result=ReportResult(ReportSelection(dto.empresaId,expected.kind,dto.desde,dto.hasta),expected.kind.criterion,rows.filterNotNull(),totals)
                    if(result.matches(expected)) ApiResult.Success(result) else invalid()
                }
            }
        }
    }

    override suspend fun loadDailyCashFlow(
        scope: ReportScope,
        companyId: Long,
        from: String,
        until: String
    ): ApiResult<DailyCashFlowReport> {
        if (companyId !in 1..Int.MAX_VALUE.toLong() || !validReportPeriod(from, until)) return invalid()
        val response = api.execute(ReportsApi::class.java) {
            if (scope == ReportScope.GROUP) groupDailyCashFlow(companyId, from, until)
            else dailyCashFlow(companyId, from, until)
        }
        return when (response) {
            is ApiResult.Failure -> response
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> {
                val dto = response.data
                val expectedScopeName = if (scope == ReportScope.GROUP) "GRUPO" else "EMPRESA"
                if (dto.ambito != expectedScopeName) return invalid()
                val days = dto.dias.map { d ->
                    DailyCashFlowDay(
                        date = d.fecha,
                        collectionMovements = d.cobrosMovimientos,
                        collections = decimal(d.cobros) ?: return invalid(),
                        paymentMovements = d.pagosMovimientos,
                        payments = decimal(d.pagos) ?: return invalid(),
                        netFlow = decimal(d.flujoNeto) ?: return invalid()
                    )
                }
                val totals = DailyCashFlowTotals(
                    collectionMovements = dto.totales.cobrosMovimientos,
                    collections = decimal(dto.totales.cobros) ?: return invalid(),
                    paymentMovements = dto.totales.pagosMovimientos,
                    payments = decimal(dto.totales.pagos) ?: return invalid(),
                    netFlow = decimal(dto.totales.flujoNeto) ?: return invalid()
                )
                val report = DailyCashFlowReport(
                    companyId = dto.empresaId,
                    scope = scope,
                    from = dto.desde,
                    until = dto.hasta,
                    criterion = dto.criterio,
                    days = days,
                    totals = totals
                )
                if (report.matches(scope, companyId, from, until)) ApiResult.Success(report) else invalid()
            }
        }
    }
}
