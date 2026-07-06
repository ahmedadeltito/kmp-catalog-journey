package com.ahmedadeltito.catalog.domain.usecase

import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort

/**
 * Explicit "go hit the network" trigger for the product catalog.
 *
 * ### Why this is a separate use case, not a repository method call
 *
 * Two reasons:
 *   1. **Uniform ViewModel interface.** Screens deal with use cases, not repositories. If
 *      one screen wanted to call `repository.refreshProducts()` directly, we'd have a
 *      knowledge leak — the ViewModel would need to understand which port to talk to.
 *   2. **Future policy.** This is the natural home for smarter refresh logic — TTL checks,
 *      "don't refresh if we did within the last 30s", rate limiting. All of that goes here
 *      without ViewModels ever noticing.
 *
 * Throws `DomainError` on failure; callers decide whether to show an error UI or fall
 * through silently (cached data still visible).
 */
class RefreshProductsUseCase(
    private val repository: ProductRepositoryPort
) {
    suspend operator fun invoke() {
        repository.refreshProducts()
    }
}
