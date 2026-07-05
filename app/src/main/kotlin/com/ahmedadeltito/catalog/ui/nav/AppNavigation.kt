package com.ahmedadeltito.catalog.ui.nav

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.ahmedadeltito.catalog.kernel.KernelContainer
import com.ahmedadeltito.catalog.ui.detail.ProductDetailScreen
import com.ahmedadeltito.catalog.ui.detail.ProductDetailViewModel
import com.ahmedadeltito.catalog.ui.list.ProductListScreen
import com.ahmedadeltito.catalog.ui.list.ProductListViewModel
import com.ahmedadeltito.catalog.ui.search.SearchScreen
import com.ahmedadeltito.catalog.ui.search.SearchViewModel
import com.ahmedadeltito.catalog.ui.theme.CatalogAccent
import com.ahmedadeltito.catalog.ui.theme.CatalogBackground
import com.ahmedadeltito.catalog.ui.theme.CatalogTextPrimary
import com.ahmedadeltito.catalog.ui.theme.CatalogTextSecondary

@Composable
fun AppNavigation(container: KernelContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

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
                val vm: ProductListViewModel =
                    viewModel(factory = container.productListVmFactory())
                ProductListScreen(
                    onOpenProduct = { id -> navController.navigate(Destinations.detailRoute(id.value)) },
                    contentPadding = paddingValues,
                    viewModel = vm
                )
            }

            composable(Destinations.SEARCH) {
                val vm: SearchViewModel =
                    viewModel(factory = container.searchVmFactory())
                SearchScreen(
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
                val vm: ProductDetailViewModel = viewModel(
                    key = "detail-${productId.value}",
                    factory = container.productDetailVmFactory(productId)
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
