package com.example.grupodorna.core.network

import com.example.grupodorna.core.error.NetworkError

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data object NoContent : ApiResult<Nothing>
    data class Failure(val error: NetworkError) : ApiResult<Nothing>
}
