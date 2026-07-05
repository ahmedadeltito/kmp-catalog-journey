package com.ahmedadeltito.catalog.data.decorator

import android.util.Log
import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.domain.search.SearchQuery

/**
 * Decorator pattern — same interface as the underlying [ProductRepositoryPort], adds behaviour
 * around each call.
 *
 * This one logs the method name, arguments and elapsed time to logcat. It doesn't touch the
 * business rules; the underlying repository still owns the actual work. Because the port is what
 * the domain sees, the use cases have no idea whether a real, cached, retrying or logging
 * repository is behind the interface — that's the whole point.
 *
 * Composition order matters:
 *
 *     Retrying(Logging(Real))     ← logs every attempt individually (usually what you want)
 *     Logging(Retrying(Real))     ← logs one aggregate line per successful chain
 *
 * We wire it in `AppContainer` as `Retrying(Logging(Real))`.
 */
class LoggingProductRepository(
    private val delegate: ProductRepositoryPort,
    private val log: LogSink = LogSink.Android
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

    /**
     * Seam for tests. Production wires `LogSink.Android`; unit tests inject `LogSink.Recording`
     * to assert what was logged without pulling in Robolectric.
     */
    interface LogSink {
        fun d(tag: String, message: String)
        fun w(tag: String, message: String)

        object Android : LogSink {
            override fun d(tag: String, message: String) { Log.d(tag, message) }
            override fun w(tag: String, message: String) { Log.w(tag, message) }
        }
    }

    companion object {
        private const val TAG = "ProductRepo"
    }
}
