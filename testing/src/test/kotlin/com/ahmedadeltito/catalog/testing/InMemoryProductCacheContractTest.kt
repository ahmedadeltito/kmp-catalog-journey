package com.ahmedadeltito.catalog.testing

import com.ahmedadeltito.catalog.storage.api.ProductCache

/**
 * Runs the [ProductCacheContract] against [InMemoryProductCache]. If this file is red, one
 * of two things is wrong:
 *   * The InMemory impl has silently drifted from the contract.
 *   * A new contract test was added that the InMemory impl doesn't yet satisfy — fix the impl
 *     (unless the test itself is over-specified).
 */
class InMemoryProductCacheContractTest : ProductCacheContract() {
    override fun createCache(): ProductCache = InMemoryProductCache()
}
