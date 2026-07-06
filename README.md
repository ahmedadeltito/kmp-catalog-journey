# kmp-catalog-journey

A production-grade mobile catalog app, built branch-by-branch to demonstrate every concept from the [Mobile Architecture Course](#the-course). Each branch is a checkpoint in the app's evolution — clone one, run it, read the diff back to the previous branch, and you'll see exactly how each architectural decision changes the code.

By the final branch, this is a **Kotlin Multiplatform** app with **shared UI on iOS via Compose Multiplatform**, following hexagonal + plugin architecture, offline-first data, Dagger DI, and a comprehensive test suite.

**Backend:** [restdb.io](https://restdb.io) — free tier, students provision their own database following [`docs/RESTDB_SETUP.md`](docs/RESTDB_SETUP.md).

**Target platforms:** Android (all branches), iOS (from Week 6 onward).

**Language:** Kotlin, then Kotlin Multiplatform + a minimal SwiftUI shell.

> **You are on `week-05-hexagonal-plugin`.** Every `-impl` module is now Dagger-free — Dagger `@Module`s moved into sibling `-plugin` modules. A `KernelPlugin<Dep, Component>` contract formalises how the composition root discovers plugins. A new **Cart** tab is added the honest way: it depends on a `ProductLookupPort` in `:shared-api` (never on `:catalog-api`), and `:catalog-plugin` provides the adapter — proving cross-feature communication can happen without cross-feature dependencies. Two new cross-cutting plugins ship: `:analytics-plugin` (fan-out `@IntoSet<AnalyticsSink>`) and `:deep-links-plugin` (`@IntoMap<String, DeepLinkHandler>` for URL routing). Contract tests (`ProductCacheContract`, `FavoriteCacheContract`) run against both Room and in-memory impls to prove the port really is a port. **17 → 32 modules, 170 tests all green.** Read [`docs/branches/week-05-hexagonal-plugin.md`](docs/branches/week-05-hexagonal-plugin.md) for the full walkthrough.

---

## Why this repo exists

Most sample apps show ONE state — the "finished" app. This one shows the JOURNEY. Every branch is a real checkpoint. The DIFF between two branches is a teaching document. The PR body for each branch's merge (`week-XX → week-XX-1`) is the lesson.

If you want to learn how a real app evolves from a single feature into a KMP + CMP system with all the modularity, DI, testing, and offline-first patterns baked in — check out any branch, `./gradlew installDebug`, and read the code.

---

## Quick start

**Prerequisites:**
- Android Studio Ladybug (2024.2) or newer — for Weeks 1–5
- Xcode 15+ — required from Week 6 onward for iOS builds
- JDK 17
- A free restdb.io account (free tier covers all course needs)

**Setup:**

1. Clone the repo and check out the branch you want to explore:
   ```bash
   git clone https://github.com/ahmedadeltito/kmp-catalog-journey.git
   cd kmp-catalog-journey
   git checkout week-01-feature-design   # or any other branch
   ```

2. Set up the backend by following [`docs/RESTDB_SETUP.md`](docs/RESTDB_SETUP.md). Takes ~10 minutes.

3. Copy `local.properties.template` to `local.properties` and fill in your restdb.io URL + API key.

4. Open the project in Android Studio and run:
   ```bash
   ./gradlew installDebug
   ```

   For iOS (Week 6+):
   ```bash
   cd iosApp && open iosApp.xcodeproj
   # Then hit Cmd+R in Xcode
   ```

---

## The branch guide (short version)

Nine branches, cumulative. Each branch has everything from previous weeks PLUS the new week's concepts. Read the full guide in [`docs/BRANCH_GUIDE.md`](docs/BRANCH_GUIDE.md).

| Branch | Ships | Teaches |
| :---- | :---- | :---- |
| `main` | PRD + AI conventions + this README | The starting point — no code yet |
| [`week-01-feature-design`](../../tree/week-01-feature-design) | Product List + Product Detail | Feature design principles in a single module — SOLID, UDF, testability |
| [`week-02-design-patterns`](../../tree/week-02-design-patterns) | Search feature + State pattern in detail | Real-world design patterns (Strategy, State, Factory, Decorator) |
| [`week-03a-modular-structure`](../../tree/week-03a-modular-structure) | Multi-module refactor | The 5-suffix taxonomy (`-feature`/`-plugin`/`-toggles` + `-api`/`-impl`) |
| [`week-03b-di-dagger`](../../tree/week-03b-di-dagger) | Dagger @Component + `:di-core` + `:toggles-*` | DI/inversion, `@Provides`/`@Binds`/`@Qualifier`, multibindings, `@AssistedInject`, `@BindsInstance` |
| [`week-04-offline-first`](../../tree/week-04-offline-first) | Favorites + Room cache + WorkManager | Local-first data, optimistic updates with rollback, sync |
| [`week-05-hexagonal-plugin`](../../tree/week-05-hexagonal-plugin) | Cart (cross-feature) + Plugins | Ports & adapters, contract tests, plugin architecture |
| [`week-06-kmp-adoption`](../../tree/week-06-kmp-adoption) | `product-catalog-shared` KMP module | Sharing domain logic between Android and iOS |
| [`week-07-cmp-full-stack`](../../tree/week-07-cmp-full-stack) | Compose Multiplatform + SwiftUI shell + Profile | Shared UI across platforms + iOS-native hybrid |
| [`week-09-testing`](../../tree/week-09-testing) | Comprehensive test suite | Full pyramid — unit + integration + snapshot + contract + wide-boundary |

Every branch has an associated PR (`week-XX → previous-branch`) with a teaching-oriented body: what this teaches, diff summary, linked reference doc, and a "try it yourself" challenge.

---

## Architecture at a glance

By the final branch, the app looks like this:

```
App (Android + iOS)
    ↓
Kernel (Dagger composition root — additive feature registration)
    ↓
Feature-plugins (product-catalog, favorites, cart, search, profile)
    ↓
Feature domain layers (in commonMain — shared across platforms)
    ↓
Core libraries (network-api/impl/plugin, analytics-*, logging-*, storage-*)
```

See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) for the full picture — module diagram, dependency direction rules, and how each week's concepts stack on top of the previous.

---

## Course materials

Enrolled students receive an **AI Skills Pack** — a set of skills, rules, and prompts that make any AI coding assistant (Cursor, Claude Code, Windsurf, Copilot, or web chat) course-native. Ask in the course Discord for setup instructions.

---

## Weekly student task

Each branch corresponds to a course week. The task for each week is:

1. Check out the previous week's branch (e.g. `week-01-feature-design`).
2. Implement the current week's concept yourself, in your own commits.
3. Open a PR against `week-XX-yours` in your fork.
4. Compare your implementation against my branch (`week-02-design-patterns`, etc.).
5. Discuss trade-offs in the Discord.

The point is not to copy my branch — it's to attempt the transformation yourself, then compare.

---

## Repo layout (this branch)

```
kmp-catalog-journey/
├── README.md                          ← you are here
├── LICENSE
├── local.properties.template          ← template for restdb.io keys
├── settings.gradle.kts / build.gradle.kts / gradle.properties
├── gradle/libs.versions.toml          ← version catalog
├── gradlew, gradlew.bat, gradle/wrapper/
├── docs/
│   ├── PRD.md                         ← product requirements
│   ├── ARCHITECTURE.md                ← target architecture
│   ├── BRANCH_GUIDE.md                ← detailed branch walkthrough
│   ├── RESTDB_SETUP.md                ← backend setup
│   └── branches/
│       ├── week-01-feature-design.md
│       ├── week-02-design-patterns.md
│       ├── week-03a-modular-structure.md
│       ├── week-03b-di-dagger.md
│       ├── week-04-offline-first.md
│       └── week-05-hexagonal-plugin.md     ← this branch, explained
│
├── app/                               ← thin Android shell + deep-link resolution + analytics wiring
├── kernel/                            ← composition root: AppComponent (composes -plugin modules), workers, sync module
├── di-core/                           ← shared DI vocabulary (AppViewModelFactory, @ViewModelKey)
├── plugin-api/                        ← pure Kotlin: KernelPlugin<Dependency, Component> contract
├── shared-api/                        ← pure Kotlin: ProductLookupPort + ProductDisplayInfo (cross-feature)
├── ui-common/                         ← theme + shared composables (ProductImage, ProductRow)
│
├── feature-list/                      ← Product List: cache-backed VM + heart icons on rows
├── feature-list-plugin/               ← Dagger @Module for ListViewModel multibinding
├── feature-detail/                    ← Product Detail: cache-backed VM + heart in top app bar
├── feature-detail-plugin/             ← Dagger @Module for DetailViewModel multibinding
├── feature-search/                    ← Search: cache-snapshot search + favorite-aware results
├── feature-search-plugin/             ← Dagger @Module for SearchViewModel multibinding
├── feature-favorites/                 ← Favorites: observes product cache × favorites set
├── feature-favorites-plugin/          ← Dagger @Module for FavoritesViewModel multibinding
├── feature-cart/                      ← NEW: Cart screen + CartRepositoryPort + CartSnapshot
├── feature-cart-plugin/               ← NEW: CartRepository adapter + CartDeepLinkHandler + Dagger module
│
├── catalog-api/                       ← pure Kotlin: domain models + ports (Flow-based) + use cases + SyncScheduler port
├── catalog-impl/                      ← pure Kotlin, Dagger-free: cache-first ProductRepository + FavoriteRepository + decorators
├── catalog-plugin/                    ← NEW: CatalogModule (Dagger @Provides) + ProductLookupAdapter
│
├── storage-api/                       ← pure Kotlin: ProductCache + FavoriteCache + CartCache ports
├── storage-impl/                      ← Android library, Dagger-free: Room DB + DAOs + cache impls
├── storage-plugin/                    ← NEW: StorageModule + StoragePlugin + StorageDependencies (needs Context)
│
├── network-api/                       ← pure Kotlin: ServiceFactory + NetworkComponent contracts
├── network-impl/                      ← pure Kotlin, Dagger-free: Retrofit + OkHttp + Moshi
├── network-plugin/                    ← NEW: NetworkModule + NetworkPlugin
│
├── toggles-api/                       ← pure Kotlin: Toggle<T> + Toggles + TogglesComponent
├── toggles-impl/                      ← pure Kotlin, Dagger-free: InMemoryToggles
├── toggles-plugin/                    ← NEW: TogglesModule + TogglesPlugin
│
├── analytics-api/                     ← NEW: AnalyticsSink + AnalyticsEvent sealed hierarchy
├── analytics-plugin/                  ← NEW: FanOutAnalyticsSink + @IntoSet multibinding
├── deep-links-api/                    ← NEW: DeepLinkHandler + DeepLinkUri + DeepLinkDispatcher
├── deep-links-plugin/                 ← NEW: MapBackedDeepLinkDispatcher + @IntoMap multibinding
│
└── testing/                           ← pure Kotlin: SampleProducts, fakes, MainDispatcherRule,
                                          InMemory cache impls, ProductCacheContract, FavoriteCacheContract
```

Week 5 grows the module list from 17 to 32: extracts every Dagger `@Module` into a sibling `-plugin` module, adds the Cart feature with cross-feature communication through `:shared-api`, ships two new cross-cutting plugins (analytics + deep-links), and adds contract tests that run against both Room and in-memory cache impls.

---

## The course

This app is the practical companion to the **Mobile Architecture Course** — an 8-week (+1 bonus) cohort for experienced Android engineers who want production-grade architecture skills. Topics covered across the branches:

- Feature design principles (Week 1)
- Mobile design patterns (Week 2)
- Modular structure + dependency boundaries (Week 3)
- Dependency injection + Dagger (Week 3B)
- Offline-first data (Week 4)
- Hexagonal + plugin architecture (Week 5)
- KMP adoption (Week 6)
- Compose Multiplatform (Week 7)
- Comprehensive testing (Week 9 bonus)

Course docs live separately — this repo is the code companion.

---

## Contributing

This repo is primarily a teaching artifact — but PRs improving clarity, catching bugs, or adding better tests are welcome.

- Open an issue first for anything larger than a docs typo.
- Follow the architecture conventions in [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md).
- Use conventional commits (`feat(scope): ...`, `fix(scope): ...`, `docs: ...`).

---

## License

MIT — see [`LICENSE`](LICENSE). Use it in your own courses, fork it for your team, adapt it for your own onboarding materials. Attribution appreciated but not required.

---

## Contact

- **Author:** Ahmed Adel Tito
- **GitHub:** [@ahmedadeltito](https://github.com/ahmedadeltito)
- **Course:** [Mobile Architecture Course](#the-course) — see enrollment info in the Discord

---

*"The goal was never to build apps. It was to build production-grade mobile systems."*
