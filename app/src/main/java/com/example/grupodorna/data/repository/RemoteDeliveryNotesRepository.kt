package com.example.grupodorna.data.repository

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.data.remote.api.*
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.DeliveryNotesRepository
import java.math.BigDecimal
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

class RemoteDeliveryNotesRepository @Inject constructor(private val api: ApiService) : DeliveryNotesRepository {
    private fun validId(value: Long) = value in 1..Int.MAX_VALUE.toLong()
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
    private fun resource(type: DeliveryType) = when (type) {
        DeliveryType.CLIENTE -> "albaranes-cliente"
        DeliveryType.PROVEEDOR -> "albaranes-proveedor"
    }
    private fun invalid() = ApiResult.Failure(NetworkError(NetworkError.Kind.INVALID_RESPONSE))
    private fun DeliveryNoteDto.valid(type: DeliveryType) = validId(id) && tipo == type.name && validId(tercero.id) &&
        facturaId?.let { validId(it) } != false && date(fecha) && listOf(subtotal, descuento, impuestos, total).all(::decimal)
    private fun DeliveryNoteDto.summary(type: DeliveryType) = DeliveryNoteSummary(id, type, numero, fecha, estado,
        DirectoryEntry(tercero.id, tercero.nombre, tercero.codigo), BigDecimal(total), facturaId)
    override suspend fun list(query: DeliveryQuery): ApiResult<DirectoryPage<DeliveryNoteSummary>> {
        if (!validId(query.companyId) || query.page !in 0..100000 || query.query.length > 100 || query.state.length > 300 ||
            query.sort !in setOf("id,asc", "id,desc", "numero,asc", "numero,desc", "fecha,asc", "fecha,desc") ||
            query.thirdId?.let { !validId(it) } == true || query.invoiceId?.let { !validId(it) } == true || !validDeliveryRange(query.from, query.until)) return invalid()
        return page(api.execute(DeliveryNotesApi::class.java) { list(query.companyId, resource(query.type), query.page, 20, query.sort,
            query.query.takeIf(String::isNotEmpty), query.state.takeIf(String::isNotEmpty), query.from.takeIf(String::isNotEmpty),
            query.until.takeIf(String::isNotEmpty), query.thirdId.takeIf { query.type == DeliveryType.CLIENTE },
            query.thirdId.takeIf { query.type == DeliveryType.PROVEEDOR }, query.invoiceId) }, query.page, query.sort, { it.id }, {
            it.valid(query.type) && (query.thirdId == null || it.tercero.id == query.thirdId) &&
                (query.invoiceId == null || it.facturaId == query.invoiceId) &&
                (query.from.isEmpty() || it.fecha >= query.from) && (query.until.isEmpty() || it.fecha <= query.until)
        }) { it.summary(query.type) }
    }
    override suspend fun detail(company: Long, type: DeliveryType, id: Long): ApiResult<DeliveryNoteDetail> {
        if (!validId(company) || !validId(id)) return invalid()
        return when (val result = api.execute(DeliveryNotesApi::class.java) { detail(company, resource(type), id) }) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> result.data.let {
                if (it.id != id || !it.valid(type)) invalid() else ApiResult.Success(DeliveryNoteDetail(it.summary(type),
                    BigDecimal(it.subtotal), BigDecimal(it.descuento), BigDecimal(it.impuestos)))
            }
        }
    }
    override suspend fun lines(company: Long, type: DeliveryType, id: Long, page: Int): ApiResult<DirectoryPage<DeliveryNoteLine>> {
        if (!validId(company) || !validId(id) || page !in 0..100000) return invalid()
        return page(api.execute(DeliveryNotesApi::class.java) { lines(company, resource(type), id, page, 20, "id,asc") }, page,
            "id,asc", { it.id }, { it.albaranId == id && it.tipo == type.name &&
                listOf(it.cantidad, it.precio, it.descuento, it.iva).all(::decimal) && it.importe?.let(::decimal) != false }) {
            DeliveryNoteLine(it.id, it.albaranId, type, it.referenciaArticulo, it.descripcion, BigDecimal(it.cantidad),
                BigDecimal(it.precio), BigDecimal(it.descuento), BigDecimal(it.iva), it.importe?.let(::BigDecimal))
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
