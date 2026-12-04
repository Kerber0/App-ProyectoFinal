package com.example.grupodorna.ui.invoices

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
import com.example.grupodorna.domain.model.*
import java.math.BigDecimal

data class InvoiceLinesState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val rows: List<InvoiceLine> = emptyList(), val page: Int = 0, val hasNext: Boolean = false)
data class InvoiceDetailState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val detail: InvoiceDetail? = null, val lines: InvoiceLinesState = InvoiceLinesState(),
    val balanceStatus: DirectoryStatus = DirectoryStatus.PENDING, val balance: InvoiceBalance? = null,
    val demonstration: Boolean = false)

/** Controlled presentation; session/company ownership and HTTP belong to the owner. */
@Composable
fun InvoiceDetailScreen(companyName: String?, invoiceId: Long, type: InvoiceType,
    state: InvoiceDetailState = InvoiceDetailState(), onBack: () -> Unit,
    allowedTypes: Set<InvoiceType> = emptySet(), onRetry: (() -> Unit)? = null,
    onRetryLines: (() -> Unit)? = null, onLinesPage: ((Int) -> Unit)? = null,
    balanceAuthorized: Boolean = false, onRetryBalance: (() -> Unit)? = null,
    ownerCompanyId: Long? = null) {
    BackHandler(onBack = onBack)
    LazyColumn(Modifier.fillMaxSize().testTag("invoice_detail"), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            TextButton(onBack) { Text(stringResource(R.string.client_back)) }
            DornaSectionHeader(stringResource(R.string.invoice_detail_title), subtitle = companyName ?: stringResource(R.string.clients_no_company))
            if (state.demonstration) Text(stringResource(R.string.clients_demo))
        }
        val detail = state.detail
        if (type in allowedTypes && state.status == DirectoryStatus.DATA && detail != null &&
            detail.summary.id == invoiceId && detail.summary.type == type &&
            (ownerCompanyId == null || detail.summary.companyId == ownerCompanyId) &&
            (type == InvoiceType.CLIENTE || detail.summary.workId == null)) {
            val invoice = detail.summary
            item { DornaCard {
                DornaSectionHeader(invoice.number)
                if (ownerCompanyId != null && !companyName.isNullOrBlank())
                    Text(stringResource(R.string.invoice_owner_company, companyName))
                Text(stringResource(if (type == InvoiceType.CLIENTE) R.string.invoice_clients else R.string.invoice_suppliers))
                Text(stringResource(R.string.orders_date, invoice.date))
                Text(invoice.dueDate?.let { stringResource(R.string.invoice_due, it) } ?: stringResource(R.string.invoice_due_missing))
                Text(stringResource(R.string.works_state, invoice.state))
                Text(stringResource(R.string.invoice_state_help))
                Text(stringResource(if (type == InvoiceType.CLIENTE) R.string.works_client else R.string.orders_supplier_id, invoice.thirdParty.id))
                invoice.thirdParty.code?.let { Text(stringResource(R.string.clients_code, it)) }
                Text(invoice.thirdParty.name ?: stringResource(R.string.delivery_name_missing))
                invoice.workId?.let { Text(stringResource(R.string.observation_work, it)) }
            } }
            item { DornaCard {
                DornaSectionHeader(stringResource(R.string.quote_amounts))
                Text(stringResource(R.string.quote_currency_missing))
                Text(stringResource(R.string.quote_tax_base_missing))
                InvoiceAmount(R.string.quote_subtotal, detail.subtotal)
                InvoiceAmount(R.string.quote_discount, detail.discount)
                InvoiceAmount(R.string.quote_taxes, detail.taxes)
                InvoiceAmount(R.string.quote_total, invoice.total)
            } }
            item { DornaSectionHeader(stringResource(R.string.invoice_lines)) }
            val lines = state.lines
            val coherent = lines.rows.all { it.invoiceId == invoiceId && it.type == type } && lines.rows.map { it.id }.distinct().size == lines.rows.size
            if (lines.status == DirectoryStatus.DATA && coherent && lines.rows.isNotEmpty()) {
                items(lines.rows, key = { it.id }) { line -> DornaCard {
                    Text(line.description ?: stringResource(R.string.order_description_missing))
                    InvoiceAmount(R.string.quote_quantity, line.quantity)
                    InvoiceAmount(R.string.quote_price, line.price)
                    InvoiceAmount(R.string.quote_line_discount, line.discount)
                    InvoiceAmount(R.string.quote_vat, line.vat)
                    InvoiceAmount(R.string.quote_line_amount, line.amount)
                } }
            } else item { InvoiceStatus(if (lines.status == DirectoryStatus.DATA) if (coherent) DirectoryStatus.EMPTY else DirectoryStatus.ERROR else lines.status, onRetryLines) }
            if (coherent && lines.status in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY) && onLinesPage != null) item {
                DornaFilterRow {
                    OutlinedButton({ onLinesPage(lines.page - 1) }, enabled = lines.page > 0) { Text(stringResource(R.string.clients_previous)) }
                    Text(stringResource(R.string.clients_page, lines.page + 1))
                    OutlinedButton({ onLinesPage(lines.page + 1) }, enabled = lines.hasNext) { Text(stringResource(R.string.clients_next)) }
                }
            }
            item { DornaCard {
                DornaSectionHeader(stringResource(R.string.invoice_balance_title))
                Text(stringResource(R.string.invoice_balance_note))
                val balance = state.balance
                if (!balanceAuthorized) InvoiceStatus(DirectoryStatus.DENIED, null)
                else if (state.balanceStatus == DirectoryStatus.DATA && balance != null && balance.invoiceId == invoiceId && balance.type == type) {
                    InvoiceAmount(R.string.quote_total, balance.total)
                    InvoiceAmount(R.string.invoice_movements, balance.registeredMovements)
                    InvoiceAmount(R.string.invoice_balance, balance.arithmeticBalance)
                } else InvoiceStatus(if (state.balanceStatus == DirectoryStatus.DATA) DirectoryStatus.ERROR else state.balanceStatus, onRetryBalance)
            } }
        } else item { InvoiceStatus(if (type !in allowedTypes) DirectoryStatus.DENIED else if (state.status == DirectoryStatus.DATA) DirectoryStatus.ERROR else state.status, onRetry) }
    }
}
@Composable private fun InvoiceAmount(label: Int, value: BigDecimal?) {
    Text(stringResource(label, value?.let { formatExactDecimal(it) } ?: stringResource(R.string.invoice_value_missing)))
}
@Composable private fun InvoiceStatus(status: DirectoryStatus, retry: (() -> Unit)?) {
    when (status) {
        DirectoryStatus.LOADING -> DornaLoadingState()
        DirectoryStatus.DENIED -> DornaAccessState()
        DirectoryStatus.PENDING -> Text(stringResource(R.string.invoice_detail_pending))
        DirectoryStatus.EMPTY -> Text(stringResource(R.string.invoice_empty))
        else -> DornaErrorState(stringResource(R.string.clients_error), onRetry = retry)
    }
}
