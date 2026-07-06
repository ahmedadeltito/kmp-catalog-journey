# Week 5 — Hexagonal Architecture & the Plugin Split

> _"Every module ought to be able to say: 'here is my port, here is my adapter, and everything
> else about me is a private matter'. If it can't say that, it isn't a module — it's a suggestion."_

Week 4 pushed the *data flow* onto solid ground: reactive local cache, optimistic writes,
background sync. Week 5 pushes the *module boundaries* onto solid ground. Every library still
has a pure-Kotlin `-api`, but now the `-impl` is truly minimal (implementations of the port,
nothing else — no Dagger annotations, no wiring) and a new `-plugin` module owns the wiring:
`@Module` classes, plugin objects, cross-adapter bindings.

The pay-off is a codebase where "add a new feature" and "swap out a library" are strictly
additive operations. You never edit an existing module to enable them — you add a new one.
That's what turns "we have a modular app" into "we have a plugin platform".

On top of that reshape, this branch:

- **Adds the Cart feature** — a fifth screen that intentionally sits across two other
  features' data (products + storage) without depending on either directly.
- **Adds cross-cutting analytics + deep-links plugins** — multibinding-driven capabilities
  that every feature can contribute to without any central switch statement.
- **Adds contract tests** for the two caches, running the same test class against Room and an
  in-memory impl to prove the port really is a port.

---

## What changed

Twelve new modules and a coherent renaming of the DI story:

| Module                     | Type                    | Contains                                                                                       |
|----------------------------|-------------------------|------------------------------------------------------------------------------------------------|
| `:plugin-api`              | **Pure Kotlin (JVM)**   | The `KernelPlugin<Dependency, Component>` contract — pure Kotlin so JVM plugins can implement it |
| `:shared-api`              | Pure Kotlin (JVM)       | `ProductLookupPort` + `ProductDisplayInfo` — the cross-feature product projection              |
| `:network-plugin`          | Pure Kotlin (JVM)       | `NetworkModule` (Dagger `@Provides`) + `NetworkPlugin` (KernelPlugin object)                   |
| `:toggles-plugin`          | Pure Kotlin (JVM)       | `TogglesModule` + `TogglesPlugin`                                                              |
| `:storage-plugin`          | Android library         | `StorageModule` (needs `Context` for Room) + `StoragePlugin` + `StorageDependencies`           |
| `:catalog-plugin`          | Pure Kotlin (JVM)       | `CatalogModule` + `CatalogPlugin` + `ProductLookupAdapter` + `CatalogDependencies`             |
| `:feature-list-plugin`     | Android library         | `ListFeatureModule` (ViewModel multibinding) — extracted from `:feature-list`                  |
| `:feature-detail-plugin`   | Android library         | `DetailFeatureModule`                                                                          |
| `:feature-search-plugin`   | Android library         | `SearchFeatureModule`                                                                          |
| `:feature-favorites-plugin`| Android library         | `FavoritesFeatureModule`                                                                       |
| `:feature-cart`            | Android library + Compose | Cart screen: `CartViewModel`, `CartScreen`, `CartRepositoryPort`, `CartSnapshot`, `CartRow`  |
| `:feature-cart-plugin`     | Android library         | `CartFeatureModule` + `CartRepository` (adapter) + `CartDeepLinkHandler`                       |
| `:analytics-api`           | Pure Kotlin (JVM)       | `AnalyticsSink` + `AnalyticsEvent` sealed hierarchy                                            |
| `:analytics-plugin`        | Pure Kotlin (JVM)       | `AnalyticsModule` (`@IntoSet` multibinding + `FanOutAnalyticsSink`)                            |
| `:deep-links-api`          | Pure Kotlin (JVM)       | `DeepLinkHandler`, `DeepLinkUri`, `DeepLinkResult`, `DeepLinkDispatcher`                       |
| `:deep-links-plugin`       | Pure Kotlin (JVM)       | `DeepLinksModule` (`@IntoMap<String, DeepLinkHandler>` + `MapBackedDeepLinkDispatcher`)        |

Existing modules changed:

