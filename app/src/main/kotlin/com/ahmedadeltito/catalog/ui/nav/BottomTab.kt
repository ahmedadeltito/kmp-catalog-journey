package com.ahmedadeltito.catalog.ui.nav

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Bottom-nav tabs. Adding a new tab is one entry in [ALL], not a scattered edit across the shell.
 *
 * Week 5 addition: `Cart`. Icon and label match every other tab; the enum is the single
 * source of truth so any nav-related shell rendering just iterates [ALL].
 */
enum class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    List(Destinations.LIST, "Catalog", Icons.AutoMirrored.Filled.ViewList),
    Search(Destinations.SEARCH, "Search", Icons.Filled.Search),
    Favorites(Destinations.FAVORITES, "Favorites", Icons.Filled.Favorite),
    Cart(Destinations.CART, "Cart", Icons.Filled.ShoppingCart);

    companion object {
        val ALL: List<BottomTab> = entries
    }
}
