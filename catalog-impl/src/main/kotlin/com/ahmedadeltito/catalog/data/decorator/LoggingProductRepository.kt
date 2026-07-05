package com.ahmedadeltito.catalog.data.decorator

import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.domain.search.SearchQuery

/**
 * Decorator pattern — same interface as the underlying [ProductRepositoryPort], adds behaviour
 * around each call.
 *
 * This one logs the method name, arguments and elapsed time. It doesn't touch the business
 * rules; the underlying repository still owns the actual work. Because the port is what the
 * domain sees, the use cases have no idea whether a real, cached, retrying or logging
 * repository is behind the interface — that's the whole point.
 *
 * Composition order matters:
 *
 *     Retrying(Logging(Real))     ← logs every attempt individually (usually what you want)
 *     Logging(Retrying(Real))     ← logs one aggregate line per successful chain
 *
 * :kernel wires it as `Retrying(Logging(Real))`.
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

    override suspend fun listProducts(): List<Product> =
        timed("listProducts()") { delegate.listProducts() }

    override suspend fun getProduct(id: ProductId): Product =
        timed("getProduct(id=${id.value})") { delegate.getProduct(id) }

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
