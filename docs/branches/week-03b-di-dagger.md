# Week 3B — Dependency Injection with Dagger

> _"Every `new` in your composition path is a decision that a caller — someone else, later —
> can't change. A DI graph gives you a place to make those decisions once, together, where
> you can see them all."_

Where Week 3A drew module boundaries but wired them by hand in `KernelContainer`, Week 3B
replaces that hand-typed wiring with a **Dagger `@Component`**. Same features. Same 103 tests
from Week 3A still green, plus a small confidence layer for the new DI plumbing. Zero
behavioural change in the UI.

The point isn't the framework. The point is that **feature registration is now additive**:
adding a screen is one new `@Module` + one line in `@Component(modules = [...])`. The kernel
never grows a per-feature factory method again.

---

## What changed

Three new modules and a rewrite of the composition root:

| Module            | Type                          | Contains                                                       |
|-------------------|-------------------------------|----------------------------------------------------------------|
| `:di-core`        | Android library               | `AppViewModelFactory`, `@ViewModelKey` — the DI vocabulary every feature shares |
| `:toggles-api`    | **Pure Kotlin (JVM)**         | `Toggle<T>`, `Toggles`, `CatalogToggles` (typed feature-flag contract) |
| `:toggles-impl`   | **Pure Kotlin (JVM)**         | `InMemoryToggles`, `TogglesModule`, `ToggleOverrides`          |

Existing modules gained Dagger integration but kept their responsibilities:

| Module              | What was added                                                                     |
|---------------------|------------------------------------------------------------------------------------|
| `:kernel`           | `AppComponent` (the one `@Component`), `LoggingModule`; `KernelContainer` **deleted** |
| `:catalog-impl`     | `CatalogModule` — provides the decorator chain, use cases, and use case bindings   |
| `:network-impl`     | `NetworkModule` — binds `ServiceFactory` to `RetrofitServiceFactory`               |
| `:feature-list`     | `ProductListViewModel` gets `@Inject`; `ListFeatureModule` binds it into the VM map |
| `:feature-search`   | `SearchViewModel` gets `@Inject`; `SearchFeatureModule` mirrors the list module    |
| `:feature-detail`   | `ProductDetailViewModel` uses `@AssistedInject` + `@AssistedFactory` for the runtime `productId` |
| `:app`              | `CatalogApp` builds `DaggerAppComponent`; `AppNavigation` uses `AppViewModelFactory` |

Total: **11 → 14 modules**. All modules except `:catalog-api` and `:testing` now touch Dagger.

`:catalog-api` deliberately does **not** have Dagger — use cases are plain Kotlin classes with
no framework annotations. Their `@Provides` methods live in `CatalogModule` in `:catalog-impl`.
Trades three lines of provider boilerplate for keeping the domain module framework-free —
essential for the Week 6 KMP migration.

> **Heads-up on the taxonomy.** The course's `Hexagonal & Plugin Architecture in Mobile.md`
> prescribes a five-suffix taxonomy (`-api` + `-impl` + `-plugin` + `-toggles` + `-feature`).
> This branch uses **four** — no `-plugin` modules. The Dagger `@Module` code lives inside its
> `-impl` (or `feature-*`) counterpart instead. Deliberate scope call for this branch;
> Week 5 (Hexagonal & Plugin Architecture) does the `-impl` → `-plugin` refactor as its
> opening move. Full discussion in the [taxonomy gap section](#the--plugin-module-split--the-deliberate-gap).

---

## The Dagger concepts this branch teaches, in the order they show up

### 1. `@Inject constructor` — "Dagger, this class knows how to build itself"

`ProductListViewModel` and `SearchViewModel` both look like this now:

```kotlin
class ProductListViewModel @Inject constructor(
    private val listProducts: ListProductsUseCase
) : ViewModel() { ... }
```

Dagger sees `@Inject constructor(...)` and generates a `ProductListViewModel_Factory` that
knows how to build one, provided it can resolve `ListProductsUseCase` (it can, via
`CatalogModule.provideListProductsUseCase`).

### 2. `@Module` + `@Provides` — "Here's how to build this specific type"

When a type isn't yours to annotate (a decorator chain, an interface binding, a third-party
class), you tell Dagger explicitly:

