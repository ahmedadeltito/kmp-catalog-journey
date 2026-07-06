package com.ahmedadeltito.catalog.data.di

import com.ahmedadeltito.catalog.data.ProductRepository
import com.ahmedadeltito.catalog.data.decorator.LoggingProductRepository
import com.ahmedadeltito.catalog.data.decorator.RetryPolicy
import com.ahmedadeltito.catalog.data.decorator.RetryingProductRepository
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.domain.usecase.GetProductUseCase
import com.ahmedadeltito.catalog.domain.usecase.ListProductsUseCase
import com.ahmedadeltito.catalog.domain.usecase.SearchProductsUseCase
import com.ahmedadeltito.catalog.toggles.api.CatalogToggles
import com.ahmedadeltito.catalog.toggles.api.Toggles
import com.ahmedadeltito.catalog.toggles.api.isEnabled
import dagger.Module
import dagger.Provides
import javax.inject.Qualifier
import javax.inject.Singleton

/**
 * How the decorator chain gets composed under Dagger. Two things to notice:
 *
 *  1. `@Qualifier`-annotated `@Provides` methods build each layer of the chain individually.
 *     `@Real` is the raw restdb-backed repository; `@Logged` is that wrapped in logging. The
 *     unqualified `ProductRepositoryPort` binding is whichever decoration the toggle asks for.
 *
 *  2. The Retry toggle is applied at graph construction time. Flipping
 *     `CatalogToggles.NetworkRetryEnabled` in `local.properties` and reinstalling produces a
 *     visibly different logcat trace on network failures — no `if` in production code paths,
 *     the wiring itself changes shape.
 *
 * Constant reminders in code review:
 *   * `@Singleton` on every `@Provides` here. There's exactly one repository chain per app.
 *   * The order — Retrying(Logging(Real)) — matters. Retry sits outermost so each attempt gets
 *     its own log line; flipping the order would collapse all retries into one aggregate.
 */
@Module
object CatalogModule {

    /** The raw adapter — talks straight to restdb, no decoration. */
    @Provides
    @Singleton
    @Real
    fun provideRealRepository(repository: ProductRepository): ProductRepositoryPort = repository

    /** [Real] wrapped in logging. Every call gets a `ProductRepo` logcat entry. */
    @Provides
    @Singleton
    @Logged
    fun provideLoggedRepository(
        @Real real: ProductRepositoryPort,
        log: com.ahmedadeltito.catalog.data.decorator.LogSink
    ): ProductRepositoryPort = LoggingProductRepository(delegate = real, log = log)

    /**
     * The one binding downstream code injects. When retry is enabled (default), returns
     * `Retrying(Logged(Real))`. When disabled, returns `Logged(Real)` — the retry decorator
     * simply isn't in the chain, no runtime `if` needed anywhere else.
     */
    @Provides
    @Singleton
    fun provideProductRepository(
        @Logged logged: ProductRepositoryPort,
        toggles: Toggles
    ): ProductRepositoryPort =
        if (toggles.isEnabled(CatalogToggles.NetworkRetryEnabled)) {
            RetryingProductRepository(delegate = logged, policy = RetryPolicy())
        } else {
            logged
        }

    // -----------------------------------------------------------------------------------------
    // Use cases
    // -----------------------------------------------------------------------------------------
    // Use cases live in :catalog-api (pure Kotlin, no Dagger). Providing them here is what
    // keeps the domain module framework-free while still letting Dagger construct them and
    // inject them into ViewModels. New use cases = one @Provides line. Cheap.

    @Provides
    @Singleton
    fun provideListProductsUseCase(
        repository: ProductRepositoryPort
    ): ListProductsUseCase = ListProductsUseCase(repository)

    @Provides
    @Singleton
    fun provideGetProductUseCase(
        repository: ProductRepositoryPort
    ): GetProductUseCase = GetProductUseCase(repository)

    @Provides
    @Singleton
    fun provideSearchProductsUseCase(
        repository: ProductRepositoryPort
    ): SearchProductsUseCase = SearchProductsUseCase(repository)

    /** Qualifier for the raw, undecorated repository. Never injected outside this module. */
    @Qualifier
    @Retention(AnnotationRetention.RUNTIME)
    annotation class Real

    /** Qualifier for the logging-decorated layer. Never injected outside this module. */
    @Qualifier
    @Retention(AnnotationRetention.RUNTIME)
    annotation class Logged
}
