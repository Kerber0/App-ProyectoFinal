package com.example.grupodorna.data.repository

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.data.remote.api.*
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.InvoicesRepository
import java.math.BigDecimal
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

class RemoteInvoicesRepository @Inject constructor(private val api: ApiService) : InvoicesRepository {
    private fun validId(value: Long) = value in 1..Int.MAX_VALUE.toLong()
    private fun decimal(value: String) = Regex("-?[0-9]+\\.[0-9]{2}").matches(value)
    // The year range in the contract applies to query filters, not stored invoice dates.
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
    private fun resource(type: InvoiceType) = when (type) {
        InvoiceType.CLIENTE -> "facturas-cliente"
        InvoiceType.PROVEEDOR -> "facturas-proveedor"
    }
    private fun invalid() = ApiResult.Failure(NetworkError(NetworkError.Kind.INVALID_RESPONSE))
    private fun InvoiceDto.valid(type: InvoiceType, company: Long) = validId(id) && empresaId == company && tipo == type.name && validId(tercero.id) &&
        obraId?.let { validId(it) && type == InvoiceType.CLIENTE } != false && date(fecha) &&
        fechaVencimiento?.let(::date) != false && listOf(subtotal, descuento, impuestos, total).all(::decimal)
    private fun InvoiceDto.summary(type: InvoiceType) = InvoiceSummary(id, type, numero, fecha, fechaVencimiento,
        estadoOriginal, DirectoryEntry(tercero.id, tercero.nombre, tercero.codigo), obraId, BigDecimal(total), empresaId)
    override suspend fun list(query: InvoiceQuery): ApiResult<DirectoryPage<InvoiceSummary>> {
        if (!validId(query.companyId) || query.page !in 0..100000 || query.query.length > 100 || query.state.length > 300 ||
            query.sort !in setOf("id,asc", "id,desc", "numero,asc", "numero,desc", "fecha,asc", "fecha,desc") ||
            query.thirdId?.let { !validId(it) } == true || query.workId?.let { !validId(it) || query.type != InvoiceType.CLIENTE } == true ||
            !validDocumentRange(query.from, query.until)) return invalid()
        return page(api.execute(InvoicesApi::class.java) { list(query.companyId, resource(query.type), query.page, 20, query.sort,
            query.query.takeIf(String::isNotEmpty), query.state.takeIf(String::isNotEmpty), query.from.takeIf(String::isNotEmpty),
            query.until.takeIf(String::isNotEmpty), query.thirdId.takeIf { query.type == InvoiceType.CLIENTE },
            query.thirdId.takeIf { query.type == InvoiceType.PROVEEDOR }, query.workId) }, query.page, query.sort, { it.id }, {
            it.valid(query.type, query.companyId) && (query.thirdId == null || it.tercero.id == query.thirdId) &&
                (query.workId == null || it.obraId == query.workId) &&
                (query.from.isEmpty() || it.fecha >= query.from) && (query.until.isEmpty() || it.fecha <= query.until)
        }) { it.summary(query.type) }
    }
    override suspend fun detail(company: Long, type: InvoiceType, id: Long): ApiResult<InvoiceDetail> {
        if (!validId(company) || !validId(id)) return invalid()
        return when (val result = api.execute(InvoicesApi::class.java) { detail(company, resource(type), id) }) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> result.data.let {
                if (it.id != id || !it.valid(type, company)) invalid() else ApiResult.Success(InvoiceDetail(it.summary(type),
                    BigDecimal(it.subtotal), BigDecimal(it.descuento), BigDecimal(it.impuestos)))
            }
        }
    }
    override suspend fun lines(company: Long, type: InvoiceType, id: Long, page: Int): ApiResult<DirectoryPage<InvoiceLine>> {
        if (!validId(company) || !validId(id) || page !in 0..100000) return invalid()
        return page(api.execute(InvoicesApi::class.java) { lines(company, resource(type), id, page, 20, "id,asc") }, page,
            "id,asc", { it.id }, { it.facturaId == id &&
                listOf(it.cantidad, it.precio, it.descuento, it.iva, it.importe).all { value -> value?.let(::decimal) != false } }) {
            InvoiceLine(it.id, it.facturaId, type, it.descripcion, it.cantidad?.let(::BigDecimal),
                it.precio?.let(::BigDecimal), it.descuento?.let(::BigDecimal), it.iva?.let(::BigDecimal), it.importe?.let(::BigDecimal))
        }
    }
    override suspend fun balance(company: Long, type: InvoiceType, id: Long): ApiResult<InvoiceBalance> {
        if (!validId(company) || !validId(id)) return invalid()
        return when (val result = api.execute(InvoicesApi::class.java) { balance(company, resource(type), id) }) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> result.data.let {
                if (it.facturaId != id || it.tipo != type.name || it.regla != "DEMO_TOTAL_MENOS_MOVIMIENTOS" ||
                    !listOf(it.total, it.movimientosRegistrados, it.saldoAritmetico).all(::decimal)) invalid()
                else ApiResult.Success(InvoiceBalance(it.facturaId, type, BigDecimal(it.total),
                    BigDecimal(it.movimientosRegistrados), BigDecimal(it.saldoAritmetico)))
            }
        }
    }
    private fun <T, R> page(result: ApiResult<DirectoryPageDto<T>>, requested: Int, sort: String,
        id: (T) -> Long, valid: (T) -> Boolean, map: (T) -> R): ApiResult<DirectoryPage<R>> = when (result) {
        is ApiResult.Failure -> result
        ApiResult.NoContent -> invalid()
        is ApiResult.Success -> result.data.let {
            if (!it.isValidDirectoryPage(requested, sort, id) || it.items.any { item -> !valid(item) }) invalid()
            else ApiResult.Success(DirectoryPage(it.items.map(map), it.page, it.page < 100000 && it.page.toLong() + 1 < it.totalPages))
        }
    }
}
