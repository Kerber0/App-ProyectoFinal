package com.example.grupodorna.navigation

import androidx.annotation.StringRes
import com.example.grupodorna.R

enum class AppDestination(val route: String, @param:StringRes val titleRes: Int) {
    SPLASH("splash", R.string.app_name),
    LOGIN("login", R.string.nav_login),
    DASHBOARD("dashboard", R.string.nav_dashboard),
    MORE("mas", R.string.nav_more),
    CONTACTOS("contactos", R.string.nav_contactos),
    OBSERVACIONES("observaciones", R.string.nav_observaciones),
    AUSENCIAS("ausencias", R.string.nav_ausencias),
    COBROS("cobros", R.string.nav_cobros),
    PAGOS("pagos", R.string.nav_pagos),
    VENCIMIENTOS("vencimientos", R.string.nav_vencimientos),
    GRAFICOS("graficos", R.string.nav_graficos),
    CLIENTES("clientes", R.string.nav_clientes),
    PROVEEDORES("proveedores", R.string.nav_proveedores),
    OBRAS("obras", R.string.nav_obras),
    PRESUPUESTOS("presupuestos", R.string.nav_presupuestos),
    PEDIDOS("pedidos", R.string.nav_pedidos),
    ALBARANES("albaranes", R.string.nav_albaranes),
    FACTURAS("facturas", R.string.nav_facturas),
    TESORERIA("tesoreria", R.string.nav_tesoreria),
    EMPLEADOS("empleados", R.string.nav_empleados),
    VEHICULOS("vehiculos", R.string.nav_vehiculos),
    DOCUMENTOS("documentos", R.string.nav_documentos),
    INFORMES("informes", R.string.nav_informes),
    SETTINGS("configuracion", R.string.nav_settings),
    PROFILE("perfil", R.string.nav_profile);

    companion object {
        val modules = entries.filter { it != SPLASH && it != LOGIN && it != DASHBOARD }
    }
}
