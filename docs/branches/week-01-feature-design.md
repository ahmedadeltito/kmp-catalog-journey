# Week 1 — Feature Design Principles

**Branch:** `week-01-feature-design` &nbsp;·&nbsp; **Tag:** `v1.0-week1`

Everything a production feature module should have — **in a single Gradle module**, on purpose.
Week 1 proves that "well-designed" is not the same as "multi-module". Modularity arrives in
Week 3A. This branch is the honest starting point that Weeks 2–7 will build on.

---

## What's inside

Two screens, wired end-to-end against `restdb.io`:

| Screen           | UDF pieces                                                      |
|------------------|-----------------------------------------------------------------|
| **Product List** | `UiState` (Loading / Empty / Loaded / Error) · `UiIntent` (Refresh, Retry, OpenProduct) · `ProductListViewModel` |
| **Product Detail** | `UiState` (Loading / Loaded / Error) · `UiIntent` (Retry, Back) · `ProductDetailViewModel` |

Package layout (single module):

```
com.ahmedadeltito.catalog
├── CatalogApp.kt              — Application, owns the DI container
├── AppContainer.kt            — manual DI (Week 3B will replace with Dagger)
├── MainActivity.kt            — Compose entry point
├── domain/                    — pure Kotlin, no framework imports
│   ├── model/{Product, ProductId}
│   ├── error/DomainError      — sealed hierarchy the UI reacts to
│   ├── port/ProductRepositoryPort
│   └── usecase/{ListProductsUseCase, GetProductUseCase}
├── data/                      — Retrofit + Moshi + DTO mapping
│   ├── ProductRepository      — adapter behind the port
│   └── remote/{ApiService, AuthInterceptor, ErrorMapper, dto/, mapper/}
└── ui/
    ├── theme/                 — dark minimal, course palette
    ├── common/ProductImage    — network image with loading/error states
    ├── list/                  — screen + VM + state + intent + nav event
    ├── detail/                — screen + VM + state + intent + nav event
    └── nav/                   — Destinations + AppNavigation
```

---

## Patterns applied (from the Week 1 slide deck)

- **Single Responsibility per file** — every file's name says exactly what lives inside.
- **Sealed `UiState`** covering the four canonical shapes: Empty / Loading / Loaded / Error.
- **UDF flow** — intents flow one way, state flows the other, ViewModels are the only mutators.
- **Constructor injection everywhere** — no globals, no service locators, no `Context` in the domain.
- **Domain-first typing** — `ProductId` value class, `DomainError` sealed hierarchy, `Product` framework-free.
- **Port + adapter** — the domain sees `ProductRepositoryPort`, not `ProductRepository`, not Retrofit.
- **DTO ≠ Domain** — `ProductDto` absorbs the wire format's messiness; `ProductMapper` is the one place we make peace with it.
- **One-shot events vs state** — navigation is a `Channel` event, not part of `UiState`.
- **Every state gets a UI** — even network images: `ProductImage` renders a spinner while loading, a broken-image icon on failure (with the error logged), and a placeholder frame when the URL is null. Same principle as sealed `UiState` — no silent failures.

---

## Running it

1. Copy `local.properties.template` → `local.properties`, fill in `restdb.baseUrl` and `restdb.apiKey` (see [RESTDB_SETUP.md](../RESTDB_SETUP.md)).
2. Set `sdk.dir` in `local.properties` to your Android SDK path.
3. Open in Android Studio (Ladybug or newer) **or** run:

```bash
./gradlew :app:assembleDebug           # build the debug APK
./gradlew :app:testDebugUnitTest       # 28 unit tests
```

Install with `./gradlew :app:installDebug` and launch the "Catalog Journey" app on any API 26+ device.

---

## Tests (28 total, all green)

| Suite                              | Count | What it protects |
|------------------------------------|:----:|------------------|
| `ProductIdTest`                    | 2    | Blank-id guard on the value class |
| `ProductMapperTest`                | 7    | Defaults, null handling, `Parsing` errors |
| `ListProductsUseCaseTest`          | 3    | Happy path, empty result, error passthrough |
| `GetProductUseCaseTest`            | 3    | Happy path, `NotFound`, error passthrough |
| `ProductListViewModelTest`         | 8    | All four `UiState` shapes + Refresh + Retry + Nav event |
| `ProductDetailViewModelTest`       | 5    | Loaded, `NotFound` disables retry, Retry cycle, PopBack event |

Testing stack: **JUnit 4 + MockK + Turbine + Truth + kotlinx-coroutines-test**. Same stack the
Week 9 testing module will formalize — introducing it here keeps future weeks additive rather than
disruptive.

---

## Deliberate non-goals (arriving in later weeks)

| Not here yet         | Where it lands             |
|----------------------|----------------------------|
| Multi-module split   | Week 3A (Modular Structure) |
| Dagger DI            | Week 3B (DI & Dagger)      |
| Room / offline cache | Week 4 (Offline-First)     |
| Full hexagonal ports | Week 5 (Hexagonal & Plugin) |
| Snapshot tests       | Week 9 (Testing Strategies) |
| KMP `commonMain`     | Week 6 (KMP Adoption)      |
| Compose Multiplatform | Week 7 (CMP)              |

Every one of those weeks can be introduced without deleting anything on this branch — that's the
whole point of "stable centers, replaceable edges".

---

## Weekly task (student version)

Pick a new feature (e.g. Categories, Recommendations) and add it to this branch **without breaking
the patterns above**. Grade yourself against the checklist in the Week 1 slide deck (Empty /
Loading / Loaded / Error, sealed intents, port over adapter, DTO ≠ Domain, tests for the VM).
