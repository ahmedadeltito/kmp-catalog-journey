package com.ahmedadeltito.catalog.ui.nav

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.kernel.AppComponent
import com.ahmedadeltito.catalog.ui.detail.ProductDetailScreen
import com.ahmedadeltito.catalog.ui.detail.ProductDetailViewModel
import com.ahmedadeltito.catalog.ui.favorites.FavoritesScreen
import com.ahmedadeltito.catalog.ui.favorites.FavoritesViewModel
import com.ahmedadeltito.catalog.ui.list.ProductListScreen
import com.ahmedadeltito.catalog.ui.list.ProductListViewModel
import com.ahmedadeltito.catalog.ui.search.SearchScreen
import com.ahmedadeltito.catalog.ui.search.SearchViewModel
import com.ahmedadeltito.catalog.ui.theme.CatalogAccent
import com.ahmedadeltito.catalog.ui.theme.CatalogBackground
import com.ahmedadeltito.catalog.ui.theme.CatalogTextPrimary
import com.ahmedadeltito.catalog.ui.theme.CatalogTextSecondary

/**
 * Top-level NavHost.
 *
 * Compare with Week 3A: the container used to hand out one VM factory per screen
 * (`container.productListVmFactory()` etc.). Now there's a single [AppViewModelFactory][com.ahmedadeltito.catalog.di.core.AppViewModelFactory]
 * for every non-assisted VM — the plugin pattern in action. Adding a new feature composes
 * onto this graph without editing this file's `composable(...)` call at all.
 *
 * The one exception is the detail VM: it needs a runtime `productId` argument, so it's
 * exposed via an assisted factory ([ProductDetailViewModel.Factory]) that this shell wraps
 * in a tiny per-instance [ViewModelProvider.Factory].
 */
@Composable
fun AppNavigation(component: AppComponent) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val vmFactory = component.viewModelFactory()
    val detailFactory = component.productDetailViewModelFactory()

    Scaffold(
        containerColor = CatalogBackground,
        bottomBar = {
            if (currentRoute in Destinations.BOTTOM_BAR_ROUTES) {
                AppBottomBar(currentRoute = currentRoute, navController = navController)
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = Destinations.LIST
        ) {
            composable(Destinations.LIST) {
                val vm: ProductListViewModel = viewModel(factory = vmFactory)
                ProductListScreen(
                    onOpenProduct = { id -> navController.navigate(Destinations.detailRoute(id.value)) },
                    contentPadding = paddingValues,
                    viewModel = vm
                )
            }

            composable(Destinations.SEARCH) {
                val vm: SearchViewModel = viewModel(factory = vmFactory)
                SearchScreen(
                    onOpenProduct = { id -> navController.navigate(Destinations.detailRoute(id.value)) },
                    contentPadding = paddingValues,
                    viewModel = vm
                )
            }

            composable(Destinations.FAVORITES) {
                val vm: FavoritesViewModel = viewModel(factory = vmFactory)
                FavoritesScreen(
                    onOpenProduct = { id -> navController.navigate(Destinations.detailRoute(id.value)) },
                    contentPadding = paddingValues,
                    viewModel = vm
                )
            }

            composable(
                route = Destinations.DETAIL_ROUTE,
                arguments = listOf(navArgument(Destinations.DETAIL_ARG_ID) { type = NavType.StringType })
            ) { entry ->
                val rawId = entry.arguments?.getString(Destinations.DETAIL_ARG_ID).orEmpty()
                val productId = ProductId(rawId)

                // Assisted factories don't fit ViewModelProvider directly, so wrap once per
                // productId. `remember(productId)` scopes the wrapper to the back stack entry.
                // Pass the raw String to `create(...)` — see ProductDetailViewModel for why
                // the factory boundary avoids the ProductId value class.
                val perInstanceFactory = remember(productId) {
                    assistedViewModelFactory { detailFactory.create(productId.value) }
                }
                val vm: ProductDetailViewModel = viewModel(
                    key = "detail-${productId.value}",
                    factory = perInstanceFactory
                )
                ProductDetailScreen(
                    onBack = { navController.popBackStack() },
                    contentPadding = paddingValues,
                    viewModel = vm
                )
            }
        }
    }
}

/**
 * Tiny bridge between Dagger's `@AssistedFactory` world and Compose's `viewModel()`. The one
 * pattern-y line: `viewModel()` expects a [ViewModelProvider.Factory]; we adapt any `() -> VM`
 * closure into one. The closure captures the runtime arg (`productId`) once at construction.
 */
private inline fun <reified VM : ViewModel> assistedViewModelFactory(
    crossinline create: () -> VM
): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(VM::class.java)) {
            "Unexpected ViewModel class: $modelClass"
        }
        return create() as T
    }
}

@Composable
private fun AppBottomBar(
    currentRoute: String?,
    navController: NavHostController
) {
    NavigationBar(containerColor = CatalogBackground) {
        BottomTab.ALL.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (!selected) {
                        navController.navigate(tab.route) {
                            // Standard bottom-nav semantics: single top, save/restore state per tab.
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = CatalogAccent,
                    unselectedIconColor = CatalogTextSecondary,
                    selectedTextColor = CatalogAccent,
                    unselectedTextColor = CatalogTextSecondary,
                    indicatorColor = CatalogBackground
                )
            )
        }
    }
}
