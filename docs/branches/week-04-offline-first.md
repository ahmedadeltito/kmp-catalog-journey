# Week 4 — Offline-First Data & Local Storage

> _"The best network request is the one you never had to make. The second best is the one
> that failed silently while the user was busy scrolling."_

Where Week 3B rewired the composition root with Dagger, Week 4 rewires **how data flows into
the app**. The network stops being the source of truth. A local Room cache takes over. Every
screen observes the cache reactively; refresh becomes an explicit trigger, not the read path.
Adding a Favorites feature on top of that pattern takes ~120 lines including tests — the
optimistic-write plumbing is already there.

The point isn't Room. The point is that once your read path is a reactive local cache,
"offline works", "the UI is instant", and "we can add a new feature that mutates data
optimistically" all become the same problem — and it has one shape.

---

## What changed

Two new modules and a reshape of everything that touched data:

| Module              | Type                       | Contains                                                                     |
|---------------------|----------------------------|------------------------------------------------------------------------------|
| `:storage-api`      | **Pure Kotlin (JVM)**      | `ProductCache`, `FavoriteCache`, `SyncState` — the cache contracts           |
| `:storage-impl`     | Android library            | Room DB, DAOs, entities, mappers, `RoomProductCache`, `RoomFavoriteCache`, `StorageModule` |
| `:feature-favorites`| Android library + Compose  | Favorites screen + `FavoritesViewModel` + `FavoritesFeatureModule`           |

Existing modules changed as follows:

| Module            | What changed                                                                             |
|-------------------|------------------------------------------------------------------------------------------|
| `:catalog-api`    | `ProductRepositoryPort` reshaped from suspend to Flow-based reads + explicit refresh; new `FavoriteRepositoryPort`, `SyncScheduler`, `FavoriteSyncGateway` ports; new `ProductListItem` model; six new use cases; two old use cases deleted |
| `:catalog-impl`   | `ProductRepository` refactored to cache-first (reads from cache, writes on refresh); new `FavoriteRepository` with optimistic writes; new `FavoriteSyncGatewayImpl`; `CatalogModule` updated with the new port wiring |
| `:kernel`         | `WorkManagerSyncScheduler` + `SyncFavoriteWorker` + `ReconcileFavoritesWorker` + `CatalogWorkerFactory` (all Dagger-`@AssistedInject`ed); new `SyncModule` binding the scheduler port; `AppComponent` gains context via `@BindsInstance` and exposes `workerFactory()` |
| `:feature-list`   | ViewModel now observes the cache flow + triggers refresh; state carries `ProductListItem`s and an `isRefreshing` flag; rows show heart icons via the shared `ProductRow` composable |
| `:feature-detail` | Same reactive rebuild as `:feature-list`; heart icon in the top app bar; `ProductDetailUiState.Loaded` now carries a `ProductListItem` and `isRefreshing` |
| `:feature-search` | Uses the cache snapshot for search (no network round-trip); returns `ProductListItem`s so results show favorite state; sort changes re-run the search to keep favorite state fresh |
| `:ui-common`      | New shared `ProductRow` composable used by List / Search / Favorites — one place to change the row layout                                                                                    |
| `:app`            | New `Favorites` bottom tab; `CatalogApp` implements `androidx.work.Configuration.Provider` for the custom Dagger-backed `WorkerFactory`; disables WorkManager's default initializer in the manifest; calls `syncScheduler.scheduleReconcileAll()` on cold start |

Total: **14 → 17 modules**.

---

## The three concepts this branch teaches

### 1. Local state as source of truth

Weeks 1–3 hit the network for every read. That works until it doesn't — no signal on the
train, a slow airport wifi, a captive portal serving HTML for `/products.json`. The user sees
a spinner. Every time.

Week 4 flips the direction:

```
┌────────────────┐        observeProducts()        ┌─────────────────┐
│      UI        │ ◄─────────────────────────────  │  Room (cache)   │
│  (StateFlow)   │        Flow<List<Product>>      │  source of truth│
└────────────────┘                                 └────────┬────────┘
                                                            │  replaceAll(products)
                                                            │
                                                   ┌────────┴────────┐
                                                   │ refreshProducts │
                                                   │  (network I/O)  │
                                                   └────────┬────────┘
                                                            │  fetchProducts()
                                                            ▼
                                                     ┌───────────┐
                                                     │  restdb   │
                                                     └───────────┘
```

