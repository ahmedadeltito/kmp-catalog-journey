# Week 3A — Modular Structure

> _"A module is a wall. Where you draw walls decides what teams can do in parallel, what you can delete cheaply, and what the compiler will forbid you from doing tomorrow."_

This branch is a **structural refactor** with **zero behavioural change**. Every screen still
works exactly like on `week-02-design-patterns`. Every one of the 80 unit tests from Week 2
still passes, unmodified, but now they run inside five different modules instead of one.

The point isn't features. The point is the module graph.

---

## What changed

The single `:app` module split into **eleven** modules following the course's suffix-based
taxonomy:

| Module              | Type                       | Contains                                                         |
|---------------------|----------------------------|------------------------------------------------------------------|
| `:app`              | Android application        | `Application`, `MainActivity`, `NavHost`, launcher icon/strings  |
| `:kernel`           | Android library            | `KernelContainer` (composition root), `AndroidLogSink`           |
| `:ui-common`        | Android library + Compose  | Theme, `ProductImage`, `formatPrice`, `mergeVerticalPadding`     |
| `:feature-list`     | Android library + Compose  | Product List screen + `ProductListViewModel`                     |
| `:feature-detail`   | Android library + Compose  | Product Detail screen + `ProductDetailViewModel` + `StockCta`    |
| `:feature-search`   | Android library + Compose  | Search screen + `SearchViewModel`                                |
| `:catalog-api`      | **Pure Kotlin (JVM)**      | `Product`, `ProductId`, `DomainError`, ports, use cases, `StockState`, `SearchQuery`, `SortStrategy` |
| `:catalog-impl`     | **Pure Kotlin (JVM)**      | `ProductRepository`, `LoggingProductRepository`, `RetryingProductRepository`, DTO, mapper, Retrofit interface, `LogSink` |
| `:network-api`      | **Pure Kotlin (JVM)**      | `ServiceFactory`, `HttpClientConfig`                             |
| `:network-impl`     | **Pure Kotlin (JVM)**      | `RetrofitServiceFactory`, `ApiKeyInterceptor` (Retrofit/OkHttp/Moshi live here **only**) |
| `:testing`          | **Pure Kotlin (JVM)**      | `SampleProducts`, `FakeProductRepository`, `MainDispatcherRule`  |

Nothing in the domain code changed. `Product` has the same fields. `SearchQueryFactory` behaves
the same. The tests are copy-paste identical (bar one import fix — see below). What did change
is what **the compiler will let you do** from any given file.

---

## The rules the taxonomy enforces

**Rule 1 — `-api` modules are the contract, and they are pure.**

`:catalog-api` and `:network-api` have zero third-party dependencies beyond `kotlinx.coroutines.core`
(needed for `suspend fun`). They have no Android imports, no Retrofit, no Moshi. Anyone downstream
can depend on them without pulling in anything they don't want.

**Rule 2 — `-impl` modules are hidden behind `:kernel`.**

Only `:kernel` may `implementation(project(":catalog-impl"))`. No feature module can. Try
adding `implementation(project(":catalog-impl"))` to `:feature-list/build.gradle.kts` and it
compiles — but you'd be breaking the rule the taxonomy exists to prevent. Code review is where
you catch that. (Week 3B's Dagger `@Component` boundaries will make the rule enforceable at
build time. For now, this is a human convention backed by module structure.)

**Rule 3 — feature modules depend on `-api` + `:ui-common`, never on other features.**

`:feature-list` doesn't know `:feature-detail` exists. They both live under `:app`'s
`NavHost`, but `:feature-list` navigates by emitting a `ProductListNavEvent`, and `:app` maps
it to a Navigation Compose route. This is what makes each feature independently deletable —
the ultimate test of good modularity.

**Rule 4 — `:app` is a shell.**

Look at what's left in `app/src/main/kotlin/`:

```
com/ahmedadeltito/catalog/
├── CatalogApp.kt          ← Application, holds KernelContainer
├── MainActivity.kt        ← setContent { AppNavigation(container) }
└── ui/nav/
    ├── AppNavigation.kt   ← NavHost + bottom bar + route → screen wiring
    ├── BottomTab.kt       ← tab enum (route + label + icon)
    └── Destinations.kt    ← route string constants
```

That's it. No business logic. No data adapters. No use cases. If `:app` grows a domain-shaped
file, something has gone wrong and you should push it down into the appropriate module.

---

## How the graph looks

```
                              :app
                                │
                                ▼
                            :kernel
                  ┌─────────────┼─────────────┬──────────────┐
                  ▼             ▼             ▼              ▼
       :feature-list  :feature-detail  :feature-search  :catalog-impl
                  │             │             │              │
                  └─────────────┼─────────────┘              │
                                ▼                             ▼
                          :ui-common                    :catalog-api ◄── :network-api
                                │                                              ▲
                                └──────────────────────────────────────────────┘
                                                                                │
                                                                       :network-impl ──► :network-api
```

Rule to remember: **arrows point from consumer to contract**. If an arrow points into an
`-impl`, that consumer is `:kernel` or nothing.

---

## The `KernelContainer` — where the graph meets reality

The composition root that used to be `AppContainer` in the `:app` module now lives in
`:kernel/src/main/kotlin/com/ahmedadeltito/catalog/kernel/KernelContainer.kt`. Look at its
imports. Every one of them is either:

- a domain type from `:catalog-api`,
- a concrete adapter from `:catalog-impl`,
- a network primitive from `:network-api`,
- a Retrofit factory from `:network-impl`,
- a feature ViewModel from `:feature-*`.

Now flip to any feature module's imports. You will **never** see a `data.` package (that's
`:catalog-impl`) or a `network.impl.` package. That's the wall working.

