package com.ahmedadeltito.catalog.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ahmedadeltito.catalog.R
import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.ui.common.ProductImage
import com.ahmedadeltito.catalog.ui.theme.CatalogAccent
import com.ahmedadeltito.catalog.ui.theme.CatalogBackground
import com.ahmedadeltito.catalog.ui.theme.CatalogError
import com.ahmedadeltito.catalog.ui.theme.CatalogHighlight
import com.ahmedadeltito.catalog.ui.theme.CatalogSurface
import com.ahmedadeltito.catalog.ui.theme.CatalogTextPrimary
import com.ahmedadeltito.catalog.ui.theme.CatalogTextSecondary
import com.ahmedadeltito.catalog.ui.theme.CatalogTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductListScreen(
    onOpenProduct: (ProductId) -> Unit,
    contentPadding: PaddingValues,
    viewModel: ProductListViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    // Collect one-shot navigation events. LaunchedEffect(Unit) ensures we only subscribe once.
    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                is ProductListNavEvent.NavigateToDetail -> onOpenProduct(event.id)
            }
        }
    }

    // Shell owns the bottom bar; this screen owns its top bar. We forward the shell's bottom
    // padding into the content so the last list row isn't hidden behind the nav bar.
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.list_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = CatalogBackground,
                    titleContentColor = CatalogTextPrimary
                )
            )
        },
        containerColor = CatalogBackground
    ) { topBarPadding ->
        ProductListContent(
            state = state,
            padding = mergeVerticalPadding(topBarPadding, contentPadding),
            onIntent = viewModel::onIntent
        )
    }
}

@Composable
private fun ProductListContent(
    state: ProductListUiState,
    padding: PaddingValues,
    onIntent: (ProductListUiIntent) -> Unit
) {
    when (state) {
        ProductListUiState.Loading -> CenteredSpinner(padding)
        ProductListUiState.Empty -> EmptyState(padding)
        is ProductListUiState.Loaded -> ProductGrid(
            products = state.products,
            padding = padding,
            onOpen = { onIntent(ProductListUiIntent.OpenProduct(it)) }
        )
        is ProductListUiState.Error -> ErrorState(
            message = state.message,
            canRetry = state.canRetry,
            padding = padding,
            onRetry = { onIntent(ProductListUiIntent.Retry) }
        )
    }
}

@Composable
private fun CenteredSpinner(padding: PaddingValues) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = CatalogAccent)
    }
}

@Composable
private fun EmptyState(padding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.list_empty_title),
            color = CatalogTextPrimary,
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.list_empty_body),
            color = CatalogTextSecondary,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun ErrorState(
    message: String,
    canRetry: Boolean,
    padding: PaddingValues,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.list_error_title),
            color = CatalogError,
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = message,
            color = CatalogTextSecondary,
            style = MaterialTheme.typography.bodyMedium
        )
        if (canRetry) {
            Spacer(Modifier.height(20.dp))
            Button(onClick = onRetry) {
                Text(stringResource(R.string.list_error_retry))
            }
        }
    }
}

@Composable
private fun ProductGrid(
    products: List<Product>,
    padding: PaddingValues,
    onOpen: (ProductId) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items = products, key = { it.id.value }) { product ->
            ProductRow(product = product, onClick = { onOpen(product.id) })
        }
    }
}

@Composable
private fun ProductRow(
    product: Product,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = CatalogSurface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProductImage(
                imageUrl = product.imageUrl,
                contentDescription = product.name,
                modifier = Modifier.size(72.dp),
                cornerRadius = 8
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    color = CatalogTextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = formatPrice(product.priceCents, product.currency),
                    color = CatalogHighlight,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

internal fun formatPrice(cents: Long, currency: String): String {
    val whole = cents / 100
    val fraction = (cents % 100).toString().padStart(2, '0')
    return "$whole.$fraction $currency"
}

/**
 * Combine the padding produced by this screen's inner Scaffold (top bar) with the outer shell's
 * padding (bottom nav bar). Horizontal padding stays untouched.
 */
internal fun mergeVerticalPadding(inner: PaddingValues, outer: PaddingValues): PaddingValues =
    PaddingValues(
        top = inner.calculateTopPadding(),
        bottom = inner.calculateBottomPadding() + outer.calculateBottomPadding()
    )

@Preview
@Composable
private fun ProductListLoadedPreview() {
    CatalogTheme {
        ProductListContent(
            state = ProductListUiState.Loaded(
                products = listOf(
                    Product(
                        id = ProductId("p1"),
                        name = "Noise-cancelling headphones",
                        description = "Sample",
                        priceCents = 29900,
                        currency = "USD",
                        imageUrl = null,
                        inStock = true,
                        rating = 4.7,
                        category = "electronics"
                    ),
                    Product(
                        id = ProductId("p2"),
                        name = "Mechanical keyboard",
                        description = "Sample",
                        priceCents = 12900,
                        currency = "USD",
                        imageUrl = null,
                        inStock = true,
                        rating = 4.5,
                        category = "electronics"
                    )
                )
            ),
            padding = PaddingValues(0.dp),
            onIntent = {}
        )
    }
}
