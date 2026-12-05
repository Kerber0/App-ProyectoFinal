package com.example.grupodorna.ui.deliverynotes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.Role
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.core.ui.formatExactDecimal
import com.example.grupodorna.domain.model.DeliveryNoteDetail
import com.example.grupodorna.domain.model.DeliveryNoteLine
import com.example.grupodorna.domain.model.DeliveryType
import java.math.BigDecimal

data class DeliveryLinesState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val rows: List<DeliveryNoteLine> = emptyList(), val page: Int = 0, val hasNext: Boolean = false)
data class DeliveryDetailState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val detail: DeliveryNoteDetail? = null, val lines: DeliveryLinesState = DeliveryLinesState(),
    val demonstration: Boolean = false)

/** Read-only presentation. Owner validates session, company and base permissions. */
@Composable
fun DeliveryDetailScreen(companyName: String?, deliveryId: Long, type: DeliveryType, state: DeliveryDetailState = DeliveryDetailState(),
    onBack: () -> Unit, allowedTypes: Set<DeliveryType> = emptySet(), onRetry: (() -> Unit)? = null, linesAuthorized: Boolean = false,
    onRetryLines: (() -> Unit)? = null, onLinesPage: ((Int) -> Unit)? = null,
    onOpenInvoice: ((Long) -> Unit)? = null) {
    BackHandler(onBack = onBack)
    LazyColumn(Modifier.fillMaxSize().testTag("delivery_detail"), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            TextButton(onBack) { Text(stringResource(R.string.client_back)) }
            DornaSectionHeader(stringResource(R.string.delivery_detail_title),
                subtitle = companyName ?: stringResource(R.string.clients_no_company))
            if (state.demonstration) Text(stringResource(R.string.clients_demo))
        }
        val detail = state.detail
        if (state.status == DirectoryStatus.DATA && detail != null && detail.summary.id == deliveryId && detail.summary.type == type && type in allowedTypes) {
            val order = detail.summary
            val invoiceModifier = if (order.invoiceId != null && onOpenInvoice != null) {
                Modifier.testTag("delivery_open_invoice").clickable(role = Role.Button) { onOpenInvoice(order.invoiceId) }
            } else Modifier
            item { DornaCard(invoiceModifier) {
                DornaSectionHeader(order.number)
                Text(stringResource(R.string.orders_date, order.date))
                Text(stringResource(R.string.works_state, order.state))
                Text(stringResource(if (type == DeliveryType.CLIENTE) R.string.delivery_clients else R.string.delivery_suppliers))
                Text(stringResource(R.string.delivery_state_note))
                Text(stringResource(if (type == DeliveryType.CLIENTE) R.string.works_client else R.string.orders_supplier_id, order.thirdParty.id))
                order.thirdParty.code?.let { Text(stringResource(R.string.clients_code, it)) }
                Text(order.thirdParty.name ?: stringResource(R.string.delivery_name_missing))
                Text(order.invoiceId?.let { stringResource(R.string.delivery_invoice_id, it) } ?: stringResource(R.string.delivery_no_invoice))
            } }
            item { DornaCard {
                DornaSectionHeader(stringResource(R.string.quote_amounts))
                Text(stringResource(R.string.quote_currency_missing))
                DeliveryAmount(R.string.quote_subtotal, detail.subtotal)
                DeliveryAmount(R.string.quote_discount, detail.discount)
                DeliveryAmount(R.string.quote_taxes, detail.taxes)
                DeliveryAmount(R.string.quote_total, order.total)
            } }
            item { DornaSectionHeader(stringResource(R.string.delivery_lines)) }
            val lines = state.lines
            val coherent = lines.rows.all { it.deliveryId == deliveryId && it.type == type } && lines.rows.map { it.id }.distinct().size == lines.rows.size
            if (!linesAuthorized) item { DeliveryStatus(DirectoryStatus.DENIED, null, true) }
            else if (lines.status == DirectoryStatus.DATA && coherent && lines.rows.isNotEmpty()) {
                items(lines.rows, key = { "delivery_line_${it.id}" }) { line -> DornaCard {
                    DornaSectionHeader(line.articleReference ?: stringResource(R.string.delivery_reference_missing))
                    Text(line.description ?: stringResource(R.string.order_description_missing))
                    DeliveryAmount(R.string.quote_quantity, line.quantity)
                    DeliveryAmount(R.string.quote_price, line.price)
                    DeliveryAmount(R.string.quote_line_discount, line.discount)
                    DeliveryAmount(R.string.quote_vat, line.vat)
                    line.amount?.let { DeliveryAmount(R.string.quote_line_amount, it) }
                        ?: Text(stringResource(R.string.delivery_amount_missing))
                } }
            } else item { DeliveryStatus(if (lines.status == DirectoryStatus.DATA)
                if (coherent) DirectoryStatus.EMPTY else DirectoryStatus.ERROR else lines.status, onRetryLines, true) }
            if (linesAuthorized && coherent && lines.status in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY) && onLinesPage != null) item {
                DornaFilterRow {
                    OutlinedButton({ onLinesPage(lines.page - 1) }, enabled = lines.page > 0) { Text(stringResource(R.string.clients_previous)) }
                    Text(stringResource(R.string.clients_page, lines.page + 1))
                    OutlinedButton({ onLinesPage(lines.page + 1) }, enabled = lines.hasNext) { Text(stringResource(R.string.clients_next)) }
                }
            }
            item {
                DornaSectionHeader(stringResource(R.string.delivery_relations))
                Text(stringResource(R.string.delivery_relations_pending))
            }
        } else item { DeliveryStatus(if (type !in allowedTypes) DirectoryStatus.DENIED else if (state.status == DirectoryStatus.DATA) DirectoryStatus.ERROR else state.status, onRetry, false) }
    }
}

@Composable
private fun DeliveryAmount(label: Int, value: BigDecimal) { Text(stringResource(label, formatExactDecimal(value))) }

@Composable
private fun DeliveryStatus(status: DirectoryStatus, retry: (() -> Unit)?, lines: Boolean) {
    when (status) {
        DirectoryStatus.LOADING -> DornaLoadingState()
        DirectoryStatus.DENIED -> DornaAccessState()
        DirectoryStatus.PENDING -> Text(stringResource(if (lines) R.string.delivery_lines_pending else R.string.delivery_detail_pending))
        DirectoryStatus.EMPTY -> Text(stringResource(if (lines) R.string.delivery_lines_empty else R.string.delivery_detail_empty))
        else -> DornaErrorState(stringResource(R.string.clients_error), onRetry = retry)
    }
}
