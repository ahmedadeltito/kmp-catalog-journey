package com.ahmedadeltito.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.ahmedadeltito.catalog.data.ProductRepository
import com.ahmedadeltito.catalog.data.decorator.LoggingProductRepository
import com.ahmedadeltito.catalog.data.decorator.RetryPolicy
import com.ahmedadeltito.catalog.data.decorator.RetryingProductRepository
import com.ahmedadeltito.catalog.data.remote.RestdbAuthInterceptor
import com.ahmedadeltito.catalog.data.remote.RestdbProductApiService
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.domain.usecase.GetProductUseCase
import com.ahmedadeltito.catalog.domain.usecase.ListProductsUseCase
import com.ahmedadeltito.catalog.domain.usecase.SearchProductsUseCase
import com.ahmedadeltito.catalog.ui.detail.ProductDetailViewModel
import com.ahmedadeltito.catalog.ui.list.ProductListViewModel
import com.ahmedadeltito.catalog.ui.search.SearchViewModel
import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Week 1 composition root — manual, explicit, no Dagger yet.
 *
 * This is deliberately verbose. Every dependency is constructed here, once, and passed by
 * constructor into whoever needs it. The trade-offs (boilerplate, no scoping, no multibindings)
 * are exactly what Week 3B will replace with Dagger. Keeping this container around lets us
 * point at the exact lines that grow painful as the app scales, then show what Dagger does about it.
 *
 * All fields are `lazy` so nothing is built until the first screen actually asks for it.
 */
class AppContainer(
    baseUrl: String,
    apiKey: String,
    enableLogging: Boolean
) {

    // ---- Network graph ----------------------------------------------------------------------

    // Adapters are generated at build time by moshi-kotlin-codegen (KSP), so we can just
    // hand a bare Moshi to Retrofit — no reflection fallback needed.
    private val moshi: Moshi = Moshi.Builder().build()

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(RestdbAuthInterceptor(apiKey))
            .apply {
                if (enableLogging) {
                    addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
                }
            }
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    private val productApi: RestdbProductApiService by lazy {
        retrofit.create(RestdbProductApiService::class.java)
    }

    // ---- Domain graph -----------------------------------------------------------------------

    /**
     * Decorator stack in composition-root order:
     *
     *     Retrying(Logging(Real))
     *
     * Every use case that asks for a [ProductRepositoryPort] gets the outermost decorator —
     * they have no idea (and shouldn't care) that retries or logging exist. Adding a Room
     * cache in Week 4 will slot in as another decorator here, no other file touched.
     */
    private val productRepository: ProductRepositoryPort by lazy {
        RetryingProductRepository(
            delegate = LoggingProductRepository(delegate = ProductRepository(productApi)),
            policy = RetryPolicy()
        )
    }

    private val listProductsUseCase: ListProductsUseCase by lazy {
        ListProductsUseCase(productRepository)
    }

    private val getProductUseCase: GetProductUseCase by lazy {
        GetProductUseCase(productRepository)
    }

    private val searchProductsUseCase: SearchProductsUseCase by lazy {
        SearchProductsUseCase(productRepository)
    }

    // ---- ViewModel factories ----------------------------------------------------------------

    fun productListVmFactory(): ViewModelProvider.Factory = viewModelFactory {
        ProductListViewModel(listProductsUseCase)
    }

    fun productDetailVmFactory(id: ProductId): ViewModelProvider.Factory = viewModelFactory {
        ProductDetailViewModel(productId = id, getProduct = getProductUseCase)
    }

    fun searchVmFactory(): ViewModelProvider.Factory = viewModelFactory {
        SearchViewModel(searchProducts = searchProductsUseCase)
    }
}

/**
 * Tiny helper — a ViewModelProvider.Factory built from a single lambda. Keeps the container
 * readable without dragging in a third-party DI library just to say "call this constructor".
 */
private inline fun <reified VM : ViewModel> viewModelFactory(
    crossinline creator: () -> VM
): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(VM::class.java)) {
            "Unexpected ViewModel class: $modelClass"
        }
        return creator() as T
    }
}
