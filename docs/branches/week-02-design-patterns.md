# Week 2 — Mobile Design Patterns (Applied, Not Academic)

**Branch:** `week-02-design-patterns` &nbsp;·&nbsp; **Tag:** `v2.0-week2` &nbsp;·&nbsp; **Builds on:** [`week-01-feature-design`](week-01-feature-design.md)

Four Gang-of-Four patterns applied to the parts of the app that actually needed them — not
sprinkled around as "look, I know patterns". Each one earns its place by making a specific piece
of code easier to extend, test, or reason about.

---

## The four patterns and where they landed

| Pattern       | Where                                            | Payoff                                                                                                              |
|---------------|--------------------------------------------------|---------------------------------------------------------------------------------------------------------------------|
| **State**     | `domain/model/StockState.kt` → Product Detail CTA | Adding a new stock variant (`Preorder`, `Discontinued`, `Waitlist`) is a new class + a new `when` branch — compiler tells you where. |
| **Strategy**  | `domain/search/SortStrategy.kt` (3 impls)        | Adding a fourth sort order is a new class, no `when`/`if` growth. Tests are trivially parameterised.                |
| **Factory**   | `domain/search/SearchQueryFactory.kt`            | One place to evolve the search grammar. UI stays "text in, `SearchQuery` out".                                       |
| **Decorator** | `data/decorator/LoggingProductRepository.kt` + `RetryingProductRepository.kt` | Cross-cutting concerns (observability, retries) added without touching the real repository or the use cases. |

---

## What's new in the app

### Search feature (Strategy + Factory + a new screen)

New route in a two-tab bottom nav (`Catalog | Search`). The Search screen:

- Debounced text input (300 ms) — no server hit per keystroke.
- Free-text query matches product `name` and `description`.
- Prefix `category:xxx` filters by exact category (`category:kitchen`, `category:electronics`, …).
- Sort chip row (Relevance / Price: low → high / Top rated) driven by [`SortStrategy`](../../app/src/main/kotlin/com/ahmedadeltito/catalog/domain/search/SortStrategy.kt).
- Five explicit UI states — `Idle` / `Loading` / `Loaded` / `NoMatches` / `Error` — so "no query yet" and "query returned nothing" render differently.
- Sort changes on a `Loaded` state re-sort the current results *locally* (no extra network call). Same query with a new sort is instant.

### Product Detail CTA (State pattern)

The Detail screen no longer has `if (product.inStock)` predicates. It hands the `Product` to
`StockState.from(product)` and delegates to the resulting variant. Three variants ship:

| `StockState`         | Trigger                                       | CTA                                    |
|----------------------|-----------------------------------------------|----------------------------------------|
| `InStock`            | `stockCount > 5` OR `stockCount == null && inStock == true` | "Add to Cart" (green)                  |
| `LowStock(remaining)`| `1 <= stockCount <= 5`                        | "Add to Cart — Only N left" (warning)  |
| `OutOfStock`         | `stockCount == 0` OR `stockCount == null && inStock == false` | "Notify Me When Back" (muted)          |

Falls back gracefully when restdb doesn't carry `stockCount` — the old boolean flag still works.
`docs/RESTDB_SETUP.md` explains how to add the new field.

### Repository decorator stack

Composition root now wires:

```
Retrying(Logging(ProductRepository))
```

- **`LoggingProductRepository`** — logs each call with elapsed time to logcat (`adb logcat -s ProductRepo`). Testable via an injectable `LogSink` interface — no Robolectric needed.
- **`RetryingProductRepository`** + **`RetryPolicy`** — exponential backoff on transient failures (`DomainError.Network`, `DomainError.Server`), immediate failure on non-transient ones (`NotFound`, `Parsing`, `Unknown`). Same shape as Week 4's WorkManager retry will use.

Order matters: `Retrying(Logging(Real))` means we log every individual attempt. Flip it to
`Logging(Retrying(Real))` and you'd see one aggregate line per successful chain — useful, just
different. That's the whole point of decorators being composable.

---

## Package layout (delta from Week 1)

