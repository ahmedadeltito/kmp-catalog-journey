# Product Requirements — `kmp-catalog-journey`

**Product name:** Catalog Journey
**Owner:** [@ahmedadeltito](https://github.com/ahmedadeltito)
**Status:** Living document — evolves with each course week
**Last updated:** Week of course kickoff

---

## 1. Product overview

**Catalog Journey** is a mobile product-catalog app that lets users browse, search, favorite, and add products to a cart. It runs on Android and iOS, with the same business logic and UI written once in Kotlin.

It exists to demonstrate **every architectural concept from the Mobile Architecture Course**. The product itself is intentionally straightforward — the interesting artifact is the code, its structure, and its evolution across nine branches.

---

## 2. Users

**Primary user — Alex the shopper.**
- 25–40 years old, mid-tier smartphone (Android or iOS).
- Browses in short sessions (2–5 min) on their commute or during breaks.
- Expects offline browsing when the connection is spotty.
- Expects any tap to feel instant — no spinners for interactions like favoriting.
- Doesn't care about accounts for casual browsing but wants a saved cart if they come back.

**Secondary user — engineering student (you).**
- Reading the code branch by branch to learn architecture patterns.
- Cloning the repo, running it, comparing branches, filing PRs.
- Expects the code to compile, tests to pass, and the app to run on a physical device.

---

## 3. Features

Six features across the branches. Each is introduced in a specific week and refined in later weeks.

### F1 — Product List (Week 1)

Users see a scrollable list of products. Each list item shows: image, name, price, in-stock badge, rating.

- Pull-to-refresh triggers a fresh network fetch.
- Tapping an item opens Product Detail.
- List loads within 1 second of screen open when cached; within 3 seconds cold.

### F2 — Product Detail (Week 1)

Users see the full detail of a single product: image gallery, name, description, price, category, rating, in-stock, favorite toggle, add-to-cart button.

- Detail loads within 500ms when cached.
- Favorite toggle is optimistic (Week 4+) — updates instantly on tap.
- Add-to-cart appears in Week 5 alongside the Cart feature.

### F3 — Search (Week 2)

Users can search products by name.

- Debounced input (300ms) — no request per keystroke.
- Results list uses the same layout as Product List.
- Sort options: Relevance (default), Price Low→High, Price High→Low, Rating (Strategy pattern demo).
- Filter options: In stock only, Rating ≥ 4 (adds to Strategy).
- Empty state when no results.

### F4 — Favorites (Week 4)

Users can mark products as favorites and browse their favorites list.

- Toggle from Product Detail OR from a heart icon on List items.
- Instant UI update (optimistic write with rollback).
- Favorites persist across app restarts.
- Favorites screen accessible from bottom nav.
- Works offline — cached favorites always visible.

### F5 — Cart (Week 5)

Users can add products to a cart and see cart totals.

- Add from Product Detail. Increment/decrement on the Cart screen.
- Cart total updates reactively as items change.
- Cart persists across app restarts.
- Cart screen accessible from bottom nav.
- **Cross-feature dependency:** Cart shows product names/prices, which come from the Product Catalog feature via a shared port (Week 5 teaching hook).

### F6 — Profile (Week 7)

Users see a static profile screen with app version, cache stats, and toggles for feature flags exposed at runtime.

- Simplest feature — exists to demonstrate the **hybrid iOS pattern**: on iOS, this screen is built with native SwiftUI, not shared Compose. Shows how CMP supports partial adoption.

---

## 4. Non-functional requirements

### NFR1 — Offline-first
- Any screen that has cached data must render that data before any network call.
- App must be usable in airplane mode after the first successful load.

### NFR2 — Testable
- Every feature vertical has ≥1 wide-boundary integration test.
- Every screen has snapshot tests covering Empty / Loading / Loaded / Error states.
- Ports with multiple implementations have contract tests.

### NFR3 — KMP-portable (from Week 6)
- Business logic (use cases, repositories, view state) lives in `commonMain`.
- No Android framework imports in `commonMain`.
- Same test suite runs on Android + iOS.

### NFR4 — Additive extension
- Adding a new feature must NOT require modifying the kernel — only adding a `@Binds @IntoSet FeatureRegistration`.
- Adding a new deep link must NOT require modifying a central `switch` — only adding a `@Binds @IntoMap DeepLinkHandler`.

### NFR5 — Performance
- App cold start < 2 seconds on a mid-tier device (Pixel 5 as baseline).
- List scroll: no dropped frames on Pixel 5.
- Cache-warm screen open: < 500ms.

### NFR6 — Sync durability
- Any user write (favorite toggle, cart add) survives:
  - Network failure — retried via WorkManager with exponential backoff.
  - App kill during write — WorkManager resumes on next network availability.
- User sees a clear error if a write fails permanently.

### NFR7 — Type safety
- No `Any`, no `String` where a typed value class would do.
- Domain errors are sealed types, not raw exceptions.

---

## 5. Success criteria per branch

Each branch is "done" when:

| Branch | Done means |
| :---- | :---- |
| `main` | Docs published, restdb.io setup works end-to-end for a student following the guide, AI conventions load correctly in Cursor + Claude Code. |
| `week-01-feature-design` | Single-module app compiles + runs. List + Detail work end-to-end against restdb.io. Unit tests exist for domain classes. |
| `week-02-design-patterns` | Search feature works. State pattern visible in Product Detail. Strategy pattern powers sort/filter. Factory pattern creates API service. |
| `week-03a-modular-structure` | Codebase split into `-feature`/`-plugin`/`-toggles` per feature + core `-api`/`-impl`/`-plugin`. Gradle build still under 30s incremental. |
| `week-03b-di-dagger` | Dagger wired with FeatureDependencies factory per feature. Multibindings register features additively. Custom scopes (`@Singleton` at kernel, `@FeatureScope` at feature). |
| `week-04-offline-first` | Favorites feature works. Optimistic updates + rollback. Room caching. Products browsable offline. WorkManager retries favorite writes on failure. |
| `week-05-hexagonal-plugin` | Cart feature works with cross-feature port to catalog. Contract tests pass for all repository ports. 2 plugins registered (analytics-events, deep-links). |
| `week-06-kmp-adoption` | `product-catalog-shared` module compiles for `iosArm64` + `iosSimulatorArm64`. Shared use cases + repositories in `commonMain`. Framework build published for iOS. |
| `week-07-cmp-full-stack` | ProductList + ProductDetail render on both Android AND iOS from shared Compose code. iOS app has native SwiftUI Profile. Full app runs on iOS simulator. |
| `week-09-testing` | Full test pyramid: ≥60% unit, ≥25% integration (wide-boundary), snapshot coverage for every screen at 4 states, contract tests for every multi-impl port. CI runs all tiers green. |

---

## 6. Non-goals

Things this app deliberately does NOT do:

- **Real payments.** Cart totals are shown but there's no checkout flow.
- **User accounts.** Data is per-device. Adding auth would distract from architecture.
- **Push notifications.** Adds platform complexity without teaching value.
- **Analytics platform integration.** We use a `SpyAnalytics` in tests and an in-app debug screen — no Firebase / Amplitude / etc.
- **Server logic.** restdb.io gives us CRUD; we don't build a real backend. Business logic lives in the app.
- **Localization.** English-only for the code samples. Discussion of i18n is in course docs, not in this repo.
- **Accessibility.** Basic Compose semantics only. A dedicated a11y week could be added; for the current course, out of scope.

---

## 7. Data model (backend — restdb.io)

Two collections. See [`RESTDB_SETUP.md`](RESTDB_SETUP.md) for the full schema definition.

### `products` (all branches)

| Field | Type | Required | Purpose |
| :---- | :---- | :---- | :---- |
| `_id` | string (auto) | ✅ | restdb primary key |
| `name` | string | ✅ | Product display name |
| `description` | text | ✅ | Multi-line description |
| `priceCents` | integer | ✅ | Price in smallest currency unit |
| `currency` | string | ✅ | ISO-4217 code (default "USD") |
| `imageUrl` | string | ✅ | Public URL to product image |
| `category` | string | ✅ | Simple category tag |
| `inStock` | boolean | ✅ | Availability |
| `rating` | float | ✅ | 0.0–5.0 |
| `createdAt` | datetime | auto | Server timestamp |

### `orders` (Week 5+)

| Field | Type | Required | Purpose |
| :---- | :---- | :---- | :---- |
| `_id` | string (auto) | ✅ | restdb primary key |
| `deviceId` | string | ✅ | Anonymous per-device identifier |
| `items` | array<object> | ✅ | `[{productId, quantity, priceCentsAtTime}]` |
| `status` | string | ✅ | `active` / `checked_out` |
| `createdAt` | datetime | auto | Server timestamp |

For favorites and search, we use restdb.io's built-in query API — no separate collection needed.

---

## 8. Open questions

Track questions we discuss during the cohort. Answers get folded into subsequent branches.

- **Q1 (Week 5):** Should cart items reference the product by `productId` only, or snapshot the price + name at add time? *Current answer: snapshot at add time so cart totals are stable if product price changes.*
- **Q2 (Week 6):** For KMP, should we use SQLDelight everywhere or keep Room on Android + SQLDelight on iOS? *Current answer: SQLDelight everywhere from Week 6 — simpler mental model, one query language.*
- **Q3 (Week 7):** Should the Profile feature be shared Compose OR native per platform? *Current answer: NATIVE per platform (SwiftUI on iOS) — demonstrates the hybrid CMP pattern deliberately.*

Add new questions as they come up in the cohort — this is a living doc.

---

## 9. Change log

Each branch will append to this section noting what changed at the PRD level (features added, non-goals updated, data model evolved).

- **`main`** — Initial PRD published.
- (subsequent branches append here)