| Module                | What changed                                                                                                          |
|-----------------------|-----------------------------------------------------------------------------------------------------------------------|
| `:network-impl`       | Dropped `@Inject constructor`, `@Singleton`, and `dagger.*` / `javax.inject.*` deps entirely. `NetworkModule.kt` moved. |
| `:toggles-impl`       | Same as `:network-impl` — pure-Kotlin implementation of the port, zero DI awareness.                                  |
| `:storage-impl`       | Same. `RoomProductCache`, `RoomFavoriteCache`, and the new `RoomCartCache` all constructed manually now.               |
| `:catalog-impl`       | Same. `ProductRepository`, `FavoriteRepository`, `FavoriteSyncGatewayImpl` are plain classes.                          |
| `:feature-*` (list, detail, search, favorites) | Dagger `@Module` moved to sibling `-plugin` module. The feature itself is now pure UI + ViewModel.   |
| `:kernel`             | `AppComponent.modules` swapped from `-impl` modules to `-plugin` modules; new `analyticsSink()` + `deepLinkDispatcher()` accessors. |
| `:app`                | New Cart bottom tab, deep-link resolution in `MainActivity`, `ScreenViewed` analytics on every route change.           |
| `:storage-api`        | Added `CartCache` + `CartLine`. Component interfaces (`ProductCacheComponent`, `FavoriteCacheComponent`) migrated into a single `StorageComponent`. |
| `:testing`            | Added `InMemoryProductCache`, `InMemoryFavoriteCache`, and `ProductCacheContract` + `FavoriteCacheContract` — abstract test classes any impl can subclass. |
| `:catalog-api`        | Cart port lives in the feature itself (`:feature-cart`); catalog stays scoped to the product/favorite domain.          |
| `settings.gradle.kts` | 20 modules → 32 modules.                                                                                              |

**Total: 20 → 32 modules.** Verifiably minimal ceremony per module: most `-plugin` build files
are 30 lines including the standard preamble.

---

## The three concepts this branch teaches

### 1. `-api` / `-impl` / `-plugin` — the three-way split

The refactor formalises what the codebase was already doing loosely: every library speaks in
three roles.

| Role       | What it does                                          | Who depends on it                          | May depend on                          |
|------------|-------------------------------------------------------|--------------------------------------------|----------------------------------------|
| `-api`     | Declares the port (interface + data classes)          | Everything (features, `-impl`, `-plugin`)  | Only other `-api` modules + std lib    |
| `-impl`    | Provides the adapter (Room, Retrofit, in-memory, ...) | Nobody but `-plugin` at wiring time        | Its own `-api` + platform SDKs         |
| `-plugin`  | Wires the adapter into the DI graph                   | `:kernel` (the composition root)           | Its `-api`, its `-impl`, DI framework  |

The critical invariant: **`-impl` modules are Dagger-free.** They import no `@Inject`, no
`@Singleton`, no `@Module`, no `dagger.*`. Their classes are plain constructors that the
`-plugin` calls via manual `@Provides`.

```kotlin
// network-impl/RetrofitServiceFactory.kt — no @Inject, no @Singleton
class RetrofitServiceFactory(private val config: HttpClientConfig) : ServiceFactory { … }

// network-plugin/NetworkModule.kt — Dagger lives here
@Module
object NetworkModule {
    @Provides @Singleton
    fun provideServiceFactory(config: HttpClientConfig): ServiceFactory =
        RetrofitServiceFactory(config)  // ← manual construction
}
```

Why this matters:

- **The `-impl` becomes usable outside Dagger.** Any test can `new RetrofitServiceFactory(config)`
  without adding a Dagger dependency. A future Koin / Anvil / hand-rolled DI swap doesn't
  require re-annotating a single `-impl` class.
- **The DI framework is a concern of the plugin, not the adapter.** You can migrate from
  Dagger to Hilt to Anvil to Metro one plugin at a time. The adapters don't know or care.
- **KMP-friendly.** `commonMain` doesn't run KSP; a pure-Kotlin `-impl` can live in
  `commonMain` while an Android-specific `-plugin` provides Dagger wiring in `androidMain`.

`:catalog-plugin` (JVM) provides the network + catalog wiring; `:storage-plugin` (Android,
needs `Context` for Room) provides storage wiring. The plugin border is where the platform
constraint lives — not the port, not the adapter.

Verify:

```bash
rg -l 'import (dagger|javax\.inject)' network-impl/src/main toggles-impl/src/main \
                                       storage-impl/src/main catalog-impl/src/main
# (empty)
```

