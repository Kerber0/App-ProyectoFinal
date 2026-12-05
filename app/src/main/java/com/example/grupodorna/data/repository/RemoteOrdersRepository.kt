package com.example.grupodorna.data.repository

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.data.remote.api.*
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.OrdersRepository
import java.math.BigDecimal
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

class RemoteOrdersRepository @Inject constructor(private val api: ApiService) : OrdersRepository {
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
    private fun PurchaseOrderDto.valid() = validId(id) && validId(proveedor.id) && date(fecha) &&
        listOf(subtotal, descuento, impuestos, total).all(::decimal)
    private fun PurchaseOrderDto.summary() = PurchaseOrderSummary(id, numero, fecha, estado,
        DirectoryEntry(proveedor.id, proveedor.nombre, proveedor.codigo), BigDecimal(total))
    override suspend fun list(query: OrdersQuery): ApiResult<DirectoryPage<PurchaseOrderSummary>> {
        if (!validId(query.companyId) || query.page !in 0..100000 || query.query.length > 100 || query.state.length > 300 ||
            query.sort !in setOf("id,asc", "id,desc", "numero,asc", "numero,desc", "fecha,asc", "fecha,desc") ||
            query.supplierId?.let { !validId(it) } == true) return invalid()
        return page(api.execute(OrdersApi::class.java) { list(query.companyId, query.page, 20, query.sort,
            query.query.takeIf(String::isNotEmpty), query.state.takeIf(String::isNotEmpty), query.supplierId) },
            query.page, query.sort, { it.id }, { it.valid() && (query.supplierId == null || it.proveedor.id == query.supplierId) }) { it.summary() }
    }
    override suspend fun detail(company: Long, id: Long): ApiResult<PurchaseOrderDetail> {
        if (!validId(company) || !validId(id)) return invalid()
        return when (val result = api.execute(OrdersApi::class.java) { detail(company, id) }) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> result.data.let {
                if (it.id != id || !it.valid()) invalid() else ApiResult.Success(PurchaseOrderDetail(it.summary(),
                    BigDecimal(it.subtotal), BigDecimal(it.descuento), BigDecimal(it.impuestos)))
            }
        }
    }
    override suspend fun lines(company: Long, id: Long, page: Int): ApiResult<DirectoryPage<PurchaseOrderLine>> {
        if (!validId(company) || !validId(id) || page !in 0..100000) return invalid()
        return page(api.execute(OrdersApi::class.java) { lines(company, id, page, 20, "id,asc") }, page, "id,asc", { it.id }, {
            it.pedidoId == id && listOf(it.cantidad, it.precioCoste, it.descuento, it.iva, it.importe).all(::decimal)
        }) { PurchaseOrderLine(it.id, it.pedidoId, it.referenciaArticulo, it.descripcion, BigDecimal(it.cantidad),
            BigDecimal(it.precioCoste), BigDecimal(it.descuento), BigDecimal(it.iva), BigDecimal(it.importe)) }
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
