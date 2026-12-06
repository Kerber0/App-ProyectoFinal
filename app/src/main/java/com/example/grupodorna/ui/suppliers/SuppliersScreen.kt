package com.example.grupodorna.ui.suppliers

import androidx.compose.runtime.Composable
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*

// Controlled shared presentation. No DTO, fake production data or inferred effective permissions.
typealias SuppliersListState = DirectoryListState
typealias SupplierListItem = DirectoryRow
typealias SuppliersStatus = DirectoryStatus
typealias SuppliersOrder = DirectoryOrder

@Composable
fun SuppliersScreen(
    companyName: String?, state: SuppliersListState = SuppliersListState(),
    onQueryChange: (String) -> Unit = {}, onSearch: () -> Unit = {},
    onOrderChange: (SuppliersOrder) -> Unit = {}, onPageChange: (Int) -> Unit = {},
    onRetry: (() -> Unit)? = null, onHome: () -> Unit = {}, onOpenSupplier: ((Long) -> Unit)? = null
) {
    DornaDirectoryList(companyName, state, DirectoryLabels(R.string.nav_proveedores,
        R.string.suppliers_pending, R.string.suppliers_empty, R.string.suppliers_detail_pending),
        "suppliers_list", onQueryChange, onSearch, onOrderChange, onPageChange, onRetry, onHome, onOpenSupplier)
}