### 2. `KernelPlugin<Dependency, Component>` — the plugin contract

Every plugin implements the same shape:

```kotlin
// plugin-api/KernelPlugin.kt
interface KernelPlugin<Dependency, Component> {
    fun getComponent(dependency: Dependency): Component
}
```

- **`Dependency`** — what this plugin needs from the outside world. `NetworkDependencies`
  needs an `HttpClientConfig`. `StorageDependencies` needs an Android `Context`.
  `CatalogDependencies` needs component references from Network + Storage + Toggles.
- **`Component`** — what this plugin exposes back. `NetworkComponent.serviceFactory`,
  `StorageComponent.{productCache, favoriteCache, cartCache}`, `CatalogComponent.{repos, use cases}`.

Composition becomes a straight-line data flow:

```
HttpClientConfig ─► NetworkPlugin  ─► NetworkComponent  ┐
                                                        │
Context          ─► StoragePlugin  ─► StorageComponent  ├─► CatalogPlugin ─► CatalogComponent
                                                        │
Map<String,Any?> ─► TogglesPlugin  ─► TogglesComponent  ┘
```

**Why not just Dagger subcomponents?** Subcomponents couple the whole graph to Dagger. The
plugin contract is a plain Kotlin interface: KMP-compatible, framework-agnostic, and lets
`:catalog-plugin` be a pure-JVM module while `:storage-plugin` is Android-flavoured — both
still implement the same `KernelPlugin` interface. `:kernel` remains the only module that
knows Dagger exists at all.

**Why not use `KernelPlugin.getComponent` at runtime?** In this branch we don't — the
`AppComponent` in `:kernel` still directly lists `-plugin` modules as `@Component` modules.
The `KernelPlugin` object serves as *documentation* + *KMP escape hatch*: on Android we
enjoy Dagger, but the plugin object gives us a Dagger-free construction path when we need
one (a preview build, an integration test, or the future KMP iOS target). See
`NetworkPlugin.getComponent` for the pattern — it manually builds a `NetworkComponent` with
zero Dagger involved.

### 3. Cross-feature communication without cross-feature dependencies

Cart needs product data. The naïve move is to depend on `:catalog-api`. That works for one
feature; by the fourth cross-cutting need (search → catalog, favorites → catalog, cart →
catalog, notifications → catalog) `:catalog-api` becomes an inescapable dependency. Any
change to catalog re-compiles every feature that ever touched it.

Instead, we introduce a **cross-feature port** in `:shared-api`:

```kotlin
// shared-api/ProductLookupPort.kt
interface ProductLookupPort {
    fun observeById(id: String): Flow<ProductDisplayInfo?>
    fun observeByIds(ids: List<String>): Flow<Map<String, ProductDisplayInfo?>>
}

data class ProductDisplayInfo(
    val id: String, val name: String, val priceCents: Int,
    val currency: String, val imageUrl: String?
)
```

- `:feature-cart` depends on `:shared-api` (never on `:catalog-api`).
- `:catalog-plugin` provides a `ProductLookupAdapter` that implements the port over its own
  `ProductRepositoryPort`.
- The two never see each other. `:kernel` composes them at DI time.

```
:feature-cart  ──►  :shared-api  ◄──  :catalog-plugin
                    (port)             (adapter)
```

