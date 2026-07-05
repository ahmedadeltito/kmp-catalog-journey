package com.ahmedadeltito.catalog.network.api

/**
 * The knobs `:network-impl` needs to build a concrete client. Anything more (interceptors,
 * cache settings, JSON codec choice) is an implementation concern and stays behind the wall.
 */
data class HttpClientConfig(
    val baseUrl: String,
    val apiKey: String,
    val enableLogging: Boolean
) {
    init {
        require(baseUrl.isNotBlank()) { "baseUrl must not be blank" }
        require(baseUrl.endsWith("/")) { "baseUrl must end with '/' (Retrofit convention)" }
    }
}