```kotlin
@Module
object CatalogModule {
    @Provides @Singleton
    fun provideProductRepository(
        @Logged logged: ProductRepositoryPort,
        toggles: Toggles
    ): ProductRepositoryPort =
        if (toggles.isEnabled(CatalogToggles.NetworkRetryEnabled)) {
            RetryingProductRepository(delegate = logged, policy = RetryPolicy())
        } else {
            logged
        }
    // ...
}
```

That single method encapsulates a runtime decision (whether to include the retry decorator)
that used to be a hand-typed `if` in `KernelContainer`. Now the decision **is the wiring**.

### 3. `@Binds` — "Here's the interface; here's the implementation"

`NetworkModule` demonstrates the shorter form for pure interface→impl bindings:

```kotlin
@Module
interface NetworkModule {
    @Binds @Singleton
    fun bindServiceFactory(factory: RetrofitServiceFactory): ServiceFactory
}
```

`@Binds` beats `@Provides` when the body would be a one-liner. Zero code generated at the
call site — it's a compile-time cast.

### 4. `@Qualifier` — "Same type, different meanings"

`CatalogModule` binds `ProductRepositoryPort` three times: raw, logging-wrapped,
retry-wrapped. Dagger needs a way to tell them apart when it injects one into another. That's
what `@Qualifier` does:

```kotlin
@Provides @Singleton @Real
fun provideRealRepository(repository: ProductRepository): ProductRepositoryPort = repository

@Provides @Singleton @Logged
fun provideLoggedRepository(
    @Real real: ProductRepositoryPort,
    log: LogSink
): ProductRepositoryPort = LoggingProductRepository(real, log)
```

`@Real` and `@Logged` are hidden — never leak outside `CatalogModule`. Callers ask for the
unqualified `ProductRepositoryPort` (the fully-decorated chain) and never learn about the
layers.

### 5. `@IntoMap` + a custom `@MapKey` — the plugin pattern

`@ViewModelKey` (defined in `:di-core`) is the class-typed key Dagger uses to differentiate
ViewModel entries in a shared map:

```kotlin
@Module
interface ListFeatureModule {
    @Binds @IntoMap @ViewModelKey(ProductListViewModel::class)
    fun bindProductListViewModel(vm: ProductListViewModel): ViewModel
}
```

Every feature module contributes ONE entry into a shared
`Map<Class<out ViewModel>, Provider<ViewModel>>`. `AppViewModelFactory` reads that map without
knowing which VMs are in it — the kernel stops caring about individual features.

**Adding a new screen in Week 4+ is exactly:**
1. Create the feature module with `@Inject constructor(...)` on the VM.
2. Add a `FeatureModule` with the `@Binds @IntoMap @ViewModelKey(...)` line.
3. Add the module class to `AppComponent(modules = [...])`.

That's the entire plugin pattern. No factory method in the kernel, no switch case in nav.

### 6. `@AssistedInject` — for VMs that need a runtime argument

`ProductDetailViewModel` needs the `productId` from the nav back stack. Dagger can't provide
that itself — but with `@AssistedInject`, it generates a factory that takes the runtime arg
and injects everything else:

```kotlin
class ProductDetailViewModel @AssistedInject constructor(
    @Assisted rawProductId: String,
    private val getProduct: GetProductUseCase
) : ViewModel() {
    private val productId = ProductId(rawProductId)

    @AssistedFactory
    interface Factory {
        fun create(rawProductId: String): ProductDetailViewModel
    }
}
```

The nav layer calls `component.productDetailViewModelFactory().create(rawId)`. Everything
non-runtime (`GetProductUseCase`) still comes from the graph.

**Why the assisted arg is `String`, not `ProductId`?** `ProductId` is a Kotlin `value class`.
Kotlin mangles JVM method names of functions that take value-class parameters (e.g.
`create-tXYcb70(String)`), and Dagger's `@AssistedFactory` codegen can't emit overrides for
mangled names. The factory boundary uses `String` (nav args carry Strings anyway) and the VM
wraps into `ProductId` immediately.

### 7. `@BindsInstance` — runtime values into the graph

`HttpClientConfig` (restdb credentials) and `ToggleOverrides` (BuildConfig flag values) are
runtime values, not classes Dagger can construct. `@BindsInstance` lets us hand them to the
graph at build time:

