# Architecture — Target State

This is the architecture the app converges toward by the final branch. Each branch achieves part of it; by `week-09-testing` all of it is in place.

If you're reading this on `main`, none of the code exists yet — but the diagrams and rules below describe where every branch is heading.

---

## The layered picture

```
                    ┌──────────────────────────────────────┐
                    │  App (Android + iOS entry points)    │
                    │  - MainActivity.kt / iosApp/App.swift │
                    │  - Wires KernelComponent + feature    │
                    │    plugins                            │
                    └──────────────┬───────────────────────┘
                                   ↓
                    ┌──────────────────────────────────────┐
                    │  Kernel (composition root)            │
                    │  - KernelComponent                    │
                    │  - Set<FeatureRegistration>           │
                    │  - Core -api dependencies exposed     │
                    └──────────────┬───────────────────────┘
                                   ↓
        ┌──────────────────────────┼──────────────────────────┐
        ↓                          ↓                          ↓
┌───────────────┐         ┌───────────────┐         ┌───────────────┐
│ Feature       │         │ Feature       │         │ Feature       │
│ -plugin       │         │ -plugin       │         │ -plugin       │
│ (Dagger wire) │         │ (Dagger wire) │         │ (Dagger wire) │
└───────┬───────┘         └───────┬───────┘         └───────┬───────┘
        ↓                         ↓                         ↓
┌───────────────┐         ┌───────────────┐         ┌───────────────┐
│ Feature       │         │ Feature       │         │ Feature       │
│ -feature      │         │ -feature      │         │ -feature      │
│ (UI + domain) │         │ (UI + domain) │         │ (UI + domain) │
└───────┬───────┘         └───────┬───────┘         └───────┬───────┘
        ↓                         ↓                         ↓
        └─────────┬─────────────────────┬──────────────────┘
                  ↓                     ↓
        ┌────────────────┐   ┌────────────────┐
        │ Core lib -api  │   │ Core lib -api  │
        │ (network-api,  │   │ (analytics-api,│
        │  storage-api)  │   │  logging-api)  │
        └────────────────┘   └────────────────┘

  ┌─────────────────────────────────────────────────────────┐
  │  Plugins registered via multibindings — pure additions  │
  │  - analytics-events-plugin                              │
  │  - deep-links-plugin                                    │
  │  - notifications-plugin (optional)                      │
  └─────────────────────────────────────────────────────────┘
```

---

## Module suffix taxonomy

Every module has exactly one suffix. The suffix tells you what's inside and what it can depend on.

| Suffix | Contains | Depends on | Example |
| :---- | :---- | :---- | :---- |
| `-api` | Public interfaces + DTOs | Nothing (leaf) | `network-api` |
| `-impl` | Production implementation | `-api` of same lib | `network-impl` |
| `-plugin` | Dagger `@Module`s + kernel registration | `-api` + `-impl` of same lib + `kernel-api` | `network-plugin` |
| `-toggles` | Feature flag declarations | `-api` of the feature | `product-catalog-toggles` |
| `-feature` | UI + ViewModels + feature-internal domain + data | `-api` modules of dependencies + `kernel-api` | `product-catalog-feature` |

## Dependency direction rules

**Allowed:**
- `App` → any `-plugin` (`network-plugin`, `product-catalog-plugin`, `deep-links-plugin`).
- `Kernel-plugin` → `-api` modules of core libraries.
- `Feature-plugin` → its own `-feature` + `-api` of core libraries + `kernel-api`.
- `Feature-feature` → `-api` of core libraries + `-toggles` of same feature + `kernel-api`.
- `Feature-feature` → `shared-api` (for cross-feature ports only).

**Forbidden:**
- `Feature-feature` → another `Feature-feature` (cross-feature import).
- `Feature-feature` → any `-impl` module (leaking implementation).
- `Feature-feature` → `Feature-plugin` (would create a cycle).
- `Domain` layer → any framework (Retrofit, Room, Compose, Android, kotlinx-coroutines is fine).
- `Kernel` → any `Feature-feature` (kernel is feature-agnostic).

---

## Layer responsibilities inside a `-feature` module

