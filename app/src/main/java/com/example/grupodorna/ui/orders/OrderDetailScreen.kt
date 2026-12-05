package com.example.grupodorna.ui.orders

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.core.ui.formatExactDecimal
import com.example.grupodorna.domain.model.PurchaseOrderDetail
import com.example.grupodorna.domain.model.PurchaseOrderLine
import java.math.BigDecimal

data class OrderLinesState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val rows: List<PurchaseOrderLine> = emptyList(), val page: Int = 0, val hasNext: Boolean = false)
data class OrderDetailState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val detail: PurchaseOrderDetail? = null, val lines: OrderLinesState = OrderLinesState(),
    val demonstration: Boolean = false)

/** Read-only presentation. Owner validates session, company and base permissions. */
@Composable
fun OrderDetailScreen(companyName: String?, orderId: Long, state: OrderDetailState = OrderDetailState(),
    onBack: () -> Unit, onRetry: (() -> Unit)? = null, linesAuthorized: Boolean = false,
    onRetryLines: (() -> Unit)? = null, onLinesPage: ((Int) -> Unit)? = null) {
    BackHandler(onBack = onBack)
    LazyColumn(Modifier.fillMaxSize().testTag("order_detail"), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            TextButton(onBack) { Text(stringResource(R.string.client_back)) }
            DornaSectionHeader(stringResource(R.string.order_detail_title),
                subtitle = companyName ?: stringResource(R.string.clients_no_company))
            if (state.demonstration) Text(stringResource(R.string.clients_demo))
        }
        val detail = state.detail
        if (state.status == DirectoryStatus.DATA && detail != null && detail.summary.id == orderId) {
            val order = detail.summary
            item { DornaCard {
                DornaSectionHeader(order.number)
                Text(stringResource(R.string.orders_date, order.date))
                Text(stringResource(R.string.works_state, order.state))
                Text(stringResource(R.string.order_state_note))
                Text(stringResource(R.string.orders_supplier_id, order.supplier.id))
                order.supplier.code?.let { Text(stringResource(R.string.orders_supplier_code, it)) }
                Text(order.supplier.name ?: stringResource(R.string.orders_supplier_unnamed))
            } }
            item { DornaCard {
                DornaSectionHeader(stringResource(R.string.quote_amounts))
                Text(stringResource(R.string.quote_currency_missing))
                OrderAmount(R.string.quote_subtotal, detail.subtotal)
                OrderAmount(R.string.quote_discount, detail.discount)
                OrderAmount(R.string.quote_taxes, detail.taxes)
                OrderAmount(R.string.quote_total, order.total)
            } }
            item { DornaSectionHeader(stringResource(R.string.order_lines)) }
            val lines = state.lines
            val coherent = lines.rows.all { it.orderId == orderId } && lines.rows.map { it.id }.distinct().size == lines.rows.size
            if (!linesAuthorized) item { OrderStatus(DirectoryStatus.DENIED, null, true) }
            else if (lines.status == DirectoryStatus.DATA && coherent && lines.rows.isNotEmpty()) {
                items(lines.rows, key = { "order_line_${it.id}" }) { line -> DornaCard {
                    DornaSectionHeader(line.articleReference)
                    Text(line.description ?: stringResource(R.string.order_description_missing))
                    OrderAmount(R.string.quote_quantity, line.quantity)
                    OrderAmount(R.string.order_cost_price, line.costPrice)
                    OrderAmount(R.string.quote_line_discount, line.discount)
                    OrderAmount(R.string.quote_vat, line.vat)
                    OrderAmount(R.string.quote_line_amount, line.amount)
                } }
            } else item { OrderStatus(if (lines.status == DirectoryStatus.DATA)
                if (coherent) DirectoryStatus.EMPTY else DirectoryStatus.ERROR else lines.status, onRetryLines, true) }
            if (linesAuthorized && coherent && lines.status in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY) && onLinesPage != null) item {
                DornaFilterRow {
                    OutlinedButton({ onLinesPage(lines.page - 1) }, enabled = lines.page > 0) { Text(stringResource(R.string.clients_previous)) }
                    Text(stringResource(R.string.clients_page, lines.page + 1))
                    OutlinedButton({ onLinesPage(lines.page + 1) }, enabled = lines.hasNext) { Text(stringResource(R.string.clients_next)) }
                }
            }
            item {
                DornaSectionHeader(stringResource(R.string.order_documents))
                Text(stringResource(R.string.order_documents_pending))
            }
        } else item { OrderStatus(if (state.status == DirectoryStatus.DATA) DirectoryStatus.ERROR else state.status, onRetry, false) }
    }
}

@Composable
private fun OrderAmount(label: Int, value: BigDecimal) { Text(stringResource(label, formatExactDecimal(value))) }

@Composable
private fun OrderStatus(status: DirectoryStatus, retry: (() -> Unit)?, lines: Boolean) {
    when (status) {
        DirectoryStatus.LOADING -> DornaLoadingState()
        DirectoryStatus.DENIED -> DornaAccessState()
        DirectoryStatus.PENDING -> Text(stringResource(if (lines) R.string.order_lines_pending else R.string.orders_detail_pending))
        DirectoryStatus.EMPTY -> Text(stringResource(if (lines) R.string.order_lines_empty else R.string.order_detail_empty))
        else -> DornaErrorState(stringResource(R.string.clients_error), onRetry = retry)
    }
}
