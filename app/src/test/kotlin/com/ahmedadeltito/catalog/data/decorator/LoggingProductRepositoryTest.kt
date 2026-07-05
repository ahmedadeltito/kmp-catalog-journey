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
 * pin that: same return value on success, same exception on failure, and every call produces at
 * least one log line.
 */
class LoggingProductRepositoryTest {

    private class RecordingSink : LoggingProductRepository.LogSink {
        val entries = mutableListOf<Pair<String, String>>()
        override fun d(tag: String, message: String) { entries += "d" to message }
        override fun w(tag: String, message: String) { entries += "w" to message }
    }

    @Test
    fun `listProducts returns delegate value and logs one line on success`() = runTest {
        val delegate = FakeProductRepository().withProducts(SampleProducts.All)
        val sink = RecordingSink()
        val repo = LoggingProductRepository(delegate, log = sink)

        val result = repo.listProducts()

        assertThat(result).isEqualTo(SampleProducts.All)
        assertThat(sink.entries).hasSize(1)
        val (level, message) = sink.entries.single()
        assertThat(level).isEqualTo("d")
        assertThat(message).contains("listProducts()")
        assertThat(message).contains("${SampleProducts.All.size} items")
    }

    @Test
    fun `getProduct includes the id in the log line`() = runTest {
        val delegate = FakeProductRepository().withProducts(SampleProducts.All)
        val sink = RecordingSink()
        val repo = LoggingProductRepository(delegate, log = sink)

        repo.getProduct(SampleProducts.Keyboard.id)

        assertThat(sink.entries.single().second).contains(SampleProducts.Keyboard.id.value)
    }

    @Test
    fun `logs a warning and rethrows on failure`() = runTest {
        val delegate = FakeProductRepository().apply { failNextListWith = DomainError.Network }
        val sink = RecordingSink()
        val repo = LoggingProductRepository(delegate, log = sink)

        val error = runCatching { repo.listProducts() }.exceptionOrNull()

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
