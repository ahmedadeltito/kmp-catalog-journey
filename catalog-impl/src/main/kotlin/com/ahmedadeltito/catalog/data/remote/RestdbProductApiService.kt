package com.ahmedadeltito.catalog.data.remote

import com.ahmedadeltito.catalog.data.remote.dto.ProductDto
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * Retrofit-facing contract for the restdb.io Products collection.
 *
 * Restdb URL shape:
 *   GET  {baseUrl}/products                      -> list
 *   GET  {baseUrl}/products/{id}                 -> single
 *
 * Auth is added by the `RestdbAuthInterceptor`, not on individual endpoints, so every future
 * endpoint we add here gets the api-key header for free.
 */
interface RestdbProductApiService {

    @GET("products")
    suspend fun listProducts(): List<ProductDto>

    @GET("products/{id}")
    suspend fun getProduct(@Path("id") id: String): ProductDto
}
