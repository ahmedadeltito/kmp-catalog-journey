package com.ahmedadeltito.catalog.data.remote

import com.ahmedadeltito.catalog.domain.error.DomainError
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonEncodingException
import retrofit2.HttpException
import java.io.IOException

/**
 * Turns framework-specific exceptions into `DomainError` variants the UI knows how to render.
 *
 * Placing this in the data layer keeps the "translation to domain" concern local to the
 * adapter — the port and everything above it only ever see `DomainError` on failure.
 */
internal fun Throwable.toDomainError(): DomainError = when (this) {
    is DomainError -> this
    is HttpException -> when (code()) {
        404 -> DomainError.NotFound
        in 500..599 -> DomainError.Server
        else -> DomainError.Unknown(this)
    }
    is JsonDataException,
    is JsonEncodingException -> DomainError.Parsing
    is IOException -> DomainError.Network
    else -> DomainError.Unknown(this)
}
