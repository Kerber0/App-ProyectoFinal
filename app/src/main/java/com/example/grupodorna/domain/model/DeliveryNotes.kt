package com.example.grupodorna.domain.model

import java.math.BigDecimal

enum class DeliveryType { CLIENTE, PROVEEDOR }
data class DeliveryQuery(val companyId: Long, val type: DeliveryType, val page: Int = 0,
    val query: String = "", val sort: String = "id,asc", val state: String = "",
    val thirdId: Long? = null, val invoiceId: Long? = null, val from: String = "", val until: String = "")

fun CompanySession.deliveryTypes(): Set<DeliveryType> {
    if (!canRead("EMPRESA")) return emptySet()
    return DeliveryType.entries.filter { type ->
        when (type) {
            DeliveryType.CLIENTE -> listOf("ALBARANES_CLIENTE", "CLIENTES", "FACTURAS_CLIENTE")
            DeliveryType.PROVEEDOR -> listOf("ALBARANES_PROVEEDOR", "PROVEEDORES", "FACTURAS_PROVEEDOR")
        }.all(::canRead)
    }.toSet()
}
data class DeliveryNoteSummary(val id: Long, val type: DeliveryType, val number: String,
    val date: String, val state: String, val thirdParty: DirectoryEntry, val total: BigDecimal, val invoiceId: Long?)

data class DeliveryNoteDetail(val summary: DeliveryNoteSummary, val subtotal: BigDecimal,
    val discount: BigDecimal, val taxes: BigDecimal)
data class DeliveryNoteLine(val id: Long, val deliveryId: Long, val type: DeliveryType,
    val articleReference: String?, val description: String?, val quantity: BigDecimal,
    val price: BigDecimal, val discount: BigDecimal, val vat: BigDecimal, val amount: BigDecimal?)
