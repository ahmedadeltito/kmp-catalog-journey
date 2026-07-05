package com.ahmedadeltito.catalog.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Injects the restdb API key into every request as an `x-apikey` header.
 *
 * Keeping this in an interceptor (rather than a `@Header` param on every method) means:
 *  - New endpoints on `RestdbProductApiService` don't have to remember to add the header.
 *  - Tests using `MockWebServer` don't need to care about auth.
 */
class RestdbAuthInterceptor(
    private val apiKey: String
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .addHeader("x-apikey", apiKey)
            .addHeader("Content-Type", "application/json")
            .build()
        return chain.proceed(request)
    }
}