```
com.ahmedadeltito.catalog
├── domain/
│   ├── model/
│   │   ├── Product.kt              (+ rating, category, stockCount)
│   │   └── StockState.kt           NEW  ← State pattern
│   ├── port/ProductRepositoryPort.kt  (+ searchProducts)
│   ├── search/                     NEW folder
│   │   ├── SearchQuery.kt          ← sealed hierarchy
│   │   ├── SearchQueryFactory.kt   ← Factory pattern
│   │   └── SortStrategy.kt         ← Strategy pattern (+ 3 impls)
│   └── usecase/SearchProductsUseCase.kt  NEW
├── data/
│   ├── decorator/                  NEW folder
│   │   ├── LoggingProductRepository.kt
│   │   ├── RetryPolicy.kt
│   │   └── RetryingProductRepository.kt
│   └── ProductRepository.kt        (+ searchProducts)
├── ui/
│   ├── nav/
│   │   ├── AppNavigation.kt        (bottom-bar shell)
│   │   ├── BottomTab.kt            NEW
│   │   └── Destinations.kt         (+ SEARCH, BOTTOM_BAR_ROUTES)
│   ├── search/                     NEW folder
│   │   ├── SearchScreen.kt
│   │   ├── SearchViewModel.kt
│   │   ├── SearchUiState.kt
│   │   ├── SearchUiIntent.kt
│   │   └── SearchNavEvent.kt
│   ├── list/ProductListScreen.kt   (contentPadding wiring for bottom nav)
│   └── detail/ProductDetailScreen.kt  (StockCta dispatcher + rating row)
└── AppContainer.kt                 (decorator stack, searchVmFactory)
```

---

## Tests (80 total, all green — +52 on Week 1's 28)

| Suite                                | Count | Focus                                                                            |
|--------------------------------------|:----:|-----------------------------------------------------------------------------------|
| `StockStateTest`                     | 6    | Factory rules, LowStock invariant, threshold behaviour                            |
| `SearchQueryFactoryTest`             | 7    | All grammar variants, case-insensitivity, malformed input                         |
| `SortStrategyTest`                   | 6    | Each strategy's ordering + shared invariants (size preservation, empty input)     |
| `SearchProductsUseCaseTest`          | 5    | Empty short-circuit, query variants, sort composition, error passthrough          |
| `LoggingProductRepositoryTest`       | 4    | Delegate transparency, log content on success + failure                           |
| `RetryPolicyTest`                    | 4    | Exponential math, delay cap, invalid config                                       |
| `RetryingProductRepositoryTest`      | 7    | Retries transient, does NOT retry non-transient, backoff timing via `advanceTimeBy` |
| `SearchViewModelTest`                | 10   | Every state transition + sort-on-Loaded (no extra network hit) + nav event        |
| `ProductMapperTest`                  | +3   | New tests for `rating` clamp, `category` normalisation, `stockCount` validity      |
| *(all Week 1 tests still passing)*   | 28   | —                                                                                 |
| **Total**                            | **80** | —                                                                               |

Testing highlight: `RetryingProductRepositoryTest` uses `runTest` + `currentTime` to assert
exponential backoff **without any real waits** — the whole suite runs in a few hundred ms of
wall-clock time. Same pattern Week 9 will formalise.

---

## Running it

```bash
./gradlew :app:testDebugUnitTest    # 80 green
./gradlew :app:installDebug         # bottom nav appears, Search tab is functional
```

Watch the decorator chain in action:

```bash
adb logcat -s ProductRepo:*         # see every repository call + duration
```

If your restdb rows don't have `stockCount`, all products render as **InStock**. Add
`stockCount` to a couple of records to see the LowStock / OutOfStock CTAs (see
`docs/RESTDB_SETUP.md`).

---

## Deliberate non-goals (arriving in later weeks)

| Not here yet                          | Where it lands                     |
|---------------------------------------|------------------------------------|
| Multi-module split                    | Week 3A (Modular Structure)        |
| Dagger DI (replaces `AppContainer`)   | Week 3B (DI & Dagger)              |
| Room cache decorator                  | Week 4 (Offline-First)             |
| WorkManager sync (with same retry model) | Week 4                          |
| Full hexagonal ports (contract tests) | Week 5 (Hexagonal & Plugin)        |
| Add-to-cart wiring (currently a no-op) | Week 5 (Cart cross-feature)       |

---

## Weekly task (student version)

Pick one and apply it to your fork:

1. **Add a fourth `SortStrategy`** — e.g. `ByNameAsc` or `ByPopularity`. Should be one new class,
   one test file, and one line in `SortStrategy.ALL`. Grade yourself: did you touch anything else?
2. **Add a new `StockState`** — e.g. `Preorder(availableOn: LocalDate)`. Extend the factory rules,
   let the compiler tell you every place the `when` needs a new branch, add the CTA.
3. **Add a third decorator** — e.g. `MetricsProductRepository` that emits fake metrics on each
   call. Wire it into the composition root without touching the ViewModels or use cases.

The theme is the same across all three: **your change should be small and localised**. If it's
not, one of the patterns wasn't applied properly.