`ProductDisplayInfo` is deliberately a **projection** — not the full `Product` model. Cart
doesn't care about category, rating, or stock count; it cares about id / name / price /
image. Projecting at the port keeps cart from acquiring a transitive dependency on catalog's
domain surface (adding a field to `Product` doesn't ripple into cart), and gives cart a
natural place to diverge later (a "was $X, now $Y" comparison price, say).

### 4. Cross-cutting concerns as plugins

Analytics and deep-links both have the same shape:

- A single application-wide contract (`AnalyticsSink.log`, `DeepLinkDispatcher.dispatch`).
- Many contributions from many features (each feature can log events; each feature owns
  its own URLs).
- Adding a contribution is *strictly additive* — no editing of the analytics module, no
  editing of a router `when` statement.

Dagger's multibinding is the perfect fit.

**Analytics — `@IntoSet<AnalyticsSink>` + fan-out:**

```kotlin
// analytics-plugin/AnalyticsModule.kt
@Module
object AnalyticsModule {
    @Provides @ElementsIntoSet
    fun provideEmptySinks(): Set<AnalyticsSink> = emptySet()   // bootstrap

    @Provides @Singleton
    fun provideAnalyticsSink(sinks: Set<@JvmSuppressWildcards AnalyticsSink>): AnalyticsSink =
        FanOutAnalyticsSink(sinks = sinks)                     // one call, N destinations
}
```

Any plugin can now contribute a sink:

```kotlin
@Provides @IntoSet
fun provideFirebaseSink(): AnalyticsSink = FirebaseAnalyticsSink(app)
```

The `FanOutAnalyticsSink` swallows individual sink failures — analytics is best-effort by
design. Consumers still see the single `AnalyticsSink` interface, blissfully unaware they're
talking to a fan-out.

**Deep links — `@IntoMap<String, DeepLinkHandler>`:**

```kotlin
// deep-links-plugin/DeepLinksModule.kt
@Module
abstract class DeepLinksModule {
    @Multibinds
    abstract fun handlers(): Map<String, DeepLinkHandler>      // bootstrap empty map

    companion object {
        @Provides @Singleton
        fun provideDispatcher(handlers: Map<String, @JvmSuppressWildcards DeepLinkHandler>) =
            MapBackedDeepLinkDispatcher(handlers = handlers)
    }
}
```

A feature plugin registers a handler keyed by URL path:

```kotlin
// feature-cart-plugin/CartFeatureModule.kt
@Provides @IntoMap @DeepLinkPathKey("cart")
fun provideCartDeepLinkHandler(): DeepLinkHandler = CartDeepLinkHandler()
```

`MainActivity` becomes a one-liner:

```kotlin
val initialRoute = when (val r = dispatcher.dispatch(uri)) {
    is DeepLinkResult.Handled -> r.route
    DeepLinkResult.Unhandled  -> Destinations.LIST
}
```

Adding a new deep-link-navigable screen is: (a) write a `DeepLinkHandler`, (b) `@IntoMap`-bind
it in your feature's `-plugin`. Two lines of DI. No central switch to edit.

---

## The Cart feature — one screen, many boundaries

Cart is the smallest new UI in the branch (~180 lines including Compose) but it's carrying
five architectural lessons at once:

1. **Feature-owned port**: `CartRepositoryPort` lives inside `:feature-cart`, not in a
   shared module. Cart is the only consumer; putting the port with the feature is the honest
   arrangement.
2. **Adapter in the plugin**: `CartRepository` (in `:feature-cart-plugin`) is where the
   feature port meets its two supporting ports — `CartCache` (from `:storage-api`) and
   `ProductLookupPort` (from `:shared-api`). The feature module never sees either.
3. **Cross-feature port consumption**: Cart consumes `ProductLookupPort` for line item
   projections, not `:catalog-api`. Zero coupling to the catalog feature.
4. **Reactive join**: `CartRepository.observeCart()` combines `cache.observeLines()` and
   `productLookup.observeByIds(...)` via `flatMapLatest`. Cart lines survive product retirement
   as "unavailable" placeholders instead of silently disappearing.
5. **Deep-link + analytics ready**: The feature plugin registers a `CartDeepLinkHandler` and
   the ViewModel logs `CartLineChanged` / `ProductViewed` events. Both cross-cutting concerns
   are wired without a single edit to any other feature.

The screen itself is Compose-standard: `LazyColumn` of `CartRowItem`s with a `QuantityStepper`,
a sticky `CheckoutBar`, empty / loading states.

---

## The dependency graph (Week 5)

```
                                     :app
                                       │
       ┌─────────────────────────────┬─┴──────────────────────────────┐
       │                             │                                │
    :kernel                     :feature-*                       :ui-common
       │                          │(UI/VM only)                       │
       │                          │                                   │
       │                          ▼                                   │
       │                     :feature-*-plugin  (Dagger @Module,      │
       │                          │              cross-feature        │
       │                          │              adapter)             │
       │                          ▼                                   │
       │                     :shared-api                              │
       │                          ▲                                   │
       │                          │                                   │
       ├─►  :network-plugin ──►  :network-impl ──► :network-api ──────┤
       │                                                              │
       ├─►  :toggles-plugin ──►  :toggles-impl ──► :toggles-api ──────┤
       │                                                              │
       ├─►  :storage-plugin ──►  :storage-impl ──► :storage-api ──────┤
       │                                                              │
       ├─►  :catalog-plugin ──►  :catalog-impl ──► :catalog-api ──────┤
       │                                                              │
       ├─►  :analytics-plugin ─────────────────► :analytics-api ──────┤
       │                                                              │
       └─►  :deep-links-plugin ────────────────► :deep-links-api ─────┤
                                                                      │
                             :plugin-api  ◄─────── every -plugin ─────┘
                             :di-core     ◄─────── every -plugin + feature
```

Rules:

- **`-api` modules are pure Kotlin, single-purpose, KMP-ready.** Zero Dagger, zero Android,
  zero Room.
- **`-impl` modules are Dagger-free.** Their only DI awareness is that they exist. `-plugin`
  modules do the wiring.
- **`-plugin` modules can see their own `-api` + `-impl` and *component interfaces* from other
  `-api` modules.** They cannot see other `-impl` or `-plugin` modules. Cross-plugin
  communication happens through component interfaces.
- **Features (`feature-*`) know only about `-api` + `shared-api` + `analytics-api` + `di-core`.**
  Not `-impl`, not `-plugin`, not other feature modules.
- **`:kernel` is still the only module that composes the graph.** It has one `AppComponent`
  that lists every `-plugin`'s `@Module` and exposes the four cross-cutting singletons
  (WorkerFactory, AnalyticsSink, DeepLinkDispatcher, ViewModel map).
- **`:app` sees `:kernel` only for the component + facades.** Everything else is UI shell.

Verify:

```bash
./gradlew :feature-cart:dependencies --configuration debugRuntimeClasspath | grep -E 'impl|plugin'
# Empty — feature-cart never touches an -impl or another -plugin.

./gradlew :network-impl:dependencies --configuration runtimeClasspath | grep -iE 'dagger'
# Empty — network-impl carries zero Dagger.

./gradlew :storage-impl:dependencies --configuration runtimeClasspath | grep -iE 'dagger'
# Empty — same story.
```

---

## Contract tests — proving the port is a port

The whole plugin story rests on a single claim: **the port defines the behaviour, the impl
implements it, and the two are interchangeable**. This claim only means something if it's
enforced. So we enforce it.

`ProductCacheContract` and `FavoriteCacheContract` are **abstract** test classes in the
`:testing` module. Every cache implementation writes a one-line subclass that returns a
fresh instance:

```kotlin
// testing/src/test — the InMemory impl
class InMemoryProductCacheContractTest : ProductCacheContract() {
    override fun createCache() = InMemoryProductCache()
}

// storage-impl/src/test — the Room impl, under Robolectric
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RoomProductCacheContractTest : ProductCacheContract() {
    private lateinit var db: CatalogDatabase
    override fun createCache(): ProductCache {
        db = Room.inMemoryDatabaseBuilder(...).build()
        return RoomProductCache(dao = db.productDao(), clock = fixedClock)
    }
    @After fun tearDown() = db.close()
}
```

**Result:** 9 product-cache tests + 11 favorite-cache tests, each running against both the
Room impl and the in-memory impl → 40 test executions from ~200 lines of test code. When we
add a new contract test (e.g. "upsert must be idempotent"), every impl automatically inherits
the check. When some impl silently drifts from the contract, exactly one test fails and
points at exactly one impl.

The impl-specific integration tests (`RoomProductCacheTest`, `RoomFavoriteCacheTest`) still
live where they were — they cover Room-flavoured details (transaction atomicity, Flow
re-emission cadence) that the contract doesn't care about. Contract + integration is the
right blend: contract is what the impl *promises*, integration is how the impl *keeps* it.

The in-memory impls (`InMemoryProductCache`, `InMemoryFavoriteCache`) aren't just for tests
— they're a worked example of the plugin swap. Wire either one into `AppComponent` and the
app works. That's what "the impl is behind a port" means.

---

## Test coverage

**Ten new test files, all green:**

| File                                  | Tests | What it covers                                                                            |
|---------------------------------------|-------|-------------------------------------------------------------------------------------------|
| `CartViewModelTest`                   | 8     | Loading → Empty / Loaded, `ChangeQuantity`, `Remove`, `OpenProduct`, `Checkout`, orphaned rows |
| `CartRepositoryTest`                  | 5     | Cart line + product lookup join, running totals, orphaned lines, write delegation         |
| `ProductLookupAdapterTest`            | 3     | Projection to `ProductDisplayInfo`, unknown ids return null, cross-feature reactive stream |
| `FanOutAnalyticsSinkTest`             | 3     | Fan-out to every sink, one-sink-fails-others-succeed, empty-set graceful                  |
| `MapBackedDeepLinkDispatcherTest`     | 4     | Path routing, unhandled path → `Unhandled`, handler-returns-null → `Unhandled`, empty map |
| `ProductCacheContract` (abstract)     | 9     | Reused for InMemory and Room — snapshot, replaceAll, observe, upsert idempotency, clear   |
| `FavoriteCacheContract` (abstract)    | 11    | Reused for InMemory and Room — add/remove, `SyncState.Pending`/`Synced`, observers, no-op edges |
| `InMemoryProductCacheContractTest`    | 9     | Runs `ProductCacheContract` against `InMemoryProductCache`                                |
| `InMemoryFavoriteCacheContractTest`   | 11    | Runs `FavoriteCacheContract` against `InMemoryFavoriteCache`                              |
| `RoomProductCacheContractTest`        | 9     | Runs `ProductCacheContract` against the Robolectric-backed Room impl                      |
| `RoomFavoriteCacheContractTest`       | 11    | Runs `FavoriteCacheContract` against the Robolectric-backed Room impl                     |

**Total: 170 tests across 27 files (up from 107 in Week 4).** Net +63 tests: 20 direct
additions (Cart, adapter, cross-cutting plugins) + 40 contract executions (10 product + 10
favorite cases × 2 impls) + 3 miscellaneous.

All 107 Week 4 tests still pass unchanged — the refactor is purely a module reorganisation,
not a behaviour change. That's the strongest signal the port abstractions were already right.

---

## The weekly task for students

**Before the branch:**

1. Read `docs/branches/week-05-hexagonal-plugin.md` (this file) end-to-end.
2. Read `plugin-api/KernelPlugin.kt` — the three-line contract every plugin implements.
3. Skim `network-plugin/NetworkModule.kt` and `catalog-plugin/CatalogModule.kt` — see how
   `@Provides` swaps in for the `@Inject constructor` you'd have written a week ago.
4. Read `feature-cart-plugin/CartRepository.kt` — see the cross-feature adapter in action.
5. Pick a cross-cutting concern you'd add: logging, feature flags, remote config polling,
   dynamic theming, an app-wide notification badge counter.

**On this branch:**

6. Add a new `-api` + `-plugin` pair for your cross-cutting concern. E.g. `:remote-config-api`
   + `:remote-config-plugin`. The `-api` should be a plain Kotlin interface + data types.
7. Wire it into `AppComponent` — add your module to the `modules = [...]` list, add an
   accessor to the component if features need to inject the port.
8. Register a contribution from at least one feature via `@IntoSet` / `@IntoMap` / plain
   `@Inject`. Prove the additive pattern works.
9. Add a contract test for anything your plugin exposes as a port (i.e. anything with
   multiple potential implementations). Follow the `ProductCacheContract` pattern.

**Bonus:**

10. Extract one existing `-impl` module's Dagger code into a fresh `-plugin` (if any remain
    — Week 5 already did this for the four "canonical" ones). Or: write a new impl of an
    existing port (e.g. a `MemoryOnlyCatalogRepository` for a preview build) and swap it in
    at wiring time by editing only `:kernel`.

