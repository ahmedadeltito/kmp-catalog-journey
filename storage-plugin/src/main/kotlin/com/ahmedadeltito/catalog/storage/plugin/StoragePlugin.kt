package com.ahmedadeltito.catalog.storage.plugin

import android.content.Context
import androidx.room.Room
import com.ahmedadeltito.catalog.plugin.api.KernelPlugin
import com.ahmedadeltito.catalog.storage.api.CartCache
import com.ahmedadeltito.catalog.storage.api.FavoriteCache
import com.ahmedadeltito.catalog.storage.api.ProductCache
import com.ahmedadeltito.catalog.storage.api.StorageComponent
import com.ahmedadeltito.catalog.storage.impl.Clock
import com.ahmedadeltito.catalog.storage.impl.RoomCartCache
import com.ahmedadeltito.catalog.storage.impl.RoomFavoriteCache
import com.ahmedadeltito.catalog.storage.impl.RoomProductCache
import com.ahmedadeltito.catalog.storage.impl.db.CatalogDatabase

/**
 * The [KernelPlugin] declaration for the storage capability. See [StorageModule] for the
 * Dagger wiring.
 *
 * The Dagger-free construction path opens the same Room database that `StorageModule`
 * would open — useful for instrumented tests or a `:app` variant that doesn't want to
 * build a full `AppComponent` just to persist a couple of rows.
 */
object StoragePlugin : KernelPlugin<StorageDependencies, StorageComponent> {

    @Volatile private var component: StorageComponent? = null

    override fun getComponent(dependency: StorageDependencies): StorageComponent =
        component ?: synchronized(this) {
            component ?: createComponent(dependency.context).also { component = it }
        }

    private fun createComponent(context: Context): StorageComponent {
        val database = Room.databaseBuilder(
            context.applicationContext,
            CatalogDatabase::class.java,
            CatalogDatabase.NAME
        )
            .fallbackToDestructiveMigration()
            .build()

        val clock = Clock { System.currentTimeMillis() }
        val products: ProductCache = RoomProductCache(database.productDao(), clock)
        val favorites: FavoriteCache = RoomFavoriteCache(database.favoriteDao(), clock)
        val cart: CartCache = RoomCartCache(database.cartDao(), clock)

        return object : StorageComponent {
            override val productCache = products
            override val favoriteCache = favorites
            override val cartCache = cart
        }
    }
}

/**
 * What the storage plugin needs from the host to boot.
 *
 * Lives in `:storage-plugin` (not `:storage-api`) because Room needs an Android
 * [android.content.Context] to open the database file — and `:storage-api` must stay
 * platform-neutral for the Week 6 KMP migration. Wrapping the Context in an interface
 * makes the coupling explicit; a KMP variant of this plugin would replace this with
 * something carrying a `DatabaseDriverFactory` from SQLDelight.
 */
interface StorageDependencies {
    val context: Context
}
