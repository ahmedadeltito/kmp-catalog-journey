package com.ahmedadeltito.catalog.network.impl

import okhttp3.Interceptor
import okhttp3.Response

/**
 * OkHttp interceptor that stamps the `x-apikey` header restdb.io expects onto every request.
 * Adding a new endpoint anywhere in :catalog-impl never has to think about auth again.
 */
internal class ApiKeyInterceptor(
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
