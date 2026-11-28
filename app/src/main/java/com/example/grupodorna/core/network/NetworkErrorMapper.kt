package com.example.grupodorna.core.network

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.error.NetworkError.Kind
import java.io.EOFException
import java.io.IOException
import java.io.InterruptedIOException
import javax.net.ssl.SSLException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

internal class ApiNotConfiguredException : IllegalStateException()

object NetworkErrorMapper {
    fun fromHttpStatus(status: Int): NetworkError = NetworkError(
        kind = when (status) {
            401 -> Kind.UNAUTHORIZED
            403 -> Kind.FORBIDDEN
            404 -> Kind.NOT_FOUND
            429 -> Kind.RATE_LIMITED
            in 500..599 -> Kind.SERVER
            else -> Kind.HTTP
        },
        httpStatus = status
    )

    fun fromException(exception: Exception): NetworkError = when (exception) {
        is CancellationException -> throw exception
        is ApiNotConfiguredException -> NetworkError(Kind.NOT_CONFIGURED)
        is HttpException -> {
            exception.response()?.errorBody()?.close()
            fromHttpStatus(exception.code())
        }
        is SerializationException, is EOFException -> NetworkError(Kind.INVALID_RESPONSE)
        is SSLException -> NetworkError(Kind.TLS)
        is InterruptedIOException -> NetworkError(Kind.TIMEOUT)
        is IOException -> NetworkError(Kind.CONNECTION)
        else -> NetworkError(Kind.UNEXPECTED)
    }
}
