package com.example.grupodorna.data.remote.api

import kotlinx.serialization.Serializable
import java.math.BigDecimal
import retrofit2.Response
import retrofit2.http.*

// docs/api/openapi_dorna_api5.json 0.20.5-candidato.
interface WorksApi {
    @POST("empresas/{empresa}/obras/{obra}/observaciones")
    suspend fun createObservation(@Path("empresa") company: Long, @Path("obra") work: Long,
        @Body body: NewObservationDto): Response<WorkObservationDetailDto>
    @PUT("empresas/{empresa}/obras/{obra}/observaciones/{id}/resolucion")
    suspend fun resolveObservation(@Path("empresa") company: Long, @Path("obra") work: Long,
        @Path("id") id: Long, @Body body: ResolveObservationDto): Response<WorkObservationDetailDto>
    @GET("empresas/{empresa}/obras/{obra}/observaciones/{id}")
    suspend fun observation(@Path("empresa") company: Long, @Path("obra") work: Long,
        @Path("id") id: Long): Response<WorkObservationDetailDto>
    @GET("empresas/{empresa}/obras")
    suspend fun list(@Path("empresa") company: Long, @Query("page") page: Int, @Query("size") size: Int,
        @Query("sort") sort: String, @Query("q") query: String?, @Query("estado") state: String?,
        @Query("cliente") client: Long?): Response<DirectoryPageDto<WorkSummaryDto>>
    @GET("empresas/{empresa}/obras/{id}")
    suspend fun detail(@Path("empresa") company: Long, @Path("id") work: Long): Response<WorkDetailDto>
    @GET("empresas/{empresa}/obras/{id}/contactos")
    suspend fun contacts(@Path("empresa") company: Long, @Path("id") work: Long, @Query("page") page: Int,
        @Query("size") size: Int, @Query("sort") sort: String): Response<DirectoryPageDto<WorkContactDto>>
    @GET("empresas/{empresa}/obras/{obra}/contactos/{relacion}")
    suspend fun contact(@Path("empresa") company: Long, @Path("obra") work: Long,
        @Path("relacion") relation: Long): Response<WorkContactDto>
    @GET("empresas/{empresa}/presupuestos")
    suspend fun quotes(@Path("empresa") company: Long, @Query("obra") work: Long, @Query("page") page: Int,
        @Query("size") size: Int, @Query("sort") sort: String): Response<DirectoryPageDto<WorkQuoteDto>>
    @GET("empresas/{empresa}/obras/{obra}/documentos")
    suspend fun documents(@Path("empresa") company: Long, @Path("obra") work: Long, @Query("page") page: Int,
        @Query("size") size: Int, @Query("sort") sort: String): Response<DirectoryPageDto<WorkDocumentDto>>
    @GET("empresas/{empresa}/obras/{obra}/observaciones")
    suspend fun observations(@Path("empresa") company: Long, @Path("obra") work: Long,
        @Query("page") page: Int, @Query("size") size: Int): Response<DirectoryPageDto<WorkObservationDto>>
}
@Serializable data class NewObservationDto(val texto: String) {
    override fun toString() = "NewObservationDto([REDACTED])"
}
@Serializable data class ResolveObservationDto(val resolucion: String) {
    override fun toString() = "ResolveObservationDto([REDACTED])"
}
@Serializable data class WorkSummaryDto(val id: Long, val codigo: String, val titulo: String, val estado: String, val clienteId: Long, val responsableNombre: String? = null)
@Serializable data class WorkCustomerDto(val id: Long, val codigo: String, val nombre: String?)
@Serializable data class WorkDetailDto(val id: Long, val codigo: String, val titulo: String, val descripcion: String?,
    @Serializable(with = DashboardDecimalSerializer::class) val presupuesto: BigDecimal,
    val fechaInicio: String?, val fechaFinPrevista: String?, val fechaFinReal: String?, val estado: String,
    val cliente: WorkCustomerDto, val direccion: ClientAddressDto?,
    val responsableContactoRelacionId: Long? = null, val responsableContactoId: Long? = null, val responsableNombre: String? = null, val responsableRol: String? = null)
@Serializable data class WorkContactDto(val id: Long, val contacto: ClientContactDto, val rol: String)
@Serializable data class WorkQuoteDto(val id: Long, val numero: String, val fecha: String, val estado: String,
    val clienteId: Long, val obraId: Long?, @Serializable(with = DashboardDecimalSerializer::class) val total: BigDecimal)
@Serializable data class WorkDocumentDto(val id: Long, val obraId: Long, val nombre: String, val tipo: String?, val fechaSubida: String)
@Serializable data class WorkObservationDto(val id: Long, val obraId: Long, val autorId: Long, val fechaCreacion: String,
    val estado: String, val resueltoPor: Long?, val fechaResolucion: String?)

@Serializable data class WorkObservationDetailDto(val id: Long, val obraId: Long, val autorId: Long,
    val fechaCreacion: String, val estado: String, val resueltoPor: Long?, val fechaResolucion: String?,
    val texto: String, val resolucion: String?)
