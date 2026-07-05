package com.ahmedadeltito.catalog.ui.nav

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ahmedadeltito.catalog.AppContainer
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.ui.detail.ProductDetailScreen
import com.ahmedadeltito.catalog.ui.detail.ProductDetailViewModel
import com.ahmedadeltito.catalog.ui.list.ProductListScreen
import com.ahmedadeltito.catalog.ui.list.ProductListViewModel

@Composable
fun AppNavigation(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Destinations.LIST) {

        composable(Destinations.LIST) {
            val vm: ProductListViewModel = viewModel(factory = container.productListVmFactory())
            ProductListScreen(
                onOpenProduct = { id -> navController.navigate(Destinations.detailRoute(id.value)) },
                viewModel = vm
            )
        }

        composable(
            route = Destinations.DETAIL_ROUTE,
            arguments = listOf(navArgument(Destinations.DETAIL_ARG_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val rawId = backStackEntry.arguments?.getString(Destinations.DETAIL_ARG_ID).orEmpty()
            val productId = ProductId(rawId)
            // A key-scoped VM factory ensures a fresh ViewModel per product id when navigating
            // between two detail screens. NavBackStackEntry already owns the ViewModel lifecycle.
            val vm: ProductDetailViewModel = viewModel(
                key = "detail-${productId.value}",
                factory = container.productDetailVmFactory(productId)
            )
            ProductDetailScreen(
                onBack = { navController.popBackStack() },
                viewModel = vm
            )
        }
    }
}
