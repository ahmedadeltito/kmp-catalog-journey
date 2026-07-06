package com.ahmedadeltito.catalog.storage.impl

/**
 * Minimal clock abstraction so timestamps written to the cache aren't hard-wired to
 * `System.currentTimeMillis()`. Tests inject a fake clock to make cache assertions
 * deterministic; production wires up the real one via [StorageModule].
 */
fun interface Clock {
    fun nowMillis(): Long
}
