package com.example.grupodorna.ui.treasury

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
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

data class TreasuryMovementDetailState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val movement: TreasuryMovement? = null)

@Composable
fun TreasuryMovementDetailScreen(companyName: String?, state: TreasuryMovementDetailState,
    onBack: () -> Unit, onRetry: (() -> Unit)? = null,
    onOpenInvoice: ((InvoiceType, Long) -> Unit)? = null) {
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().padding(16.dp).testTag("treasury_movement_detail"),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onBack) { Text(stringResource(R.string.client_back)) }
        DornaSectionHeader(stringResource(R.string.treasury_title), subtitle = companyName)
        when (state.status) {
            DirectoryStatus.LOADING -> DornaLoadingState()
            DirectoryStatus.DENIED -> DornaAccessState()
            DirectoryStatus.ERROR -> DornaErrorState(stringResource(R.string.clients_error), onRetry = onRetry)
            DirectoryStatus.DATA -> state.movement?.let { movement -> DornaCard {
                Text(stringResource(R.string.treasury_movement_id, movement.id))
                Text(stringResource(R.string.delivery_invoice_id, movement.invoiceId))
                Text(stringResource(R.string.orders_date, movement.date))
                Text(stringResource(R.string.treasury_amount, formatExactDecimal(movement.amount)))
                Text(stringResource(R.string.treasury_method, movement.method?.name
                    ?: stringResource(R.string.treasury_method_missing)))
                if (onOpenInvoice != null) OutlinedButton({ onOpenInvoice(
                    if (movement.kind == TreasuryKind.COLLECTIONS) InvoiceType.CLIENTE else InvoiceType.PROVEEDOR,
                    movement.invoiceId) }) { Text(stringResource(R.string.client_open)) }
            } } ?: DornaErrorState(stringResource(R.string.clients_error), onRetry = onRetry)
            else -> Text(stringResource(R.string.treasury_pending))
        }
    }
}
