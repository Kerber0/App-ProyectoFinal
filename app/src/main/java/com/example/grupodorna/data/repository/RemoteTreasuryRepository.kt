package com.example.grupodorna.data.repository

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.data.remote.api.*
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.TreasuryRepository
import java.math.BigDecimal
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

class RemoteTreasuryRepository @Inject constructor(private val api: ApiService) : TreasuryRepository {
    private fun id(value: Long) = value in 1..Int.MAX_VALUE.toLong()
    private fun decimal(value: String) = Regex("-?[0-9]+\\.[0-9]{2}").matches(value)
    private fun date(value: String): Boolean {
        if (!Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(value)) return false
        val pos = ParsePosition(0)
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
            calendar = GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.ROOT).apply {
                gregorianChange = Date(Long.MIN_VALUE); isLenient = false
            }
        }
        return parser.parse(value, pos) != null && pos.index == value.length
    }
    private fun invalid() = ApiResult.Failure(NetworkError(NetworkError.Kind.INVALID_RESPONSE))
    override suspend fun list(query: TreasuryQuery): ApiResult<DirectoryPage<TreasuryRow>> {
        val customer = query.kind in setOf(TreasuryKind.COLLECTIONS, TreasuryKind.CUSTOMER_DUES)
        val movement = query.kind in setOf(TreasuryKind.COLLECTIONS, TreasuryKind.PAYMENTS)
        if (!id(query.companyId) || query.page !in 0..100000 || query.thirdId?.let { !id(it) } == true ||
            query.workId?.let { !id(it) || !customer } == true || query.invoiceId?.let { !id(it) || !movement } == true ||
            !validDocumentRange(query.from, query.until)) return invalid()
        val sort = if (query.order == TreasuryDateOrder.ASCENDING) "fecha,asc" else "fecha,desc"
        val resource = when (query.kind) {
            TreasuryKind.COLLECTIONS -> "cobros"; TreasuryKind.PAYMENTS -> "pagos"
            TreasuryKind.CUSTOMER_DUES -> "vencimientos-cliente"; TreasuryKind.SUPPLIER_DUES -> "vencimientos-proveedor"
        }
        val client = query.thirdId.takeIf { customer }; val supplier = query.thirdId.takeIf { !customer }
        val from = query.from.takeIf(String::isNotEmpty); val until = query.until.takeIf(String::isNotEmpty)
        fun matchesDate(value: String) = date(value) && (from == null || value >= from) && (until == null || value <= until)
        return if (movement) page(api.execute(TreasuryApi::class.java) {
            movements(query.companyId, resource, query.page, 20, sort, client, supplier, query.workId, query.invoiceId, from, until)
        }, query.page, sort, { it.id }, {
            id(it.facturaId) && (query.invoiceId == null || it.facturaId == query.invoiceId) && matchesDate(it.fecha) && decimal(it.importe) &&
                (it.metodoPago == null || TreasuryPaymentMethod.entries.any { method -> method.name == it.metodoPago })
        }) { TreasuryMovement(it.id, query.kind, it.facturaId, it.fecha, BigDecimal(it.importe), it.metodoPago?.let(TreasuryPaymentMethod::valueOf)) }
        else page(api.execute(TreasuryApi::class.java) {
            dues(query.companyId, resource, query.page, 20, sort, client, supplier, query.workId, from, until)
        }, query.page, sort, { it.facturaId }, {
            it.tipo == (if (customer) "CLIENTE" else "PROVEEDOR") && matchesDate(it.fechaVencimiento) &&
                listOf(it.total, it.movimientosRegistrados, it.saldoAritmetico).all(::decimal) && it.regla == "DEMO_TOTAL_MENOS_MOVIMIENTOS"
        }) { TreasuryDue(it.facturaId, InvoiceType.valueOf(it.tipo), it.numero, it.fechaVencimiento, BigDecimal(it.total),
            BigDecimal(it.movimientosRegistrados), BigDecimal(it.saldoAritmetico)) }
    }
    override suspend fun detail(company: Long, kind: TreasuryKind, id: Long): ApiResult<TreasuryMovement> {
        if (!this.id(company) || !this.id(id) || kind !in setOf(TreasuryKind.COLLECTIONS, TreasuryKind.PAYMENTS)) return invalid()
        val resource = if (kind == TreasuryKind.COLLECTIONS) "cobros" else "pagos"
        return when (val result = api.execute(TreasuryApi::class.java) { movement(company, resource, id) }) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> result.data.let { dto ->
                if (dto.id != id || !this.id(dto.facturaId) || !date(dto.fecha) || !decimal(dto.importe) ||
                    (dto.metodoPago != null && TreasuryPaymentMethod.entries.none { it.name == dto.metodoPago })) invalid()
                else ApiResult.Success(TreasuryMovement(dto.id, kind, dto.facturaId, dto.fecha,
                    BigDecimal(dto.importe), dto.metodoPago?.let(TreasuryPaymentMethod::valueOf)))
            }
        }
    }
    override suspend fun forecast(company: Long, selection: ForecastSelection, page: Int): ApiResult<TreasuryForecast> {
        if (!id(company) || page !in 0..100000 || !validForecastPeriod(selection.from, selection.until)) return invalid()
        return when (val result = api.execute(TreasuryApi::class.java) {
            forecast(company, selection.from, selection.until, selection.type.name, page, 25)
        }) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> result.data.let { dto ->
                val total = dto.totalRegistros
                val items = dto.items
                if (dto.empresaId != company || dto.desde != selection.from || dto.hasta != selection.until ||
                    dto.tipo != selection.type.name || dto.page != page || dto.size != 25 || total == null || total < 0 ||
                    items == null || items.size != (total - page.toLong() * 25).coerceIn(0, 25).toInt() ||
                    listOf(dto.saldoFirmadoTotal, dto.porCobrarFirmado, dto.porPagarFirmado).any { it == null || !decimal(it) }) return invalid()
                val rows = items.map { item ->
                    val itemId = item.id; val type = item.tipo?.let { runCatching { InvoiceType.valueOf(it) }.getOrNull() }
                    if (itemId == null || !id(itemId) || type == null ||
                        (selection.type != ForecastType.TODOS && type.name != selection.type.name) ||
                        item.documentoId?.let { !id(it) } == true || item.facturaId?.let { !id(it) } == true ||
                        item.terceroId?.let { !id(it) } == true || item.posicion?.let { it < 1 } == true ||
                        item.fecha == null || !date(item.fecha) || item.fecha < selection.from || item.fecha > selection.until ||
                        listOf(item.importe, item.aplicado, item.saldoFirmado).any { it == null || !decimal(it) } ||
                        item.estadoTemporal == null || item.estadoTemporal !in ForecastTemporalState.entries.map { it.name }) return invalid()
                    ForecastItem(itemId, type, item.documentoId, item.facturaId, item.terceroId, item.posicion,
                        item.fecha, BigDecimal(item.importe), BigDecimal(item.aplicado), BigDecimal(item.saldoFirmado),
                        ForecastTemporalState.valueOf(item.estadoTemporal!!))
                }
                if (rows.map { it.type to it.id }.distinct().size != rows.size) return invalid()
                ApiResult.Success(TreasuryForecast(company, selection, total, BigDecimal(dto.saldoFirmadoTotal!!),
                    BigDecimal(dto.porCobrarFirmado!!), BigDecimal(dto.porPagarFirmado!!), rows, page, 25,
                    page.toLong() * 25 + rows.size < total))
            }
        }
    }
    private fun <T> page(result: ApiResult<DirectoryPageDto<T>>, requested: Int, sort: String,
        rowId: (T) -> Long, valid: (T) -> Boolean, map: (T) -> TreasuryRow): ApiResult<DirectoryPage<TreasuryRow>> = when (result) {
        is ApiResult.Failure -> result
        ApiResult.NoContent -> invalid()
        is ApiResult.Success -> result.data.let {
            if (!it.isValidDirectoryPage(requested, sort, rowId) || it.items.any { row -> !valid(row) }) invalid()
            else ApiResult.Success(DirectoryPage(it.items.map(map), it.page, it.page < 100000 && it.page.toLong() + 1 < it.totalPages))
        }
    }
}
