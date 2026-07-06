package com.ahmedadeltito.catalog.ui.nav

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Bottom-nav tabs. Adding a new tab is one entry in [ALL], not a scattered edit across the shell.
 */
enum class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    List(Destinations.LIST, "Catalog", Icons.AutoMirrored.Filled.ViewList),
    Search(Destinations.SEARCH, "Search", Icons.Filled.Search),
    Favorites(Destinations.FAVORITES, "Favorites", Icons.Filled.Favorite);

    companion object {
        val ALL: List<BottomTab> = entries
    }
}
