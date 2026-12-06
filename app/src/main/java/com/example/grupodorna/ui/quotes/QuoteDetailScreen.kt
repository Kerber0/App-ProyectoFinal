package com.example.grupodorna.ui.quotes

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
import com.example.grupodorna.domain.model.QuoteDetail
import com.example.grupodorna.domain.model.QuoteLine
import java.math.BigDecimal

data class QuoteLinesState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val rows: List<QuoteLine> = emptyList(), val page: Int = 0, val hasNext: Boolean = false)
data class QuoteDetailState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val detail: QuoteDetail? = null, val lines: QuoteLinesState = QuoteLinesState(),
    val demonstration: Boolean = false)

/** Presentation only. The owner invalidates all state when company/account/permissions change. */
@Composable
fun QuoteDetailScreen(companyName: String?, quoteId: Long, state: QuoteDetailState = QuoteDetailState(),
    onBack: () -> Unit, onRetry: (() -> Unit)? = null, onRetryLines: (() -> Unit)? = null,
    onLinesPage: ((Int) -> Unit)? = null) {
    BackHandler(onBack = onBack)
    LazyColumn(Modifier.fillMaxSize().testTag("quote_detail"), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            TextButton(onBack) { Text(stringResource(R.string.client_back)) }
            DornaSectionHeader(stringResource(R.string.quote_detail_title),
                subtitle = companyName ?: stringResource(R.string.clients_no_company))
            if (state.demonstration) Text(stringResource(R.string.clients_demo))
        }
        val detail = state.detail
        if (state.status == DirectoryStatus.DATA && detail != null && detail.summary.id == quoteId) {
            val quote = detail.summary
            item { DornaCard {
                DornaSectionHeader(quote.number)
                Text(stringResource(R.string.works_state, quote.state))
                Text(stringResource(R.string.quotes_date, quote.date))
                Text(stringResource(R.string.quote_valid_until, detail.validUntil ?: stringResource(R.string.quote_not_provided)))
                Text(stringResource(R.string.works_client, quote.customerId))
                quote.workId?.let { Text(stringResource(R.string.observation_work, it)) }
                    ?: Text(stringResource(R.string.quotes_no_work))
            } }
            item { DornaCard {
                DornaSectionHeader(stringResource(R.string.quote_amounts))
                Text(stringResource(R.string.quote_currency_missing))
                QuoteAmount(R.string.quote_subtotal, detail.subtotal)
                QuoteAmount(R.string.quote_discount, detail.discount)
                QuoteAmount(R.string.quote_taxes, detail.taxes)
                QuoteAmount(R.string.quote_total, quote.total)
                Text(stringResource(R.string.quote_tax_base_missing))
            } }
            item { DornaSectionHeader(stringResource(R.string.quote_lines)) }
            val lines = state.lines
            val coherent = lines.rows.all { it.quoteId == quoteId } && lines.rows.map { it.id }.distinct().size == lines.rows.size
            if (detail.lineFormat != "PLANO") item { Text(stringResource(R.string.quote_lines_format_error)) }
            else if (lines.status == DirectoryStatus.DATA && coherent && lines.rows.isNotEmpty()) {
                item { Text(stringResource(R.string.quote_flat_lines)) }
                items(lines.rows, key = { "quote_line_${it.id}" }) { line -> DornaCard {
                    DornaSectionHeader(line.description)
                    QuoteAmount(R.string.quote_quantity, line.quantity)
                    QuoteAmount(R.string.quote_price, line.price)
                    QuoteAmount(R.string.quote_line_discount, line.discount)
                    QuoteAmount(R.string.quote_vat, line.vat)
                    QuoteAmount(R.string.quote_line_amount, line.amount)
                } }
            } else item { QuoteStatus(if (lines.status == DirectoryStatus.DATA)
                if (coherent) DirectoryStatus.EMPTY else DirectoryStatus.ERROR else lines.status, onRetryLines, true) }
            if (detail.lineFormat == "PLANO" && coherent && lines.status in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY) && onLinesPage != null) item {
                DornaFilterRow {
                    OutlinedButton({ onLinesPage(lines.page - 1) }, enabled = lines.page > 0) { Text(stringResource(R.string.clients_previous)) }
                    Text(stringResource(R.string.clients_page, lines.page + 1))
                    OutlinedButton({ onLinesPage(lines.page + 1) }, enabled = lines.hasNext) { Text(stringResource(R.string.clients_next)) }
                }
            }
        } else item { QuoteStatus(if (state.status == DirectoryStatus.DATA) DirectoryStatus.ERROR else state.status, onRetry, false) }
    }
}

@Composable
private fun QuoteAmount(label: Int, value: BigDecimal) { Text(stringResource(label, formatQuoteDecimal(value))) }

@Composable
private fun QuoteStatus(status: DirectoryStatus, retry: (() -> Unit)?, lines: Boolean) {
    when (status) {
        DirectoryStatus.LOADING -> DornaLoadingState()
        DirectoryStatus.DENIED -> DornaAccessState()
        DirectoryStatus.PENDING -> Text(stringResource(if (lines) R.string.quote_lines_pending else R.string.quotes_detail_pending))
        DirectoryStatus.EMPTY -> Text(stringResource(if (lines) R.string.quote_lines_empty else R.string.quote_detail_empty))
        else -> DornaErrorState(stringResource(R.string.clients_error), onRetry = retry)
    }
}