```kotlin
@Component.Factory
interface Factory {
    fun create(
        @BindsInstance config: HttpClientConfig,
        @BindsInstance overrides: ToggleOverrides
    ): AppComponent
}
```

`CatalogApp` reads BuildConfig, builds those two values, hands them to the component. From
that point on, anyone in the graph can `@Inject HttpClientConfig` or `@Inject ToggleOverrides`
without a `@Provides` method existing anywhere.

### 8. Scoping — `@Singleton` (for now)

Every `@Provides` in the app uses `@Singleton`. Since there's exactly one `AppComponent` per
app process, `@Singleton` here means "one instance for the app's lifetime". Custom scopes
(`@FeatureScope` on subcomponents for per-feature caches) are a later-weeks story once we
have per-feature state to justify one.

---

## Feature toggles — a small taxonomy debut

`:toggles-api` and `:toggles-impl` are the first pair of `-api`/`-impl` modules whose sole job
is to gate behaviour. The typed toggle registry:

```kotlin
object CatalogToggles {
    val NetworkRetryEnabled: Toggle<Boolean> = Toggle(
        key = "network_retry_enabled",
        defaultValue = true,
        description = "Wrap ProductRepository in the exponential-backoff retry decorator."
    )
}
```

Set `toggle.networkRetryEnabled=false` in `local.properties`, reinstall, and the decorator
chain in `CatalogModule` becomes `Logging(Real)` instead of `Retrying(Logging(Real))`. **No
`if` in production code paths — the wiring itself changes shape at graph construction time.**

That's a small demo of a big principle: toggles that gate feature availability belong in DI,
not in `if/else` blocks scattered across the codebase.

---

## The one big win: `KernelContainer` is gone

Compare the shape of Week 3A's `KernelContainer.kt`:

```kotlin
// Week 3A
class KernelContainer(baseUrl: String, apiKey: String, enableLogging: Boolean) {
    private val serviceFactory: ServiceFactory by lazy { RetrofitServiceFactory(...) }
    private val realRepository: ProductRepositoryPort by lazy { ProductRepository(serviceFactory) }
    private val loggedRepository: ProductRepositoryPort by lazy { LoggingProductRepository(realRepository, AndroidLogSink) }
    private val productRepository: ProductRepositoryPort by lazy { RetryingProductRepository(loggedRepository, RetryPolicy()) }
    private val listProductsUseCase by lazy { ListProductsUseCase(productRepository) }
    private val getProductUseCase by lazy { GetProductUseCase(productRepository) }
    private val searchProductsUseCase by lazy { SearchProductsUseCase(productRepository) }

    fun productListVmFactory(): ViewModelProvider.Factory = ...
    fun productDetailVmFactory(productId: ProductId): ViewModelProvider.Factory = ...
    fun searchVmFactory(): ViewModelProvider.Factory = ...
}
```

Every new feature grew this file. Every new decorator layer grew this file. Every new use
case grew this file.

Now compare Week 3B's `AppComponent.kt`:

```kotlin
// Week 3B
@Singleton
@Component(modules = [
    NetworkModule::class,
    CatalogModule::class,
    LoggingModule::class,
    TogglesModule::class,
    ListFeatureModule::class,
    SearchFeatureModule::class
])
interface AppComponent {
    fun viewModelFactory(): AppViewModelFactory
    fun productDetailViewModelFactory(): ProductDetailViewModel.Factory

    @Component.Factory
    interface Factory {
        fun create(
            @BindsInstance config: HttpClientConfig,
            @BindsInstance overrides: ToggleOverrides
        ): AppComponent
    }
}
```

Adding a feature next week: one new module, one line in `modules = [...]`. Adding a decorator
layer: one `@Provides` in `CatalogModule`. Adding a use case: one `@Provides` in
`CatalogModule`. The kernel stops being the friction point.

---

## The dependency graph (Week 3B)

