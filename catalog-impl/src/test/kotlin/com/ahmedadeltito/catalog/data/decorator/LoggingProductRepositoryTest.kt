package com.ahmedadeltito.catalog.data.decorator

import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.search.SearchQuery
import com.ahmedadeltito.catalog.testing.FakeProductRepository
import com.ahmedadeltito.catalog.testing.SampleProducts
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * The Logging decorator has one interesting property: it must not alter behaviour. Tests here
 * pin that: same return value on success, same exception on failure, and every side-effecty
 * call produces at least one log line.
 *
 * ### Week 4 note
 *
 * `observeProducts()` and `observeProduct(id)` are pass-through — the decorator no longer
 * logs Flow subscriptions (they happen on every UI mount, would drown out the signal).
 * We only test the logged surface: `refreshProducts`, `refreshProduct`, `searchProducts`.
 */
class LoggingProductRepositoryTest {

    private class RecordingSink : LogSink {
        val entries = mutableListOf<Pair<String, String>>()
        override fun d(tag: String, message: String) { entries += "d" to message }
        override fun w(tag: String, message: String) { entries += "w" to message }
    }

    @Test
    fun `refreshProducts succeeds silently and logs one line`() = runTest {
        val delegate = FakeProductRepository().withProducts(SampleProducts.All)
        val sink = RecordingSink()
        val repo = LoggingProductRepository(delegate, log = sink)

        repo.refreshProducts()

        assertThat(sink.entries).hasSize(1)
        val (level, message) = sink.entries.single()
        assertThat(level).isEqualTo("d")
        assertThat(message).contains("refreshProducts()")
    }

    @Test
    fun `refreshProduct includes the id in the log line`() = runTest {
        val delegate = FakeProductRepository().withProducts(SampleProducts.All)
        val sink = RecordingSink()
        val repo = LoggingProductRepository(delegate, log = sink)

        repo.refreshProduct(SampleProducts.Keyboard.id)

        assertThat(sink.entries.single().second).contains(SampleProducts.Keyboard.id.value)
    }

    @Test
    fun `logs a warning and rethrows on failure`() = runTest {
        val delegate = FakeProductRepository().apply { failNextRefreshWith = DomainError.Network }
        val sink = RecordingSink()
        val repo = LoggingProductRepository(delegate, log = sink)

        val error = runCatching { repo.refreshProducts() }.exceptionOrNull()

        assertThat(error).isInstanceOf(DomainError.Network::class.java)
        val (level, message) = sink.entries.single()
        assertThat(level).isEqualTo("w")
        assertThat(message).contains("threw")
        assertThat(message).contains("Network")
    }

    @Test
    fun `searchProducts logs the query and forwards to the delegate`() = runTest {
        val delegate = FakeProductRepository().withProducts(SampleProducts.All)
        val sink = RecordingSink()
        val repo = LoggingProductRepository(delegate, log = sink)

        val result = repo.searchProducts(SearchQuery.FreeText("keyboard"))

        assertThat(result).hasSize(1)
        assertThat(sink.entries.single().second).contains("searchProducts")
        assertThat(sink.entries.single().second).contains("FreeText")
    }
}
