package com.ahmedadeltito.catalog.kernel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.ahmedadeltito.catalog.data.ProductRepository
import com.ahmedadeltito.catalog.data.decorator.LoggingProductRepository
import com.ahmedadeltito.catalog.data.decorator.RetryPolicy
import com.ahmedadeltito.catalog.data.decorator.RetryingProductRepository
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.domain.usecase.GetProductUseCase
import com.ahmedadeltito.catalog.domain.usecase.ListProductsUseCase
import com.ahmedadeltito.catalog.domain.usecase.SearchProductsUseCase
import com.ahmedadeltito.catalog.network.api.HttpClientConfig
import com.ahmedadeltito.catalog.network.api.ServiceFactory
import com.ahmedadeltito.catalog.network.impl.RetrofitServiceFactory
import com.ahmedadeltito.catalog.ui.detail.ProductDetailViewModel
import com.ahmedadeltito.catalog.ui.list.ProductListViewModel
import com.ahmedadeltito.catalog.ui.search.SearchViewModel

/**
 * Week 3A composition root — moved out of :app and given its own module. Still manual, still
 * explicit, still no Dagger. What changed compared to Week 2's `AppContainer`:
 *
 *  1. Retrofit / OkHttp / Moshi setup is now behind `ServiceFactory` in :network-impl. The
 *     container asks for a service and gets one — it never touches Retrofit itself.
 *
 *  2. `LoggingProductRepository` no longer imports `android.util.Log` (its module is pure
 *     Kotlin now). Android-specific logging is [AndroidLogSink] here in :kernel, injected in.
 *
 *  3. This class is what proves the modularity boundary is real: every `-impl` import above
 *     is a line that would fail to compile in any feature module.
 *
 * All fields are `lazy` so nothing is built until the first screen actually asks for it.
 */
class KernelContainer(
    baseUrl: String,
    apiKey: String,
    enableLogging: Boolean
) {

    // ---- Network graph ----------------------------------------------------------------------
    //
    // Everything Retrofit-shaped lives in :network-impl. We hand it a small config object and
    // get back a `ServiceFactory` — that's the only seam `:catalog-impl` needs.

    private val serviceFactory: ServiceFactory by lazy {
        RetrofitServiceFactory(
            HttpClientConfig(
                baseUrl = baseUrl,
                apiKey = apiKey,
                enableLogging = enableLogging
            )
        )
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
            delegate = LoggingProductRepository(
                delegate = ProductRepository(serviceFactory),
                log = AndroidLogSink
            ),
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
    //
    // Every new feature adds another factory here. Week 3B will replace this pattern with a
    // Dagger multibinding so :kernel stops caring about the specific ViewModel types.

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
