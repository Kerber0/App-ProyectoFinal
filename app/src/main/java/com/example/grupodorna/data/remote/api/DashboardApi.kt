package com.example.grupodorna.data.remote.api

import java.math.BigDecimal
import kotlinx.serialization.*
import kotlinx.serialization.descriptors.*
import kotlinx.serialization.encoding.*
import kotlinx.serialization.json.*
import retrofit2.Response
import retrofit2.http.*

// docs/api/openapi_dorna_api5.json 0.20.5-candidato: DashboardResumen and its referenced totals.
interface DashboardApi {
    @GET("empresas/{empresa}/dashboard")
    suspend fun dashboard(@Path("empresa") company: Long, @Query("desde") from: String,
        @Query("hasta") to: String): Response<DashboardSummaryDto>
}

@Serializable
data class DashboardSummaryDto(val empresaId: Long, val desde: String, val hasta: String,
    val facturacionClientes: DashboardBillingDto, val facturacionProveedores: DashboardBillingDto,
    val cobrosRegistrados: DashboardMovementsDto, val pagosRegistrados: DashboardMovementsDto,
    val obrasTotales: Long, val presupuestosTotales: Long)

@Serializable
data class DashboardBillingDto(val facturas: Long,
    @Serializable(with = DashboardDecimalSerializer::class) val subtotal: BigDecimal,
    @Serializable(with = DashboardDecimalSerializer::class) val descuento: BigDecimal,
    @Serializable(with = DashboardDecimalSerializer::class) val impuestos: BigDecimal,
    @Serializable(with = DashboardDecimalSerializer::class) val total: BigDecimal)

@Serializable
data class DashboardMovementsDto(val movimientos: Long,
    @Serializable(with = DashboardDecimalSerializer::class) val importe: BigDecimal)

object DashboardDecimalSerializer : KSerializer<BigDecimal> {
    override val descriptor = PrimitiveSerialDescriptor("DashboardExactDecimal", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): BigDecimal {
        val primitive = (decoder as? JsonDecoder)?.decodeJsonElement() as? JsonPrimitive
            ?: throw SerializationException("Expected decimal string")
        if (!primitive.isString || !Regex("-?[0-9]+\\.[0-9]{2}").matches(primitive.content))
            throw SerializationException("Invalid exact decimal")
        return primitive.content.toBigDecimal()
    }
    override fun serialize(encoder: Encoder, value: BigDecimal) = encoder.encodeString(value.toPlainString())
}
