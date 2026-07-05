package com.ahmedadeltito.catalog.ui.nav

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Bottom-nav tabs. Keeping the list here (rather than hardcoded in `AppNavigation`) means adding
 * a new tab is one entry in [ALL], not a scattered edit across the shell.
 */
enum class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    List(Destinations.LIST, "Catalog", Icons.AutoMirrored.Filled.ViewList),
    Search(Destinations.SEARCH, "Search", Icons.Filled.Search);

    companion object {
        val ALL: List<BottomTab> = entries
    }
}