```
<name>-feature/
└── src/{main,commonMain}/kotlin/com/ahmedadeltito/catalog/<name>/
    ├── domain/
    │   ├── model/          Pure Kotlin data classes
    │   ├── port/           Interfaces the feature defines
    │   └── usecase/        Pure Kotlin operations
    ├── data/
    │   ├── remote/         Adapter — talks to network via -api
    │   ├── cache/          Adapter — talks to storage via -api
    │   └── <Name>Repository.kt  Implements the domain port, coordinates data sources
    └── ui/
        ├── theme/          Compose theme
        ├── list/           List screen + VM + UiState
        └── detail/         Detail screen + VM + UiState
```

### Domain layer rules

- Pure Kotlin. Zero framework imports.
- One directory per aggregate: `model/`, `port/`, `usecase/`.
- Ports are interfaces owned by the domain — the feature says what it needs, in domain terms.
- Use cases are single-purpose: `ListProductsUseCase`, `ToggleFavoriteUseCase`. NOT `ProductManager`.
- Domain errors are typed sealed hierarchies, never `Exception("network failure")`.

### Data layer rules

- Adapters implement domain ports using specific technologies.
- Repository coordinates data sources — it's the ONLY thing in `data/` that implements a domain port directly.
- DTOs live next to their adapter. Mappers between DTO ↔ domain model live in the same package.
- No business logic. If it looks like business logic, it belongs in `domain/usecase/`.

### UI layer rules

- Composables render state. Never fetch, compute, or launch coroutines.
- One `StateFlow<UiState>` per screen. All user actions go through `onIntent(UiIntent)`.
- StateFlow for state, SharedFlow for one-shot events (navigation, toasts, errors).
- `UiState` is a sealed hierarchy covering Empty / Loading / Loaded / Error at minimum.

---

## Hexagonal ports (from Week 5)

Two-boundary pattern:

```
domain/port/ProductRepositoryPort           ← what the use case needs
data/ProductRepository                       ← coordinates remote + cache
data/remote/ProductRemoteDataSource          ← "network" as a port
data/cache/ProductCache                      ← "storage" as a port
data/remote/RestdbProductApiService          ← Retrofit/Ktor adapter
data/cache/RoomProductCache                  ← Room adapter
```

**Cross-feature ports** live in a shared `-api` module (`shared-api/`) and let features cooperate without direct dependencies.

Every port with ≥2 implementations (e.g. `FakeProductApiService` + `RestdbProductApiService`) has a **contract test** that both implementations satisfy.

---

## DI shape (from Week 3B)

**Kernel component:**
```kotlin
@Singleton
@Component(modules = [...])
interface KernelComponent {
    fun productApiService(): ProductApiService
    fun analytics(): Analytics
    fun ioDispatcher(): CoroutineDispatcher
    fun featureRegistrations(): Set<@JvmSuppressWildcards FeatureRegistration>
}
```

**Feature component:**
```kotlin
@FeatureScope
@Component(
    dependencies = [ProductCatalogFeatureDependencies::class],
    modules = [ProductCatalogFeatureModule::class],
)
interface ProductCatalogFeatureComponent {
    fun productListViewModel(): ProductListViewModel
    fun productDetailViewModel(): ProductDetailViewModel

    @Component.Factory
    interface Factory {
        fun create(deps: ProductCatalogFeatureDependencies): ProductCatalogFeatureComponent
    }
}
```

**Feature dependencies (explicit contract):**
```kotlin
interface ProductCatalogFeatureDependencies {
    fun productApiService(): ProductApiService
    fun analytics(): Analytics
    fun ioDispatcher(): CoroutineDispatcher
}

object ProductCatalogFeatureDependenciesFactory {
    fun create(kernel: KernelComponent): ProductCatalogFeatureDependencies =
        object : ProductCatalogFeatureDependencies {
            override fun productApiService() = kernel.productApiService()
            override fun analytics() = kernel.analytics()
            override fun ioDispatcher() = kernel.ioDispatcher()
        }
}
```

**Additive feature registration:**
```kotlin
@Module
abstract class FeatureRegistrationsModule {
    @Binds @IntoSet
    abstract fun bindProductCatalog(
        reg: ProductCatalogFeatureRegistration
    ): FeatureRegistration
}
```

