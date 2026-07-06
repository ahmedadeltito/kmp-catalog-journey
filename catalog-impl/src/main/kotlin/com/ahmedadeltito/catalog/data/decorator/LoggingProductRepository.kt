package com.ahmedadeltito.catalog.data.decorator

import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.domain.search.SearchQuery
import kotlinx.coroutines.flow.Flow

/**
 * Decorator pattern — same interface as the underlying [ProductRepositoryPort], adds behaviour
 * around each call.
 *
 * ### Week 4 note on Flow-typed methods
 *
 * `observeProducts()` and `observeProduct(id)` are pass-through — we don't wrap them.
 * Reasons:
 *   * They're called every time the UI subscribes, which is a lot. Logging every subscription
 *     would drown out the interesting signals.
 *   * The interesting network-facing work happens in `refreshProducts()` / `refreshProduct(id)`
 *     / `searchProducts()`, which are still `suspend` and are what we time.
 *
 * The `Retrying(Logging(Real))` composition order still holds — see `CatalogModule`.
 *
 * Note about Android decoupling: this class does **not** know `android.util.Log` exists. It
 * writes to a [LogSink], and :kernel injects the Android-backed implementation. Keeping
 * :catalog-impl free of `android.*` imports is what lets it stay a pure Kotlin/JVM module —
 * so Week 6 can turn it into a KMP `commonMain` module with no rewrite.
 */
class LoggingProductRepository(
    private val delegate: ProductRepositoryPort,
    private val log: LogSink = LogSink.System
) : ProductRepositoryPort {

    // ---- Pass-through reactive reads (no logging on every subscription) --------------------
    override fun observeProducts(): Flow<List<Product>> = delegate.observeProducts()

    override fun observeProduct(id: ProductId): Flow<Product?> = delegate.observeProduct(id)

    // ---- Logged side-effecty operations ----------------------------------------------------
    override suspend fun refreshProducts() =
        timed("refreshProducts()") { delegate.refreshProducts() }

    override suspend fun refreshProduct(id: ProductId) =
        timed("refreshProduct(id=${id.value})") { delegate.refreshProduct(id) }

    override suspend fun searchProducts(query: SearchQuery): List<Product> =
        timed("searchProducts(query=$query)") { delegate.searchProducts(query) }

    private inline fun <T> timed(label: String, block: () -> T): T {
        val start = System.nanoTime()
        return try {
            val result = block()
            val ms = (System.nanoTime() - start) / 1_000_000
            log.d(TAG, "$label → ${resultSummary(result)} in ${ms}ms")
            result
        } catch (t: Throwable) {
            val ms = (System.nanoTime() - start) / 1_000_000
            log.w(TAG, "$label → threw ${t::class.simpleName} in ${ms}ms")
            throw t
        }
    }

    private fun resultSummary(result: Any?): String = when (result) {
        is Collection<*> -> "${result.size} items"
        else -> "ok"
    }

    companion object {
        const val TAG: String = "ProductRepo"
    }
}