The decorator chain is still `Retrying(Logging(Real))` — the concept is identical to Week 2.
The `AppContainer → KernelContainer` rename is intentional: it's now called what it is, a
kernel, not an app-level concern.

### One small refactor: `LogSink`

`LoggingProductRepository` used to have a nested `LogSink.Android` that called
`android.util.Log`. That would have pulled Android into `:catalog-impl`. So:

- `LogSink` was promoted to a top-level interface in `:catalog-impl` with a `LogSink.System`
  default that prints to stdout/stderr — safe for tests and non-Android contexts.
- The Android-backed implementation, `AndroidLogSink`, moved into `:kernel`. It's the only
  place `android.util.Log` is allowed to bridge into the log seam.

Same pattern will apply to any cross-cutting concern that needs an Android backing (analytics,
persistence Context, etc.): abstract in `-impl`, concretize in `:kernel`.

---

## The one test change

`LoggingProductRepositoryTest` used to reference `LoggingProductRepository.LogSink` (nested).
That single import was updated to `LogSink` (top-level). Every other line of every test file
is byte-for-byte identical to Week 2.

---

## Why the network split matters for Week 6 (KMP)

`:network-impl` is the **only** module in the codebase that imports Retrofit and OkHttp. The
rest of the app talks to `ServiceFactory` — a two-line interface with a single method.

When Week 6 introduces KMP, we don't have to change `:catalog-impl` or anything above it. We
write a new `:network-impl-ktor` module that exposes a `KtorServiceFactory`, swap the
`RetrofitServiceFactory` line in `KernelContainer` for `KtorServiceFactory`, and every domain
call goes through Ktor instead. Same seam, different guts. That's what an -api/-impl split
buys you.

The `:catalog-impl` module is even more portable: it depends only on `kotlinx.coroutines`,
Retrofit annotations (compile-time only, no runtime dependency for the service interface),
and Moshi codegen. Week 6 will move most of it into `commonMain` verbatim.

---

## Where you'll feel the pain

**Every new feature has to touch two files in `:kernel`:**

1. `KernelContainer.kt` — a new `xxxVmFactory()` method, a new use case field.
2. `:kernel/build.gradle.kts` — a new `implementation(project(":feature-xxx"))`.

That's the pain that motivates Week 3B. Dagger's multibindings let each feature module
register itself into a `Map<Class<VM>, Provider<VM>>` via `@IntoMap`, and `:kernel` iterates
the map without knowing the specific types. New feature = new module + `@IntoMap` binding, no
container edit. Same for `:app` — it can autowire nav routes from a set of registered
`FeatureNavGraph` contributors.

Also missing this week: `-plugin` and `-toggles` modules. Both make more sense with Dagger in
place — a plugin needs a multibinding target, and a toggle module needs a scoped provider.
Week 3B introduces `-toggles` (as `:toggles-api` + `:toggles-impl`) and bundles Dagger `@Module`
code inside each `-impl` module so the branch can stay focused on Dagger concepts. **The full
`-plugin` split — where DI wiring moves out of `-impl` into its own dedicated `-plugin` module
per the taxonomy — lands in Week 5 (Hexagonal & Plugin Architecture)**, where the plugin story
gets its full ceremony (cross-cutting plugins, `KernelPlugin<Dep, Component>` contract,
`@IntoSet FeatureRegistration`).

---

## How to run

```bash
# Build the app APK
./gradlew :app:assembleDebug

# Install on device / emulator
./gradlew :app:installDebug

# Run every test suite across every module (80 tests total, same as Week 2)
./gradlew test

# Prove the isolation is real — features must not see :catalog-impl
./gradlew :feature-list:dependencies --configuration debugRuntimeClasspath
```

Expected test breakdown (should match your run):

| Module            | Tests |
|-------------------|-------|
| `:catalog-api`    | 32    |
| `:catalog-impl`   | 25    |
| `:feature-list`   |  8    |
| `:feature-detail` |  5    |
| `:feature-search` | 10    |
| **Total**         | **80** |

---

## Non-goals (deliberate)

- **No Dagger.** Composition is still manual. Week 3B is what earns Dagger.
- **No `-plugin` or `-toggles` modules.** `-toggles` lands in Week 3B; `-plugin` modules
  (per the doc's 5-suffix taxonomy) land in Week 5, where the full hexagonal/plugin story
  earns them.
- **No feature-api / feature-impl split.** Features are single modules for now. Splitting a
  feature into its own api/impl pair is a Week 3B move that pairs naturally with Dagger
  subcomponents.
- **No `build-logic` convention plugin.** Each module's `build.gradle.kts` is inline and
  slightly repetitive. That's on purpose — students can read every module's config without
  chasing a convention plugin, and the repetition itself is a talking point for when to
  extract shared config in a real codebase.
- **No behavioural changes.** Same features. Same UDF. Same decorator stack. Same 80 tests.

---

## Weekly task (for students)

Take the app and:

1. Add a fourth screen — **Product Details "You may also like"** — as a new `:feature-recommendations`
   module.
2. It should:
   - Depend only on `:catalog-api` and `:ui-common` (no other feature, no impl).
   - Add a `RecommendedProductsUseCase` to `:catalog-api` and its implementation as a
     `ProductRepositoryPort` extension in `:catalog-impl` (add a new port method if needed).
   - Register itself in `KernelContainer` with a `recommendationsVmFactory()`.
   - Be launched from the product detail screen ("See similar items" button).
3. Write at least three unit tests for the ViewModel and one for the use case.
4. In your PR, run `./gradlew :feature-recommendations:dependencies --configuration debugRuntimeClasspath`
   and paste the output. It must not contain `:catalog-impl` or `:network-impl`.

If you find yourself wanting to reach into `:catalog-impl` from your feature, that's the
signal: the port doesn't expose what you need, so extend the port.
