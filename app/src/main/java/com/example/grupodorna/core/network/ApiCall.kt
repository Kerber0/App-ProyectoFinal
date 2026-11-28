package com.example.grupodorna.core.network

import com.example.grupodorna.core.error.NetworkError
import kotlinx.coroutines.CancellationException
import retrofit2.Response

internal suspend fun <T : Any> apiCall(request: suspend () -> Response<T>): ApiResult<T> = try {
    val response = request()
    when {
        !response.isSuccessful -> {
            response.errorBody()?.close()
            ApiResult.Failure(NetworkErrorMapper.fromHttpStatus(response.code()).copy(
                retryAfterSeconds = response.headers()["Retry-After"]?.toLongOrNull()?.takeIf { it > 0 }
            ))
        }
        response.code() == 204 || response.code() == 205 -> ApiResult.NoContent
        else -> response.body()?.let { ApiResult.Success(it) }
            ?: ApiResult.Failure(NetworkError(NetworkError.Kind.INVALID_RESPONSE))
    }
} catch (exception: CancellationException) {
    throw exception
} catch (exception: Exception) {
    ApiResult.Failure(NetworkErrorMapper.fromException(exception))
}
