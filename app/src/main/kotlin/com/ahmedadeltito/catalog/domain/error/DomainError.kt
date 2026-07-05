package com.ahmedadeltito.catalog.domain.error

/**
 * Errors the domain understands, expressed in terms the UI can react to.
 *
 * Data-layer failures (IOException, HttpException, JSON parse errors, etc.) get **mapped** into
 * one of these before crossing back into the domain — see `NetworkErrorMapper`. That way the
 * domain layer never depends on Retrofit, OkHttp, Room, or any other framework type.
 */
sealed class DomainError : Throwable() {

    /** No connectivity, timeout, DNS failure. Retry usually helps. */
    data object Network : DomainError()

    /** Server returned 5xx. Not the client's fault; retry with backoff. */
    data object Server : DomainError()

    /** The requested resource doesn't exist (404, empty result for a required lookup). */
    data object NotFound : DomainError()

    /** Response body couldn't be parsed. Usually a schema drift — worth logging loudly. */
    data object Parsing : DomainError()

    /** Fallback for anything the domain didn't anticipate. Log it, then show a generic message. */
    data class Unknown(override val cause: Throwable?) : DomainError()
}
