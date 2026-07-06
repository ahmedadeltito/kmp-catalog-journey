package com.ahmedadeltito.catalog.toggles.api

/**
 * The registry of every toggle this app knows about. Adding a toggle means:
 *   1. Adding a `val` here.
 *   2. Reading it via `toggles.isEnabled(CatalogToggles.MyToggle)` at the point of use.
 *   3. Overriding its value in `local.properties` (dev) or the remote backend (prod).
 *
 * Every toggle lives on this object — no scattered top-level constants. That means:
 *   * A grep for `CatalogToggles.` produces a complete audit of what's flagged.
 *   * The remote backend can enumerate them for a dashboard by reflection.
 *   * Removing a stale toggle only fails to compile in one place (where it was defined).
 */
object CatalogToggles {

    /**
     * When true (default), the product repository is wrapped in
     * `RetryingProductRepository` — transient network/server errors get exponential-backoff
     * retries.
     *
     * When false, the retry decorator is left out of the chain. Users see errors immediately.
     *
     * This is the demo toggle for Week 3B: flip it in `local.properties`, reinstall the app,
     * observe the logcat difference in the "ProductRepo" tag. In production this would be
     * wired to remote config so ops can disable retries during an outage.
     */
    val NetworkRetryEnabled: Toggle<Boolean> = Toggle(
        key = "network_retry_enabled",
        defaultValue = true,
        description = "Wrap ProductRepository in the exponential-backoff retry decorator."
    )
}