Reads never touch the network. Refreshes explicitly do — but only to update the cache. The
UI reacts to cache emissions, not to network completions. Cold start with no network shows
whatever we had last time; a successful refresh silently updates the same screen.

**In code, that's a two-line contract:**

```kotlin
interface ProductRepositoryPort {
    fun observeProducts(): Flow<List<Product>>       // reads from cache — never network
    suspend fun refreshProducts()                    // fetches + writes cache. UI reacts via Flow.
    // ... observeProduct(id), refreshProduct(id), searchProducts(query) similar
}
```

The `Flow` return type is the important bit. Every screen that observes it is auto-subscribed
to future mutations — no per-screen "watch for updates" loop, no manual invalidation, no
`refresh` button that hard-navigates.

### 2. Optimistic writes with background sync

Favorites is where local-first shines. When the user taps a heart:

1. `toggleFavorite(id)` runs synchronously.
2. Local cache flips (`add` with `SyncState.Pending` or `remove`). Room notifies its
   observers. The heart on every visible row/screen flips **instantly** — no spinner.
3. `syncScheduler.scheduleFavoriteSync(id)` queues a WorkManager job.
4. The worker runs later (network available, respecting backoff). On success it calls
   `cache.markSynced(id)` — no visible change. On terminal failure it rolls back the local
   write and the heart reverts.

The user's perception is that the heart works, always, instantly. What actually happened —
network state, retries, rollback — is a hidden concern that the sync layer owns.

**Where the pattern is written in the codebase:**

```kotlin
// catalog-impl/data/FavoriteRepository.kt
override suspend fun toggleFavorite(id: ProductId): ToggleFavoriteOutcome {
    val currentlyFavorited = cache.snapshot().contains(id)
    val outcome = if (currentlyFavorited) {
        cache.remove(id)
        ToggleFavoriteOutcome.Removed
    } else {
        cache.add(id, SyncState.Pending)
        ToggleFavoriteOutcome.Added
    }
    syncScheduler.scheduleFavoriteSync(id)
    return outcome
}
```

Three writes, one schedule. That's the tap-to-heart contract.

### 3. Reactive combines at the ViewModel

The `Product` cache and the `Favorite` set live in **two separate tables**. Neither knows
about the other — that's what keeps the storage layer simple. The join happens at the use
case boundary:

```kotlin
// catalog-api/domain/usecase/ObserveProductListUseCase.kt
class ObserveProductListUseCase(
    private val products: ProductRepositoryPort,
    private val favorites: FavoriteRepositoryPort
) {
    operator fun invoke(): Flow<List<ProductListItem>> =
        combine(products.observeProducts(), favorites.observeFavorites()) { list, favIds ->
            list.map { ProductListItem(it, isFavorite = it.id in favIds) }
        }
}
```

Any mutation on either flow — a refresh completing, a heart tap, a background reconcile
finishing — triggers `combine`. The ViewModel state updates. The UI recomposes. Nothing else
needs to know that two streams were involved.

**Why not merge favorites into `Product`?** A product's "favorited" state is per-user and
mutation-intensive. Embedding it on `Product` would couple the product cache to user state
and force a full list rewrite on every heart flip. Keeping them orthogonal keeps the storage
cheap (immutable product rows, mutable favorite rows) and the reactivity trivial.

---

## The dependency graph (Week 4)

```
                              :app
                                │
      ┌─────────────────────────┼──────────────────────────────┐
      │                         │                              │
   :kernel                  :feature-*                    :ui-common
      │                        \│                              │
┌─────┼────────────┐            \                              │
│     │            │             \                             │
:catalog-  :storage-  :network-   \                            │
   impl       impl      impl      :toggles-impl                │
      │        │           │            │                      │
      └────────┴───────────┴────► :catalog-api ────────────────┤
               │           │            │                      │
               └────► :storage-api      │                      │
                           │            │                      │
                           └───► :network-api   :toggles-api   │
                                                               │
                    :di-core ◄────── :feature-*, :kernel ──────┘
```

