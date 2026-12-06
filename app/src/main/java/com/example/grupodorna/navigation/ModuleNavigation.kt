package com.example.grupodorna.navigation

import androidx.annotation.StringRes
import com.example.grupodorna.R
import com.example.grupodorna.domain.model.CompanySession
import com.example.grupodorna.domain.model.deliveryTypes
import com.example.grupodorna.domain.model.invoiceTypes
import com.example.grupodorna.domain.model.treasuryKinds
import com.example.grupodorna.domain.model.TreasuryKind
import com.example.grupodorna.domain.model.canRequestOwnAbsences
import com.example.grupodorna.domain.model.documentSources
import com.example.grupodorna.domain.model.reportKinds
import com.example.grupodorna.domain.model.reportRelatedSources

data class ModuleGroup(@param:StringRes val titleRes: Int, val destinations: List<AppDestination>)

object ModuleNavigation {
    val personalDestinations = setOf(AppDestination.PROFILE, AppDestination.SETTINGS)
    val contextDestinations = setOf(AppDestination.DASHBOARD, AppDestination.MORE,
        AppDestination.PROFILE, AppDestination.SETTINGS)

    // Verified UI entry points for OpenAPI 0.20.5-candidato. See docs/MATRIZ_PERMISOS_UI_26A.md.
    // A missing entry never grants access. Subsections retain their own narrower guards.
    private val verifiedReadAccess: Map<AppDestination, (CompanySession) -> Boolean> = mapOf(
        AppDestination.CLIENTES to { it.canRead("CLIENTES") },
        AppDestination.PROVEEDORES to { it.canRead("PROVEEDORES") },
        AppDestination.OBRAS to { it.canRead("OBRAS") },
        AppDestination.PRESUPUESTOS to { it.canRead("PRESUPUESTOS") },
        AppDestination.EMPLEADOS to { it.canRead("OPERARIOS") },
        AppDestination.VEHICULOS to { it.canRead("VEHICULOS") },
        AppDestination.PEDIDOS to { it.canRead("PEDIDOS") && it.canRead("PROVEEDORES") },
        AppDestination.ALBARANES to { it.deliveryTypes().isNotEmpty() },
        AppDestination.FACTURAS to { it.invoiceTypes().isNotEmpty() },
        AppDestination.COBROS to { TreasuryKind.COLLECTIONS in it.treasuryKinds() },
        AppDestination.PAGOS to { TreasuryKind.PAYMENTS in it.treasuryKinds() },
        AppDestination.VENCIMIENTOS to { it.treasuryKinds().isNotEmpty() },
        AppDestination.TESORERIA to { it.treasuryKinds().isNotEmpty() },
        AppDestination.AUSENCIAS to { it.canRequestOwnAbsences() },
        AppDestination.DOCUMENTOS to { it.documentSources().isNotEmpty() },
        AppDestination.INFORMES to { it.reportKinds().isNotEmpty() || it.reportRelatedSources().isNotEmpty() }
    )

    fun allowedDestinations(session: CompanySession?, authenticated: Boolean): Set<AppDestination> {
        if (!authenticated) return emptySet()
        if (session?.canRead("EMPRESA") != true) return personalDestinations
        return contextDestinations + verifiedReadAccess.filterValues { it(session) }.keys
    }

    fun shortcuts(allowed: Set<AppDestination>): List<AppDestination> =
        listOf(AppDestination.DASHBOARD, AppDestination.FACTURAS, AppDestination.OBRAS,
            AppDestination.INFORMES, AppDestination.MORE)
            .filter { it in allowed }

    fun selectedShortcut(current: AppDestination, allowed: Set<AppDestination>): AppDestination? {
        val shortcuts = shortcuts(allowed)
        return if (current in shortcuts) current
        else AppDestination.MORE.takeIf { current in allowed && it in shortcuts }
    }

    val groups = listOf(
        ModuleGroup(R.string.menu_inicio, listOf(AppDestination.DASHBOARD)),
        ModuleGroup(R.string.menu_comercial, listOf(AppDestination.CLIENTES, AppDestination.PROVEEDORES,
            AppDestination.CONTACTOS, AppDestination.PRESUPUESTOS, AppDestination.PEDIDOS,
            AppDestination.ALBARANES, AppDestination.FACTURAS)),
        ModuleGroup(R.string.menu_obras, listOf(AppDestination.OBRAS, AppDestination.OBSERVACIONES, AppDestination.DOCUMENTOS)),
        ModuleGroup(R.string.menu_personal, listOf(AppDestination.EMPLEADOS, AppDestination.AUSENCIAS)),
        ModuleGroup(R.string.menu_tesoreria, listOf(AppDestination.COBROS, AppDestination.PAGOS,
            AppDestination.VENCIMIENTOS, AppDestination.TESORERIA)),
        ModuleGroup(R.string.menu_analisis, listOf(AppDestination.INFORMES, AppDestination.GRAFICOS)),
        ModuleGroup(R.string.menu_usuario, listOf(AppDestination.PROFILE, AppDestination.SETTINGS))
    )
}
