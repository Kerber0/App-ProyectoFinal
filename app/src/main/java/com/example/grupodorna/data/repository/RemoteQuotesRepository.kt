package com.example.grupodorna.data.repository

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.data.remote.api.*
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.QuotesRepository
import java.math.BigDecimal
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

class RemoteQuotesRepository @Inject constructor(private val api: ApiService) : QuotesRepository {
    private fun validId(id: Long) = id in 1..Int.MAX_VALUE.toLong()
    private fun decimal(value: String) = Regex("-?[0-9]+\\.[0-9]{2}").matches(value)
    private fun date(value: String): Boolean {
        if (!Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(value)) return false
        val position = ParsePosition(0)
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
            calendar = GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.ROOT).apply {
                gregorianChange = Date(Long.MIN_VALUE); isLenient = false
            }
        }
        return parser.parse(value, position) != null && position.index == value.length
    }
    private fun invalid() = ApiResult.Failure(NetworkError(NetworkError.Kind.INVALID_RESPONSE))
    private fun QuoteSummaryDto.valid() = validId(id) && validId(clienteId) &&
        (obraId == null || validId(obraId)) && date(fecha) && decimal(total)
    private fun QuoteSummaryDto.model() = WorkQuote(id, obraId, numero, fecha, estado, clienteId, BigDecimal(total))

    override suspend fun list(query: QuotesQuery): ApiResult<DirectoryPage<WorkQuote>> {
        if (!validId(query.companyId) || query.page !in 0..100000 || query.query.length > 100 || query.state.length > 300 ||
            query.sort !in setOf("id,asc", "id,desc", "numero,asc", "numero,desc", "fecha,asc", "fecha,desc") ||
            query.clientId?.let { !validId(it) } == true || query.workId?.let { !validId(it) } == true) return invalid()
        return page(api.execute(QuotesApi::class.java) { list(query.companyId, query.page, 20, query.sort,
            query.query.takeIf(String::isNotEmpty), query.state.takeIf(String::isNotEmpty), query.clientId, query.workId) },
            query.page, query.sort, { it.id }, { it.valid() &&
                (query.clientId == null || it.clienteId == query.clientId) && (query.workId == null || it.obraId == query.workId) }) { it.model() }
    }
    override suspend fun detail(company: Long, id: Long): ApiResult<QuoteDetail> {
        if (!validId(company) || !validId(id)) return invalid()
        return when (val result = api.execute(QuotesApi::class.java) { detail(company, id) }) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> result.data.let { dto ->
                val summary = QuoteSummaryDto(dto.id, dto.numero, dto.fecha, dto.estado, dto.clienteId, dto.obraId, dto.total)
                if (dto.id != id || !summary.valid() || dto.validez?.let { !date(it) } == true ||
                    !decimal(dto.subtotal) || !decimal(dto.descuento) || !decimal(dto.impuestos) || dto.formatoLineas != "PLANO") invalid()
                else ApiResult.Success(QuoteDetail(summary.model(), dto.validez, BigDecimal(dto.subtotal),
                    BigDecimal(dto.descuento), BigDecimal(dto.impuestos), dto.formatoLineas))
            }
        }
    }
    override suspend fun lines(company: Long, id: Long, page: Int): ApiResult<DirectoryPage<QuoteLine>> {
        if (!validId(company) || !validId(id) || page !in 0..100000) return invalid()
        return page(api.execute(QuotesApi::class.java) { lines(company, id, page, 20, "id,asc") }, page, "id,asc", { it.id }, {
            it.presupuestoId == id && listOf(it.cantidad, it.precio, it.descuento, it.iva, it.importe).all(::decimal)
        }) { QuoteLine(it.id, it.presupuestoId, it.descripcion, BigDecimal(it.cantidad), BigDecimal(it.precio),
            BigDecimal(it.descuento), BigDecimal(it.iva), BigDecimal(it.importe)) }
    }
    private fun <T, R> page(result: ApiResult<DirectoryPageDto<T>>, requested: Int, sort: String,
        id: (T) -> Long, valid: (T) -> Boolean, map: (T) -> R): ApiResult<DirectoryPage<R>> = when (result) {
        is ApiResult.Failure -> result
        ApiResult.NoContent -> invalid()
        is ApiResult.Success -> result.data.let {
            if (!it.isValidDirectoryPage(requested, sort, id) || it.items.any { row -> !valid(row) }) invalid()
            else ApiResult.Success(DirectoryPage(it.items.map(map), it.page, it.page < 100000 && it.page.toLong() + 1 < it.totalPages))
        }
    }
}