```
                                :app
                                  │
              ┌───────────────────┼────────────────────────┐
              │                   │                        │
        :kernel                :feature-*             :ui-common
              │                     \                      │
      ┌───────┼───────┐              \                     │
      │       │       │               \                    │
:catalog-  :network-  :toggles-        \                   │
   impl       impl       impl           \                  │
      │       │       │                  \                 │
      └───────┴───────┴─────────► :catalog-api             │
              │       │                                    │
              │       └──────────► :toggles-api            │
              │                                            │
              └──────────────────► :network-api            │
                                                           │
                    :di-core ◄─────── :feature-*, :kernel ─┘
```

Rules the graph enforces:

- **`-api` modules have no `-impl` awareness.** Ever.
- **`-impl` modules are visible only to `:kernel`.** Feature modules can't see them.
- **`:di-core` is shared vocabulary — Android-shaped, Dagger-shaped, no business logic.**
- **`:app` orchestrates but doesn't own logic** — reads BuildConfig, builds the component,
  hands it to the NavHost. That's it.

Verify with:

```bash
./gradlew :feature-list:dependencies --configuration debugRuntimeClasspath | grep impl
# Empty — feature-list has zero visibility into any -impl module.

./gradlew :catalog-impl:dependencies --configuration runtimeClasspath | grep -i android
# Empty — catalog-impl still has zero Android on its classpath.
```

Both return nothing, same as Week 3A. Adding Dagger didn't leak boundaries.

---

## Test coverage

**113 tests** across 16 files, all green:

- All 103 tests from Week 3A pass unchanged (bar one one-line helper update in
  `ProductDetailViewModelTest` — the assisted-inject constructor now takes `String` instead
  of `ProductId`)
- `InMemoryTogglesTest` — 4 tests covering default fallback, override handling, wrong-type
  handling
- `AppViewModelFactoryTest` — 3 tests covering happy path, missing-binding error message,
  multi-binding lookup

The DI graph itself isn't a runtime concern — Dagger catches missing bindings at compile
time. So there's no "test that the graph builds" — if the build succeeds, the graph is valid.

---

## The weekly task for students

**Before the branch:**

1. Clone the repo, checkout `week-03a-modular-structure`, familiarize yourself with
   `KernelContainer`.
2. Pick a small feature idea you'd add to the app (my example: a `TrendingProducts` screen
   that reads the same repository but sorts by rating × review count).

**On this branch:**

3. Add your feature to Week 3B's Dagger setup:
   - Create `:feature-trending` with `TrendingViewModel @Inject constructor(...)`.
   - Create `TrendingFeatureModule` binding the VM via `@IntoMap @ViewModelKey`.
   - Add one line to `AppComponent(modules = [..., TrendingFeatureModule::class])`.
   - Add one `composable(...)` block in `AppNavigation`.
4. Verify: `KernelContainer` does not exist anymore, and you never had to touch a factory
   method in `:kernel` for your new feature.
5. Add a new `@Provides @Singleton` in `CatalogModule` for a use case your feature needs
   (e.g. `TrendingProductsUseCase`).
6. Flip `CatalogToggles.NetworkRetryEnabled` off in `local.properties` and rebuild. Confirm
   in logcat under the `ProductRepo` tag that failing calls no longer retry.

**Submission** — a PR against your branch showing the diff. Look for these traits in
self-review:

- Zero new methods on `AppComponent`
- Zero manual `new` calls in your feature module
- Feature depends only on `:catalog-api`, `:di-core`, and `:ui-common`
- Every test from Week 3A still passes

---

## What we're intentionally NOT doing this week

### The `-plugin` module split — the deliberate gap

If you have the course's `Hexagonal & Plugin Architecture in Mobile.md` open next to this
branch, you'll notice a taxonomy mismatch. The doc prescribes a **five-suffix taxonomy** —
`-api`, `-impl`, `-plugin`, `-toggles`, `-feature`. This branch uses **four** — no `-plugin`
modules exist.

Instead, the Dagger `@Module` code (`CatalogModule`, `NetworkModule`, `TogglesModule`,
`ListFeatureModule`, `SearchFeatureModule`, `LoggingModule`) lives inside its natural home:

- `CatalogModule.kt` → inside `:catalog-impl`
- `NetworkModule.kt` → inside `:network-impl`
- `TogglesModule.kt` → inside `:toggles-impl`
- `ListFeatureModule.kt` → inside `:feature-list`
- `SearchFeatureModule.kt` → inside `:feature-search`
- `LoggingModule.kt` → inside `:kernel`