Rules the graph still enforces:

- **`-api` modules have no `-impl` awareness.** Ever. `:storage-api` has zero Room, zero
  androidx.\*. Just Kotlin interfaces + `Flow`.
- **`-impl` modules are visible only to `:kernel`.** `:feature-favorites` sees `:catalog-api`
  and `:ui-common` — that's it. It doesn't know Room, WorkManager, or restdb exist.
- **The one Android-flavored data module (`:storage-impl`) is quarantined.** Everything else
  in `-impl`-land (`:catalog-impl`, `:network-impl`) is still pure JVM.
- **WorkManager lives in `:kernel`, not features.** Features observe caches and fire
  intents; the kernel owns "how do we sync in the background". This is what lets Week 6's KMP
  migration replace WorkManager with a `BGTaskScheduler`-based iOS adapter without touching
  a single feature.

Verify with:

```bash
./gradlew :feature-favorites:dependencies --configuration debugRuntimeClasspath | grep impl
# Empty — same as feature-list / feature-search / feature-detail.

./gradlew :catalog-impl:dependencies --configuration runtimeClasspath | grep -iE 'room|android'
# Empty — catalog-impl still has zero Android on its classpath.

./gradlew :storage-api:dependencies --configuration runtimeClasspath | grep -iE 'room|android'
# Empty — storage-api is pure Kotlin.
```

---

## The Room slice — one module, one job

`:storage-impl` is deliberately minimal: two entities, two DAOs, one database, two cache
implementations, one Dagger module. The whole thing is about 220 lines including comments.

```
storage-impl/
├── db/
│   ├── ProductEntity.kt         ← Room @Entity for the product table
│   ├── ProductDao.kt            ← @Query/@Insert/@Transaction, returns Flow
│   ├── FavoriteEntity.kt        ← Room @Entity storing SyncState per favorite
│   ├── FavoriteDao.kt           ← same shape as ProductDao
│   └── CatalogDatabase.kt       ← @Database bundling the two entities
├── mapper/
│   ├── ProductEntityMapper.kt   ← ProductEntity ↔ domain Product
│   └── FavoriteEntityMapper.kt  ← FavoriteEntity ↔ domain ProductId + SyncState
├── RoomProductCache.kt          ← implements storage-api's ProductCache port
├── RoomFavoriteCache.kt         ← implements storage-api's FavoriteCache port
├── Clock.kt                     ← fun interface Clock — deterministic time for tests
└── StorageModule.kt             ← Dagger @Provides for the DB, DAOs, cache impls, and Clock
```

**The mapper indirection matters.** `ProductEntity` has `cachedAt: Long` (for future
staleness policies) and stores `SyncState` as a String (Room needs a converter or a String
column). The domain `Product` has neither. Keeping them separate means Room's schema
constraints don't leak into the shared domain model.

---

## The WorkManager slice — dagger-assisted workers

Getting Dagger's `@AssistedInject` to hydrate a `CoroutineWorker` takes exactly three pieces:

**1. The worker uses `@AssistedInject` + `@AssistedFactory`.**

```kotlin
class SyncFavoriteWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val cache: FavoriteCache,
    private val gateway: FavoriteSyncGateway
) : CoroutineWorker(context, params) {

    @AssistedFactory
    interface Factory {
        fun create(context: Context, params: WorkerParameters): SyncFavoriteWorker
    }

    override suspend fun doWork(): Result { /* ... optimistic-write rollback logic ... */ }
}
```

**2. `CatalogWorkerFactory` (a `WorkerFactory` subclass) dispatches by class name.**

```kotlin
class CatalogWorkerFactory @Inject constructor(
    private val syncFavoriteFactory: SyncFavoriteWorker.Factory,
    private val reconcileFavoritesFactory: ReconcileFavoritesWorker.Factory
) : WorkerFactory() {
    override fun createWorker(...): ListenableWorker? = when (workerClassName) {
        SyncFavoriteWorker::class.java.name -> syncFavoriteFactory.create(...)
        ReconcileFavoritesWorker::class.java.name -> reconcileFavoritesFactory.create(...)
        else -> null
    }
}
```

