package com.ahmedadeltito.catalog.network.impl

import com.ahmedadeltito.catalog.network.api.HttpClientConfig
import com.ahmedadeltito.catalog.network.api.ServiceFactory
import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Retrofit-backed [ServiceFactory]. Constructs OkHttp + Retrofit once; every `create<T>()`
 * call reuses the same client.
 *
 * The restdb-specific bit (the `x-apikey` header) is an interceptor here rather than
 * `@Header` on every endpoint — new endpoints in :catalog-impl don't have to remember it.
 *
 * Week 5 refactor: no `@Inject constructor`. :network-impl is Dagger-free; the
 * wiring lives in :network-plugin, which builds this class manually inside its
 * `@Provides` method. That keeps the "-impl is a pure adapter" invariant honest.
 */
class RetrofitServiceFactory(
    private val config: HttpClientConfig
) : ServiceFactory {

    // Moshi is instantiated internally — keeping it out of the constructor means downstream
    // modules (:kernel) don't have to put Moshi on their classpath just to build this class.
    private val moshi: Moshi = Moshi.Builder().build()

    private val okHttp: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(ApiKeyInterceptor(config.apiKey))
        .apply {
            if (config.enableLogging) {
                addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
            }
        }
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(config.baseUrl)
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    override fun <T : Any> create(serviceClass: Class<T>): T = retrofit.create(serviceClass)
}
