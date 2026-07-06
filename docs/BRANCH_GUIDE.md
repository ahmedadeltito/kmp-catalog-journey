# Branch Guide

Nine branches, cumulative — each has everything from previous weeks PLUS the current week's concepts. Read this doc top-to-bottom to understand the journey, or jump to any branch below to see the code at that point.

## How to navigate

**Explore a single branch:**
```bash
git checkout week-04-offline-first
./gradlew installDebug
```

**Compare two branches (see the DIFF as the teaching material):**
```bash
git diff week-03b-di-dagger..week-04-offline-first
```
Or on GitHub, open the branch and click the "Compare" button.

**Follow the PRs:**
Every branch has an associated PR (`week-XX → previous-branch`) with a teaching-oriented body: what this teaches, diff summary, linked reference doc, and a "try it yourself" challenge. See the [Pull Requests](https://github.com/ahmedadeltito/kmp-catalog-journey/pulls?q=is%3Apr) tab.

**Tags for quick lookup:**
Every branch also has a git tag (`v1.0-week1`, `v2.0-week2`, etc.) if you prefer detached HEAD reviews.

---

## The 9 branches

### `main` — the starting point

**Ships:** PRD + this branch guide + architecture overview + restdb.io setup guide + AI conventions + LICENSE.
**No code yet.** This is the docs-only starting branch.

**What to read here:**
- `README.md` — the project intro
- `docs/PRD.md` — what we're building and why
- `docs/RESTDB_SETUP.md` — set up your database (10 min)
- `docs/ARCHITECTURE.md` — the target architecture we're building toward

**When you're done reading:** `git checkout week-01-feature-design`.

---

### `week-01-feature-design` — Feature Design Principles

**Adds:** Product List + Product Detail as a **single Android module**.

**What this teaches:** A well-designed feature can exist inside a monolith. Multi-module isn't the ONLY answer — feature design principles apply at any scale.

Structure:
```
app/
├── src/main/kotlin/com/ahmedadeltito/catalog/
│   ├── CatalogApp.kt
│   ├── domain/
│   │   ├── model/Product.kt
│   │   ├── port/ProductRepositoryPort.kt
│   │   └── usecase/ListProductsUseCase.kt, GetProductUseCase.kt
│   ├── data/
│   │   ├── remote/{RestdbProductApiService.kt, ProductDto.kt}
│   │   └── ProductRepository.kt
│   ├── ui/
│   │   ├── theme/
│   │   ├── list/{ProductListScreen.kt, ProductListViewModel.kt, ProductListUiState.kt}
│   │   └── detail/{ProductDetailScreen.kt, ProductDetailViewModel.kt, ProductDetailUiState.kt}
│   └── MainActivity.kt
```

**Key patterns demonstrated:**
- Domain layer with no framework imports
- UDF (`StateFlow<UiState>` + `onIntent(UiIntent)`)
- Constructor injection (manual, no Dagger yet)
- Sealed `UiState` covering Empty / Loading / Loaded / Error
- Unit tests for use cases + view models

**Reference:** `Feature Design Principles — Anatomy of a Production-Ready Feature Module` deck + doc.

**Try it yourself:** Add a "recently viewed" list to Product Detail without breaking the UDF pattern.

---

### `week-02-design-patterns` — Mobile Design Patterns

**Adds:** Search feature + Sort + Filter (Strategy pattern) + State pattern in Product Detail + Factory pattern for API service + Decorator for logging.

**What this teaches:** Design patterns applied to REAL flows. Not textbook memorization — pattern SELECTION based on the problem.

Additions:
- `ui/search/` — new screen with sort/filter controls
- `domain/usecase/SearchProductsUseCase.kt`
- `domain/sort/SortStrategy.kt` (sealed hierarchy: ByPrice, ByRating, ByRelevance)
- `domain/filter/ProductFilter.kt` (sealed: InStockOnly, MinRating)
- `ui/detail/DetailScreenState.kt` (State pattern: Loading, Loaded, Refreshing, Error)
- `data/remote/ApiServiceFactory.kt` (Factory)
- `data/remote/LoggingApiServiceDecorator.kt` (Decorator)

**Reference:** `Mobile Design Patterns — Applied, Not Academic` deck + doc.

**Try it yourself:** Add a "sort by favorite count" strategy. Then add a filter combinator that ANDs multiple filters.

---

### `week-03a-modular-structure` — Modular Structure

**Adds:** Refactor the monolith into **multi-module Gradle project**. No new features — pure restructuring.

New modules:
```
core/
├── network-api/            (ProductApiService interface, DTOs)
├── network-impl/           (Retrofit + OkHttp setup)
├── network-plugin/         (Dagger module — but Dagger arrives in week-03b, pre-wired manually)
├── analytics-api/
├── analytics-impl/
├── logging-api/
├── logging-impl/
└── ...

kernel-api/                 (KernelComponent interface, FeatureRegistration)
kernel-impl/                (KernelComponent implementation)
kernel-plugin/              (kernel Dagger setup)

features/
├── product-catalog-feature/
├── product-catalog-plugin/
├── product-catalog-toggles/
├── search-feature/
├── search-plugin/
└── search-toggles/

app/                        (thin — just the entry point)
```

**Key patterns demonstrated:**
- The 5-suffix taxonomy (-api / -impl / -plugin / -toggles / -feature)
- Additive feature registration (add a feature by adding a module, not editing central code)
- Dependency direction enforced by Gradle
- Version catalog (`libs.versions.toml`) for shared dependency management

**Reference:** `Modular Structure — Designing a Scalable Multi-Module App` deck + doc + `Diagrams — Modular Structure.md`.

**Try it yourself:** Add a `settings-feature` following the same 3-module pattern. Wire it into the bottom nav.

---

### `week-03b-di-dagger` — DI + Dagger

**Adds:** Replaces Week 3A's hand-rolled `KernelContainer` with a Dagger 2 `@Component`. Feature ViewModels register themselves into a shared map — the kernel stops caring about them individually. Introduces the first `-api`/`-impl` pair for feature toggles.

**New modules (11 → 14):**
- `:di-core` — Android library holding `@ViewModelKey` (custom `@MapKey`) and `AppViewModelFactory` (reads the multibinding map)
- `:toggles-api` — pure Kotlin `Toggle<T>` + `Toggles` interface + `CatalogToggles` typed registry
- `:toggles-impl` — pure Kotlin `InMemoryToggles` + `TogglesModule`

**Existing modules that gained Dagger:**
- `:kernel` — `AppComponent` (the one `@Component`) + `LoggingModule`; `KernelContainer` **deleted**
- `:catalog-impl` — `CatalogModule` (decorator-chain via `@Qualifier`, use case bindings, toggle-gated retry)
- `:network-impl` — `NetworkModule` binds `ServiceFactory` to Retrofit
- `:feature-list` / `:feature-search` — VMs get `@Inject constructor`, one-liner `FeatureModule` binds them into the shared map
- `:feature-detail` — VM uses `@AssistedInject` for the runtime `productId` (nav arg)
- `:app` — `CatalogApp` builds `DaggerAppComponent`; `AppNavigation` uses `AppViewModelFactory`

**Key patterns demonstrated:**
- Constructor injection (`@Inject constructor(...)`) for feature ViewModels
- `@Binds` vs `@Provides` — `@Binds` for pure interface→impl (one-liner), `@Provides` when the body has real work
- `@Qualifier` for typed disambiguation of same-type bindings (`@Real` vs `@Logged` `ProductRepositoryPort`)
- Multibindings — `@IntoMap` + `@ViewModelKey(VM::class)` — this is the plugin pattern for VMs
- `@AssistedInject` + `@AssistedFactory` — VMs that need runtime args (e.g. `productId`)
- `@BindsInstance` in `@Component.Factory` for runtime values (`HttpClientConfig`, `ToggleOverrides`)
- `@Singleton` scope (the only scope this week) — custom scopes wait for the pain to justify them
- Keeping `:catalog-api` **Dagger-free** — use cases stay plain Kotlin, `CatalogModule` provides them

**Reference:** `Dependency Injection & Dagger — DI in a Plugin Architecture` deck + `Dependency Boundaries` doc + `Diagrams — DI & Dagger.md`.

**Try it yourself:** Add a `:feature-trending` module with `TrendingViewModel @Inject constructor(...)` + `TrendingFeatureModule` binding it via `@IntoMap @ViewModelKey`. Add one line to `AppComponent(modules = [..., TrendingFeatureModule::class])`. Confirm you never touched a factory method in `:kernel`.

---

### `week-04-offline-first` — Offline-First Data

**Adds:** Favorites feature + Room caching + reactive `Flow`-based cache + optimistic writes with rollback + WorkManager for durable background sync.

**New modules (14 → 17):**
- `:storage-api` — pure Kotlin `ProductCache` + `FavoriteCache` ports (Flow-based reads + suspend writes) + `SyncState` enum
- `:storage-impl` — Android library holding Room (entities, DAOs, `CatalogDatabase`, mappers), `RoomProductCache`, `RoomFavoriteCache`, `Clock` fun interface, and `StorageModule`
- `:feature-favorites` — Favorites screen + `FavoritesViewModel` + `FavoritesFeatureModule` (same shape as `:feature-list`)

**Existing modules that changed:**
- `:catalog-api` — `ProductRepositoryPort` reshaped from suspend to `Flow`-based reads + explicit refresh; new `FavoriteRepositoryPort`, `SyncScheduler`, `FavoriteSyncGateway` ports; new `ProductListItem` domain model; six new use cases (`ObserveProductListUseCase`, `ObserveProductDetailUseCase`, `ObserveFavoriteProductsUseCase`, `RefreshProductsUseCase`, `RefreshProductUseCase`, `ToggleFavoriteUseCase`); old `ListProductsUseCase`/`GetProductUseCase` deleted
- `:catalog-impl` — `ProductRepository` refactored to cache-first (reads from cache, writes on refresh); new `FavoriteRepository` (optimistic write + schedule sync); new `FavoriteSyncGatewayImpl`; `CatalogModule` updated with the new wiring
- `:kernel` — `WorkManagerSyncScheduler` (implements `SyncScheduler` port) + `SyncFavoriteWorker` + `ReconcileFavoritesWorker` + `CatalogWorkerFactory` (all `@AssistedInject`-ed via Dagger) + `SyncModule` binding the scheduler port; `AppComponent` gains `context: Context` via `@BindsInstance` and exposes `workerFactory()` + `syncScheduler()`
- `:feature-list` / `:feature-detail` — reactive rewrite: observe cache flow + trigger refresh; new heart icon on rows / in top bar; `Loaded` state now carries `ProductListItem` + `isRefreshing`
- `:feature-search` — uses cache snapshot for search (no network round-trip); returns `ProductListItem` so results show favorite state
- `:ui-common` — new shared `ProductRow` composable reused by List / Search / Favorites
- `:app` — new `Favorites` bottom tab; `CatalogApp` implements `Configuration.Provider` for the custom Dagger-backed `WorkerFactory`; manifest disables `WorkManagerInitializer` (`tools:node="remove"`); cold start calls `scheduleReconcileAll()` for pending favorites

**Key patterns demonstrated:**
- Cache as source of truth — every screen observes `Flow` from Room, refresh is an explicit trigger
- Ports & adapters at the storage boundary — `:storage-api` (contracts) vs `:storage-impl` (Room)
- Domain vs. persistence models — dedicated `ProductEntity` / `FavoriteEntity` + mappers keep Room out of the domain
- Optimistic writes with rollback — local mutation is durable → WorkManager schedules background sync → worker rolls back on terminal failure
- Reactive `combine(products, favorites)` at the use case layer — joins two independent streams into `ProductListItem`
- `@AssistedInject` for `CoroutineWorker`s + custom `WorkerFactory` bridging Dagger and WorkManager
- Deterministic time via a `Clock` fun interface — `cachedAt` assertions stay stable in tests
- Wide-boundary integration tests against an in-memory Room DB (Robolectric)

**Reference:** `Offline-First Done Right — Local-First Data Design, Sync & Background Retry` deck + `Local-First Data Design.md` doc + `Diagrams — Offline-First.md`.

**Try it yourself:** Add a "recently viewed" list backed by a new port + Room table. Wire an optimistic mutation (tap product → row moves to the top instantly) and confirm the UI reacts without a network round-trip.

---

### `week-05-hexagonal-plugin` — Hexagonal + Plugin Architecture

**Adds:** Cart feature (with **cross-feature port to catalog**) + formalises ports & adapters + cross-cutting plugins (Analytics, Deep Links) + contract tests. **Opens with the `-impl` → `-plugin` refactor** that Week 3B deferred.

**New modules (17 → 32):**
- `:plugin-api` — pure Kotlin `KernelPlugin<Dependency, Component>` contract
- `:shared-api` — cross-feature ports: `ProductLookupPort` + `ProductDisplayInfo`
- `:network-plugin`, `:toggles-plugin`, `:storage-plugin`, `:catalog-plugin` — Dagger `@Module`s + `KernelPlugin` objects extracted out of the `-impl` modules
- `:feature-list-plugin`, `:feature-detail-plugin`, `:feature-search-plugin`, `:feature-favorites-plugin`, `:feature-cart-plugin` — feature Dagger modules + cross-feature adapters (e.g. `CartRepository`, `CartDeepLinkHandler`)
- `:feature-cart` — Cart screen: `CartScreen`, `CartViewModel`, `CartRepositoryPort`, `CartSnapshot`, `CartRow`
- `:analytics-api` + `:analytics-plugin` — `AnalyticsSink` + `AnalyticsEvent` + `@IntoSet` fan-out sink
- `:deep-links-api` + `:deep-links-plugin` — `DeepLinkDispatcher` + `@IntoMap<String, DeepLinkHandler>`

**Refactor (landed alongside the new features):**
- Every `-impl` module (`:network-impl`, `:toggles-impl`, `:storage-impl`, `:catalog-impl`) becomes **Dagger-free** — no `@Inject constructor`, no `@Singleton`, no `dagger.*` imports. Adapters are plain classes; the `-plugin` module does manual construction in `@Provides`.
- Every `*FeatureModule.kt` (Dagger `@Module` for a feature ViewModel) moves out of `:feature-*` into `:feature-*-plugin`. Features are now pure UI + ViewModel.
- `:kernel/AppComponent.modules` swapped from `-impl` modules to `-plugin` modules; new `analyticsSink()` + `deepLinkDispatcher()` accessors.

**New in the storage layer:**
- `CartCache` + `CartLine` + `CartEntity` + `CartDao` — Room persistence for the cart, DB schema bumped to v2.
- `InMemoryProductCache` + `InMemoryFavoriteCache` in `:testing` — second implementations of the storage ports, useful for tests and previews.

**Cross-feature story (Cart ↔ Catalog):**
- Cart depends on `:shared-api`'s `ProductLookupPort`, never on `:catalog-api`.
- `:catalog-plugin` provides a `ProductLookupAdapter` that projects catalog `Product`s to `ProductDisplayInfo`.
- `:feature-cart-plugin` provides a `CartRepository` that joins `CartCache` (storage) + `ProductLookupPort` (cross-feature) into the feature-owned `CartRepositoryPort`.
- Zero direct feature-to-feature dependencies.

**App shell changes:**
- New Cart bottom tab in `:app`.
- `MainActivity` resolves the launching URI via `DeepLinkDispatcher` and passes an `initialRoute` to `AppNavigation`.
- Every route change logs an `AnalyticsEvent.ScreenViewed` via the injected `AnalyticsSink`.

**Testing story:**
- 63 new tests (170 total, up from 107).
- Abstract contract tests: `ProductCacheContract` + `FavoriteCacheContract` in `:testing`. Two subclasses each — Room (under Robolectric) + InMemory. Same tests, two impls, proves the port really is a port.
- Cross-cutting concerns: `FanOutAnalyticsSinkTest`, `MapBackedDeepLinkDispatcherTest`.
- Cart: `CartViewModelTest`, `CartRepositoryTest`, `ProductLookupAdapterTest`.

**Key patterns demonstrated:**
- The `-impl` → `-plugin` split — Dagger stays out of pure adapters, DI wiring lives in its own module.
- The `KernelPlugin<Dep, Component>` contract — a uniform plugin shape for every core library, JVM-friendly.
- Cross-feature communication ONLY through shared-api ports (never direct feature-to-feature import).
- Projection at the port (`ProductDisplayInfo` vs. `Product`) — features only get the fields they actually need.
- Cross-cutting concerns via multibindings: `@IntoSet<AnalyticsSink>` fan-out and `@IntoMap<String, DeepLinkHandler>` routing.
- Contract tests: same abstract test class runs against InMemory AND Room implementations.
- Feature-owned ports for feature-owned concerns (`CartRepositoryPort` lives inside `:feature-cart`).

**Reference:** `Hexagonal & Plugin Architecture — Ports, Adapters & Replaceable Implementations` deck + doc + `Diagrams — Hexagonal & Plugin Architecture.md`.

**Try it yourself:** Add a `notifications-plugin` that contributes to `AnalyticsSink` via `@IntoSet` and shows an in-app toast for a subset of events. Or: add a second `ProductLookupPort` impl (say, a memory-only preview one) and swap it in via `:kernel` — the feature layer notices nothing.

---

### `week-06-kmp-adoption` — KMP Adoption

**Adds:** Extract `product-catalog-shared` KMP module — domain models, use cases, port interfaces, ViewModels all move to `commonMain`.

Changes:
- New `product-catalog-shared/` module with `commonMain` + `androidMain` + `iosMain` source sets
- Ktor replaces Retrofit (KMP-friendly HTTP)
- SQLDelight replaces Room (in shared module — Room stays for pure-Android features)
- kotlinx.serialization replaces Moshi
- Kermit replaces Timber
- Android-side wiring stays largely the same — features now import from the shared module
- iOS framework build: `./gradlew :product-catalog-shared:linkPodReleaseFrameworkIosSimulatorArm64` succeeds
- CocoaPods podspec published for iOS consumption

**Key patterns demonstrated:**
- What moves to `commonMain` (pure Kotlin, use cases, ports, ViewModels)
- What stays platform (framework adapters — Room stays Android-only in some features)
- Interface injection > `expect / actual` for testable platform behavior
- `commonTest` uses `kotlin.test` for multi-platform test coverage
- Library swaps at the KMP boundary (Retrofit → Ktor, Room → SQLDelight)

**Reference:** `KMP Adoption — Sharing Business Logic Across Platforms` deck + doc + `Diagrams — KMP Adoption.md`.

**Try it yourself:** Extract the `favorites-feature` domain into the shared module. Keep the Android-specific WorkManager sync in `androidMain`.

---

### `week-07-cmp-full-stack` — Compose Multiplatform + iOS Shell

**Adds:** ProductList + ProductDetail Composables move to `commonMain`. iOS gets a SwiftUI shell that hosts them via `ComposeUIViewController`. Profile feature is added — native SwiftUI on iOS to demonstrate the hybrid pattern.

Changes:
- `ProductListScreen` and `ProductDetailScreen` move to `product-catalog-shared/src/commonMain/kotlin/...`
- New `iosApp/` folder — a minimal Xcode project with SwiftUI + `ComposeUIViewController`
- New `features/profile-feature/` — Android-side Compose implementation
- Native iOS `ProfileView.swift` in `iosApp/` — the hybrid demo
- Bottom nav on both platforms — 4 tabs (Home, Search, Favorites, Cart) + Profile

**Key patterns demonstrated:**
- Full-stack mobile — one shared UI codebase running on Android AND iOS
- Skia rendering on iOS via CMP
- `ComposeUIViewController` → `UIViewControllerRepresentable` bridging
- Hybrid CMP adoption — some features shared Compose, some native SwiftUI
- Xcode build phases integrating Kotlin framework

**Reference:** `Compose Multiplatform — Shared UI with iOS Minimal Implementation` deck + doc + `Diagrams — Compose Multiplatform.md`.

**Try it yourself:** Add a settings screen. Ship it as shared Compose on Android but native SwiftUI on iOS.

---

### `week-09-testing` — Comprehensive Testing

**Adds:** Full test pyramid across every feature. Explicit demonstration of unit + integration + snapshot + contract + wide-boundary + KMP commonTest.

New:
- Every feature has its 4 states covered by snapshots
- `TestKernelComponent` has full assertion hooks (`spyAnalytics`, `fakeApi`, `capturedWorkRequests`)
- Contract tests for every port with ≥2 implementations
- Property-based tests (Kotest) for mappers and pricing logic
- CI workflow with tiered runs (`.github/workflows/`)
- Roborazzi baseline PNGs committed
- Flaky-test tracker script

**Key patterns demonstrated:**
- The full testing pyramid ratio: many unit / substantial integration / snapshot per screen / contract per port / few e2e
- Snapshot testing four states per screen
- Contract test pattern (fake + real satisfying same abstract test)
- Wide-boundary integration tests as executable documentation
- CI tiering (pre-commit → PR tier 1 → PR tier 2 → nightly → release)

**Reference:** `Testing Strategies — Building a Test Suite That Proves Confidence` deck + `Testing Strategies_ From Unit to Wide-Boundary.md` doc + `Diagrams — Testing Strategies.md`.

**Try it yourself:** Take a feature you added in the earlier "try it yourself" prompts and write its full test pyramid.

---

## How the PRs are structured

Every branch merges into the previous week's branch (not into main). This preserves the diff as teaching material.

Each PR body has:

```markdown
## What this teaches
[1-paragraph explanation of the week's concept]

## Diff summary
- Added: N files, X lines
- Modified: N files, X lines
- Removed: N files, X lines
- Key changes: [bulleted list of the important stuff]

## Reference material
- Deck: [link to Google Slides]
- Doc: [link to .md file in course workspace]
- Diagrams: [link to Mermaid diagrams doc]

## Try it yourself
[The homework prompt — a specific extension a student can attempt before comparing to my solution]

## What's next
[1-2 sentences on what week-XX+1 will add]
```

---

## Contributing to the sample app

- **Bug reports:** open an issue with the branch name and reproduction steps.
- **Improvements:** open a PR against the SPECIFIC BRANCH you're improving, not main.
- **New week ideas:** open a discussion first — additional weeks (Testing was Week 9, added later) may follow the same numbered pattern.

---

## Quick reference — commands

```bash
# List all branches
git branch -a

# Check out a specific week
git checkout week-04-offline-first

# See what changed from the previous week
git diff week-03b-di-dagger..HEAD

# See only file paths that changed
git diff --stat week-03b-di-dagger..HEAD

# Run the app
./gradlew installDebug

# Run all tests
./gradlew test

# Run snapshot tests (from Week 9)
./gradlew verifyRoborazziDebug

# Regenerate snapshot baselines (after intentional UI change)
./gradlew recordRoborazziDebug

# Build the iOS framework (from Week 6 onwards)
./gradlew :product-catalog-shared:linkPodReleaseFrameworkIosSimulatorArm64
```

---

*See you in the code.*