**3. The `Application` implements `Configuration.Provider` and hands WorkManager the custom
factory** — after disabling the default `WorkManagerInitializer` in the manifest.

```xml
<!-- app/src/main/AndroidManifest.xml -->
<provider
    android:name="androidx.work.impl.WorkManagerInitializer"
    android:authorities="${applicationId}.androidx-startup"
    tools:node="remove" />
```

```kotlin
// app/CatalogApp.kt
class CatalogApp : Application(), Configuration.Provider {
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(component.workerFactory())
            .setMinimumLoggingLevel(if (BuildConfig.DEBUG) Log.DEBUG else Log.INFO)
            .build()
}
```

That's the full loop. Workers now enjoy the same DI benefits as the rest of the app.

---

## Test coverage

**Six new test files, all green:**

- `RoomProductCacheTest` — 7 tests, wide-boundary integration against an in-memory Room DB
  (Robolectric). Covers snapshot / replaceAll / upsert / observeProducts re-emissions /
  clear.
- `RoomFavoriteCacheTest` — 6 tests, same shape as above. Additional coverage for the
  `SyncState.Pending` → `Synced` transition via `markSynced` and the `observePending`
  filter.
- `FavoriteRepositoryTest` — 4 tests using a hand-rolled in-memory `FavoriteCache` +
  recording `SyncScheduler`. Proves the tap-to-heart sequence: local write → sync scheduled
  → outcome returned.
- `FavoritesViewModelTest` — 5 tests using Turbine. Covers Loading → Empty / Loaded
  transitions, `ToggleFavorite` reactivity, and nav events.

**Existing test files updated:**

- `ProductListViewModelTest` — 8 tests, rewritten for the Flow-based ViewModel: cache
  emissions, refresh triggers, `ToggleFavorite` re-emission, and the new "cache-empty
  after refresh → Empty" transition.
- `ProductDetailViewModelTest` — 6 tests, same reactive rebuild plus explicit "refresh
  reports NotFound while cache is empty" and "retry then cache populates" scenarios.
- `SearchViewModelTest` — 11 tests, updated for `ProductListItem` results and the
  favorite-toggle-re-runs-search behaviour.
- `SearchProductsUseCaseTest` — 6 tests (added: annotates results with favorite state).

**Deleted:** `ListProductsUseCaseTest`, `GetProductUseCaseTest` — the use cases they covered
were replaced by the observe/refresh pair.

Total: **107 tests** across 18 files. Net movement vs Week 3B: **+22 new** (Room caches,
`FavoriteRepository`, `FavoritesViewModel`, plus expanded VM coverage), **−6 removed** (the two
deleted use case suites), **~14 rewritten** for the Flow-based shape.

The Room tests are integration tests deliberately: mocking a DAO tells you nothing about
whether the `@Query`, the `@Transaction`, and the Flow re-emission actually work end-to-end.
Robolectric gives us a JVM-side Android runtime cheap enough that "test against a real DB"
is the default.

---

## The weekly task for students

**Before the branch:**

1. Read the two new port files: `catalog-api/domain/port/ProductRepositoryPort.kt` and
   `FavoriteRepositoryPort.kt`. Notice what changed vs. Week 3B — `Flow` reads, explicit
   refresh, optimistic writes.
2. Pick a piece of local state you'd add to the app that plays the same optimistic-write
   game. My example: a "recently viewed" list, or a per-product star rating from the user.

**On this branch:**

3. Add a new port + cache slice for your local state:
   - New port in `:storage-api` (`RecentlyViewedCache` or similar).
   - New entity + DAO in `:storage-impl`; add it to `CatalogDatabase.entities` and bump the
     schema version (or use `fallbackToDestructiveMigration` like this branch does — fine
     for the sample).
   - New `@Provides`/`@Binds` in `StorageModule`.
4. Add a domain port and repo pair (`RecentlyViewedRepositoryPort` + implementation).
5. Add a use case that combines your new state with the product list — e.g.
   `ObserveRecentlyViewedUseCase(products, recentlyViewed)`.
6. Consume it in an existing screen or add a new tab (`:feature-recently-viewed`).
7. Make one mutation optimistic — e.g. "tap product → adds to recently viewed → row moves to
   the top of the list" — and prove the UI updates instantly.

