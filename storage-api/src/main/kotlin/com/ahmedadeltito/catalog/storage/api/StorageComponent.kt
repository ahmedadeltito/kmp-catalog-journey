package com.ahmedadeltito.catalog.storage.api

/**
 * What the storage plugin exposes to the rest of the app: two caches, both `@Singleton`.
 *
 * Everything the app persists on-device (products, favorites, and — from Week 5 onward —
 * cart items) flows through a single plugin so that the Room database, the DAOs, and the
 * schema migrations live in exactly one place. Consumers only see the port interfaces,
 * never Room itself.
 */
interface StorageComponent {

    val productCache: ProductCache

    val favoriteCache: FavoriteCache

    /** Cart persistence — a [CartCache] backed by Room (Week 5). */
    val cartCache: CartCache
}

// StorageDependencies is defined in :storage-plugin because it needs a reference to
// android.content.Context (Room's `Room.databaseBuilder(context, …)` requirement). Keeping
// it in the Android-flavored plugin module — instead of leaking `android.*` into this
// pure-Kotlin `-api` — is what lets `:storage-api` migrate to `commonMain` in Week 6.
