package com.example.grupodorna.data.remote.api

import kotlinx.serialization.Serializable
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface DocumentsApi {
    @GET("empresas/{empresa}/obras/{obra}/documentos")
    suspend fun workList(@Path("empresa") company: Long, @Path("obra") work: Long,
        @Query("page") page: Int, @Query("size") size: Int, @Query("sort") sort: String,
        @Query("q") query: String?): Response<DirectoryPageDto<WorkDocumentDto>>
    @GET("empresas/{empresa}/documentos/{tipo}/{referencia}")
    suspend fun files(@Path("empresa") company: Long, @Path("tipo") type: String, @Path("referencia") reference: Long,
        @Query("page") page: Int, @Query("size") size: Int): Response<DirectoryPageDto<FileDocumentDto>>
    @GET("empresas/{empresa}/obras/{obra}/documentos/{id}")
    suspend fun workMetadata(@Path("empresa") company: Long, @Path("obra") work: Long, @Path("id") id: Long): Response<WorkDocumentDto>
    @GET("empresas/{empresa}/documentos/{tipo}/{referencia}/{id}")
    suspend fun fileMetadata(@Path("empresa") company: Long, @Path("tipo") type: String,
        @Path("referencia") reference: Long, @Path("id") id: Long): Response<FileDocumentDto>
    @Streaming @Headers("Accept: application/octet-stream")
    @GET("empresas/{empresa}/obras/{obra}/documentos/{id}/contenido")
    suspend fun workContent(@Path("empresa") company: Long, @Path("obra") work: Long, @Path("id") id: Long): Response<ResponseBody>
    @Streaming @Headers("Accept: application/pdf, image/png, image/jpeg")
    @GET("empresas/{empresa}/documentos/{tipo}/{referencia}/{id}/contenido")
    suspend fun fileContent(@Path("empresa") company: Long, @Path("tipo") type: String,
        @Path("referencia") reference: Long, @Path("id") id: Long): Response<ResponseBody>
}
@Serializable data class FileDocumentDto(val id: Long, val nombre: String, val mime: String, val tamano: Long,
    val sha256: String, val autorId: Long, val fecha: String)