Adding a new feature = adding a `@Binds @IntoSet`. Kernel never changes.

---

## Data flow (from Week 4)

**Read (cache-aside):**
```
UI (Composable) → ViewModel.state → UseCase → Repository.observe*() → Cache.observe*()
                                                                          ↑
                                                                          │ emits when cache changes
                                                                          │
                                        Repository.refresh() → Remote.fetch*() → Cache.replaceAll(...)
```

**Write (optimistic):**
```
UI → ViewModel.onIntent(Toggle) → UseCase → Repository.toggle()
                                                    ↓
                                        save original
                                        Cache.put(optimistic) → UI updates instantly
                                        try Remote.setFavorite(...)
                                            ↓ (success)
                                        (done)
                                            ↓ (failure)
                                        Cache.put(original)     ← rollback
                                        errorEvents.emit(...)   ← surface error to UI

                                        In parallel: enqueue SyncFavoriteWorker for durable retry
```

---

## KMP source sets (from Week 6)

```
product-catalog-shared/
├── src/commonMain/       ← pure Kotlin — models, use cases, ports, view models
├── src/androidMain/      ← Android-only adapters (Room, WorkManager wire-ups)
├── src/iosMain/          ← iOS-only adapters (SQLDelight for iOS, Ktor iOS engine)
├── src/commonTest/       ← tests using kotlin.test — run on JVM AND iOS
├── src/androidUnitTest/  ← Android-only tests
└── src/iosTest/          ← iOS-only tests
```

Rule of thumb:
- Pure logic → `commonMain`
- Framework calls → platform source set
- If a class NEEDS platform behavior, extract an interface in `commonMain` and inject the platform implementation.

---

## CMP shape (from Week 7)

```
product-catalog-shared/src/commonMain/kotlin/.../ui/
├── list/ProductListScreen.kt         ← runs on Android + iOS
├── detail/ProductDetailScreen.kt     ← runs on Android + iOS
└── favorites/FavoritesScreen.kt      ← runs on Android + iOS

androidApp/src/main/kotlin/.../
└── MainActivity.kt                    ← hosts shared Composables via setContent

iosApp/iosApp/
├── iOSApp.swift                       ← SwiftUI @main
├── ContentView.swift                  ← SwiftUI TabView
├── SharedComposeView.swift            ← UIViewControllerRepresentable
│                                        wrapping ComposeUIViewController
└── ProfileView.swift                  ← NATIVE SwiftUI (not shared) — hybrid demo
```

The `Profile` feature is deliberately native on iOS to demonstrate hybrid CMP adoption. Every other feature ships as shared Compose.

---

## Testing shape (from Week 9)

```
                              ┌──────────────────────┐
                              │  ~1% end-to-end      │  Android + iOS smoke tests
                              ├──────────────────────┤
                              │  ~4% contract tests  │  fake + real satisfy same suite
                              ├──────────────────────┤
                              │  ~10% snapshot tests │  4 states per screen · Roborazzi
                              ├──────────────────────┤
                              │  ~25% integration    │  wide-boundary · TestKernelComponent
                              ├──────────────────────┤
                              │  ~60% unit tests     │  constructor + fakes · JUnit4/kotlin.test
                              └──────────────────────┘

CI tiers:
- Pre-commit hook (< 30s): lint + affected unit tests
- PR Tier 1 (< 5min): all unit + integration for changed modules
- PR Tier 2 (< 15min): all snapshot + contract
- Nightly (< 60min): everything + slow e2e + property-based
- Release: full matrix + manual smoke
```

---

## Design principles — the one-liners

1. **Stable centers, replaceable edges.** Domain slow, frameworks fast. Protect the slow.
2. **Constructor injection everywhere.** Field injection only in Android framework classes.
3. **Ports over expect/actual.** Interface injection unless there's a real reason.
4. **Cache is source of truth.** UI reads cache, never network.
5. **Additive composition.** Adding a feature = adding a `@Binds @IntoSet`. Kernel never changes.
6. **Testing is design pressure.** Hard to test = design bug. Refactor the code, not the test.

---

*For any topic, see the corresponding course reference doc (enrolled students have full access).*