**Submission** — a PR against your branch. Look for these traits in self-review:

- Your new `-api` module has zero Dagger / zero Android imports.
- Your new `-plugin` module compiles standalone (no other feature has to depend on it).
- Adding your concern to a new feature is one `@IntoSet` / `@IntoMap` line — no edits to
  the plugin's `@Module`.
- Contract tests (if applicable) run against at least two impls of your port.
- All 170 existing tests still pass, plus whatever coverage your plugin adds.

---

## What we're intentionally NOT doing this week

### 1. Runtime plugin loading

`KernelPlugin` is a compile-time contract. Nothing in this branch loads a plugin at runtime
from a JAR / APK / .aar dropped in a directory. That's a whole other lesson (`ServiceLoader`,
class isolation, versioning), and one that mobile apps rarely need. The value here is the
*module boundary discipline*, not the runtime dynamism.

### 2. Dagger subcomponents per plugin

Each `-plugin` contributes a `@Module` to the single `AppComponent`. A more elaborate version
would give every plugin its own `@Subcomponent` for scoping. That would let plugins have
their own lifecycle (e.g. destroy the Cart plugin when the user isn't logged in). For a
sample app it adds ceremony without a matching lesson — skipped intentionally.

### 3. Anvil / metro / kotlin-inject / Hilt migration

The `-impl`-is-Dagger-free rule *enables* a Dagger swap, but this branch doesn't perform one.
Migrating `:kernel` to Anvil is a natural bonus exercise; the rest of the codebase wouldn't
have to change. Left as an exercise so students can practise the swap.

### 4. Full analytics + deep-link event coverage

We register a handful of `AnalyticsEvent`s (screen views, product views, cart changes) and
one deep-link handler (Cart's `catalog://cart`). Adding events for every user interaction
is a busywork exercise; the pattern is what matters. Real apps register hundreds — the
`@IntoSet` / `@IntoMap` shape scales linearly.

### 5. Feature-level toggles

Toggles exist but this branch doesn't demonstrate a per-feature kill switch (e.g. "hide the
Cart tab if `enable_cart == false`"). The plumbing supports it (inject `Toggles`, read a
boolean); implementing the toggle-gated UI is left to student exercise. See the toggles
notes in `docs/branches/week-03b-di-dagger.md` for the mechanics.

### 6. iOS parity

Week 6 will take the pure-Kotlin `-api` and `-plugin` modules (network, toggles, catalog,
analytics, deep-links) and lift them into `commonMain`. `:storage-plugin` needs an alternate
`commonMain` implementation (SQLDelight instead of Room); everything else moves as-is.
Nothing to do this week — the boundary is drawn correctly (`-plugin` modules that carry
Android dependencies are the ones we'll need to split for KMP).

### 7. A migration guide

There isn't one, because the refactor is a strict addition + reorganisation — no behaviour
changes, no test changes. If you were on Week 4 code, `git merge week-05-hexagonal-plugin`
gives you a clean linear diff. Every existing test still passes.

---

## Reading order for anyone new to this branch

1. `docs/branches/week-04-offline-first.md` — the offline-first data layer this branch reshapes.
2. `settings.gradle.kts` — see the 32 modules and their intended roles.
3. `plugin-api/KernelPlugin.kt` — the contract every plugin implements.
4. `network-plugin/NetworkModule.kt` + `network-plugin/NetworkPlugin.kt` — the smallest,
   cleanest plugin — read both files, they're ~40 lines total.
5. `storage-plugin/StorageModule.kt` + `storage-plugin/StoragePlugin.kt` — the "Android-flavoured"
   plugin. Note where `Context` shows up.
6. `catalog-plugin/CatalogModule.kt` — many `@Provides` methods, all manually constructing
   `-impl` classes. Compare with the old `catalog-impl/data/di/CatalogModule.kt` (deleted this
   week — see `git log --diff-filter=D`).
7. `shared-api/ProductLookupPort.kt` + `catalog-plugin/ProductLookupAdapter.kt` — the
   cross-feature port + its adapter. Read side-by-side.
8. `analytics-api/AnalyticsSink.kt` + `analytics-plugin/AnalyticsModule.kt` — the fan-out
   pattern, ~90 lines total.
9. `deep-links-api/DeepLinks.kt` + `deep-links-plugin/DeepLinksModule.kt` — the multibinding
   map pattern, ~130 lines total.
10. `feature-cart/` — the whole module. Smallest feature; a good template for your own.
11. `feature-cart-plugin/` — the whole module. Where the cross-feature adapter lives.
12. `testing/ProductCacheContract.kt` + `testing/InMemoryProductCache.kt` — the contract test
    pattern.
13. `kernel/AppComponent.kt` — the composition root. Notice how listing plugins looks
    identical to listing impls; only the names changed.

**Version:** `0.6.0-week5` — tag `v5.0-week5`.