**Per the doc's ideal**, those Dagger modules should each move into a dedicated `-plugin`
sibling (`:catalog-plugin`, `:network-plugin`, `:toggles-plugin`, `:feature-list-plugin`, etc.)
so that `-impl` modules stay pure adapters with no Dagger annotations on their classpath.

**Why the shortcut this week?** Week 3B's teaching goal is Dagger fundamentals — `@Component`,
multibindings, `@AssistedInject`, `@Qualifier`, `@BindsInstance`. Bundling `@Module` code
inside `-impl` keeps the module count at 14 (was 11) instead of ~20, so the branch stays
focused on the Dagger concepts rather than the module ceremony.

**What this costs us**, and where it gets paid back:

1. **Week 6 (KMP) will feel this.** Dagger doesn't work in `commonMain`. To migrate
   `:catalog-impl` into KMP-shared code, the Dagger `@Module` has to move out first.
   That's the `-plugin` split — done at Week 5 exactly so Week 6 lands cleanly.
2. **Alternative impls are less swappable today.** Adding a `:catalog-impl-cached` in
   Week 4 will require duplicating the `@Module` wiring (or editing `CatalogModule`).
   Once Week 5 does the split, alternatives become drop-in.
3. **The taxonomy mismatch is a real credibility gap.** Called out in this doc up-front so
   students expect the follow-up in Week 5 rather than wondering why the sample app
   deviates from the reference doc.

**Week 5** — Hexagonal & Plugin Architecture — is where this gets fixed properly. That
branch will:

- Refactor every `-impl` module by extracting its `@Module` into a new `-plugin` sibling
- Introduce the `KernelPlugin<Dependency, Component>` contract from section 6.1 of the doc
- Add cross-cutting plugin modules (analytics, deep-links) that demonstrate the pattern's
  full payoff — `@IntoSet FeatureRegistration`, subcomponents, feature-level scoping

The refactor itself is a great teaching moment: **watch what changes when we split**, and
you'll see exactly why the doc prescribes the taxonomy that way.

### Other deferrals

- **Per-feature `-api`/`-impl` split.** Would work cleanly, but tripling module count would
  obscure the DI lesson. Revisit in Week 5 alongside the `-plugin` refactor if it earns its
  keep.
- **Subcomponents / custom scopes.** `@Singleton` is enough at this size. Introducing
  `@FeatureScope` for per-feature caches waits until Week 5's plugin architecture, where the
  pain justifies the tool.
- **Autowired NavHost via `@IntoSet FeatureEntry`.** The plugin pattern is complete on the DI
  side (`@IntoMap` for VMs); the nav side still hand-lists routes. A `NavigationCoordinator`
  abstraction that removes even the `composable(...)` calls is a Week 5 story.
- **A remote-backed `Toggles` implementation.** `InMemoryToggles` fed by BuildConfig covers
  the demo. A `RemoteToggles` reading Firebase Remote Config drops in as a new
  `:toggles-impl-remote` module with zero code changes above the kernel.
- **Compile-time verification of the `-impl` visibility rule.** Still human-enforced via
  module dependencies. A convention plugin that catches `implementation(project(":*-impl"))`
  in feature modules is worth building later.

---

## Reading order for anyone new to this branch

1. `docs/branches/week-03a-modular-structure.md` — the taxonomy this week builds on.
2. `settings.gradle.kts` — see the 14 modules and their intended roles.
3. `kernel/AppComponent.kt` — the assembly point. Every other Dagger file downstream connects
   through here.
4. `di-core/ViewModelKey.kt` + `AppViewModelFactory.kt` — the plugin vocabulary.
5. `catalog-impl/CatalogModule.kt` — where every `@Provides` variety shows up in one file.
6. `feature-list/ListFeatureModule.kt` (or search) — how a feature registers itself.
7. `feature-detail/ProductDetailViewModel.kt` — how `@AssistedInject` handles runtime args.
8. `app/CatalogApp.kt` — how the component is built and how runtime values flow via
   `@BindsInstance`.
9. `toggles-impl/` — the smallest complete `-api`/`-impl` pair in the codebase.

**Version:** `0.4.0-week3b` — tag `v3.0-week3b`.
