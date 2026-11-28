package com.example.grupodorna.data.repository

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.data.remote.api.*
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.DashboardRepository
import javax.inject.Inject

class RemoteDashboardRepository @Inject constructor(
    private val api: ApiService, private val periods: DashboardPeriodDates
) : DashboardRepository {
    override suspend fun load(query: DashboardQuery): DashboardResult {
        if (query.companyId > Int.MAX_VALUE) return invalid()
        val dates = periods.resolve(query.period)
        val result = api.execute(DashboardApi::class.java) { dashboard(query.companyId, dates.from, dates.to) }
        if (result is ApiResult.Failure) return if (result.error.kind in setOf(NetworkError.Kind.FORBIDDEN,
            NetworkError.Kind.NOT_FOUND)) DashboardResult.Denied else DashboardResult.Failure(result.error)
        val dto = (result as? ApiResult.Success)?.data ?: return invalid()
        if (dto.empresaId != query.companyId || dto.desde != dates.from || dto.hasta != dates.to ||
            listOf(dto.obrasTotales, dto.presupuestosTotales, dto.facturacionClientes.facturas,
                dto.facturacionProveedores.facturas, dto.cobrosRegistrados.movimientos,
                dto.pagosRegistrados.movimientos).any { it < 0 }) return invalid()
        val summary = DashboardServerSummary(dates, dto.facturacionClientes.domain(), dto.facturacionProveedores.domain(),
            DashboardMovementTotals(dto.cobrosRegistrados.movimientos, dto.cobrosRegistrados.importe),
            DashboardMovementTotals(dto.pagosRegistrados.movimientos, dto.pagosRegistrados.importe),
            dto.obrasTotales, dto.presupuestosTotales)
        // No active/open classification, currency, pending balances or forecasts can be inferred from these totals.
        return DashboardResult.Data(DashboardSnapshot(query, DashboardSource.SERVER,
            periodBilling = DashboardMoney(summary.customerBilling.total, null), serverSummary = summary))
    }

    private fun DashboardBillingDto.domain() = DashboardBillingTotals(facturas, subtotal, descuento, impuestos, total)
    private fun invalid() = DashboardResult.Failure(NetworkError(NetworkError.Kind.INVALID_RESPONSE))
}