**Bonus:**

8. Add a `SyncScheduler` job for your new state (e.g. push recently-viewed history to the
   server). Wire it as a WorkManager `CoroutineWorker` via `@AssistedInject` following the
   pattern in `SyncFavoriteWorker`.

**Submission** — a PR against your branch showing the diff. Look for these traits in
self-review:

- Zero new methods on the `-api` modules that leak Room / WorkManager types
- Zero `androidx.room.*` imports outside `:storage-impl`
- Zero `androidx.work.*` imports outside `:kernel` and `:app`
- Your new screen's tests are Flow-based and use Turbine (not `runBlocking` + `assertEquals`)
- All 107 existing tests still pass, plus whatever coverage your feature adds

---

## What we're intentionally NOT doing this week

### 1. The `-plugin` module split — still deferred

`StorageModule` lives inside `:storage-impl`, same as `CatalogModule` in `:catalog-impl` on
Week 3B. The `-plugin` split (extract Dagger `@Module` code into `:storage-plugin`,
`:catalog-plugin`, etc.) is still slated for Week 5, alongside the hexagonal / plugin
architecture teaching. This branch is about the offline-first pattern; adding module ceremony
would blur the lesson.

### 2. Rich rollback UX

When the sync worker fails terminally and rolls back a favorite, the row silently reverts.
There's no snackbar, no in-app toast, no error bus. A production app would want to surface
that: "Couldn't save your favorite — try again?". Deferred — the plumbing is in place
(`FavoriteSyncGateway` returns success/failure), but the UI surface is out of scope. Add it
in your weekly task if you want the exercise.

### 3. Cache staleness policies

`ProductEntity.cachedAt` exists but nothing reads it. A real app would show a "last updated"
timestamp, gate `refresh` by a max-age, or evict stale rows. Left as an exercise — the field
is in the DB, the mapper preserves it, wire up a policy in the repository if you want.

### 4. Migrations

The database uses `fallbackToDestructiveMigration()`. That's fine for a sample app whose
schema will churn a lot between weeks. A real app pins the schema version and writes a
`Migration` for each change. Week 5's plugin refactor may or may not bump the schema; if it
does, we'll add a proper migration path then.

### 5. iOS parity

The KMP migration in Week 6 replaces WorkManager with a `BGTaskScheduler`-based
`IosSyncScheduler`. The rest of the offline-first stack is already portable (Kotlin, Flows,
suspend). Nothing to do this week — the boundary is drawn correctly (`SyncScheduler` is a
port, not a class). Week 6 just plugs a different implementation in.

### 6. Full-text search / indexing

Search still does a linear `contains()` scan over the in-memory snapshot. Fine at Week 4
scale (~few dozen products). If your task adds many more items, look into Room FTS4 tables
or a client-side index.

---

## Reading order for anyone new to this branch

1. `docs/branches/week-03b-di-dagger.md` — the DI graph this week extends.
2. `settings.gradle.kts` — see the 17 modules and their intended roles.
3. `catalog-api/domain/port/ProductRepositoryPort.kt` — the reshaped read contract.
4. `catalog-api/domain/port/FavoriteRepositoryPort.kt` +
   `catalog-api/domain/port/SyncScheduler.kt` — the optimistic-write ports.
5. `catalog-api/domain/usecase/ObserveProductListUseCase.kt` — where the two flows combine.
6. `storage-api/ProductCache.kt` + `FavoriteCache.kt` — the cache contracts.
7. `storage-impl/` — the whole module. Small enough to read top-to-bottom.
8. `catalog-impl/data/FavoriteRepository.kt` — the tap-to-heart implementation.
9. `kernel/sync/` — the whole folder: `WorkManagerSyncScheduler` → `SyncFavoriteWorker` →
   `CatalogWorkerFactory` → `SyncModule`.
10. `feature-favorites/` — the whole module. Smallest feature in the repo; a good template
    for your weekly task.
11. `app/CatalogApp.kt` + `app/src/main/AndroidManifest.xml` — how WorkManager gets wired to
    the Dagger factory.

**Version:** `0.5.0-week4` — tag `v4.0-week4`.
