package com.ahmedadeltito.catalog.ui.detail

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductListItem
import com.ahmedadeltito.catalog.domain.model.StockState
import com.ahmedadeltito.catalog.feature.detail.R
import com.ahmedadeltito.catalog.ui.common.ProductImage
import com.ahmedadeltito.catalog.ui.common.formatPrice
import com.ahmedadeltito.catalog.ui.common.mergeVerticalPadding
import com.ahmedadeltito.catalog.ui.theme.CatalogAccent
import com.ahmedadeltito.catalog.ui.theme.CatalogBackground
import com.ahmedadeltito.catalog.ui.theme.CatalogError
import com.ahmedadeltito.catalog.ui.theme.CatalogHighlight
import com.ahmedadeltito.catalog.ui.theme.CatalogSurfaceVariant
import com.ahmedadeltito.catalog.ui.theme.CatalogTextPrimary
import com.ahmedadeltito.catalog.ui.theme.CatalogTextSecondary
import com.ahmedadeltito.catalog.ui.theme.CatalogWarning

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    onBack: () -> Unit,
    contentPadding: PaddingValues,
    viewModel: ProductDetailViewModel
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                ProductDetailNavEvent.PopBack -> onBack()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { /* intentionally blank — product name lives in the body */ },
                navigationIcon = {
                    IconButton(onClick = { viewModel.onIntent(ProductDetailUiIntent.Back) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.detail_back),
                            tint = CatalogTextPrimary
                        )
                    }
                },
                actions = {
                    // Heart only appears once we have a Loaded state — no point showing it
                    // over the spinner or error screen.
                    (state as? ProductDetailUiState.Loaded)?.item?.let { item ->
                        FavoriteButton(
                            isFavorite = item.isFavorite,
                            onToggle = { viewModel.onIntent(ProductDetailUiIntent.ToggleFavorite) }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CatalogBackground
                )
            )
        },
        containerColor = CatalogBackground
    ) { topBarPadding ->
        val padding = mergeVerticalPadding(topBarPadding, contentPadding)
        when (val s = state) {
            ProductDetailUiState.Loading -> CenteredSpinner(padding)
            is ProductDetailUiState.Loaded -> Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                if (s.isRefreshing) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(2.dp),
                        color = CatalogAccent
                    )
                }
                DetailBody(item = s.item, padding = PaddingValues(0.dp))
            }
            is ProductDetailUiState.Error -> ErrorState(
                message = s.message,
                canRetry = s.canRetry,
                padding = padding,
                onRetry = { viewModel.onIntent(ProductDetailUiIntent.Retry) }
            )
        }
    }
}

@Composable
private fun FavoriteButton(isFavorite: Boolean, onToggle: () -> Unit) {
    IconButton(onClick = onToggle) {
        if (isFavorite) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = "Remove from favorites",
                tint = CatalogError
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.FavoriteBorder,
                contentDescription = "Add to favorites",
                tint = CatalogTextPrimary
            )
        }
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
            text = stringResource(R.string.detail_error_title),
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
                Text(stringResource(R.string.detail_error_retry))
            }
        }
    }
}

@Composable
private fun DetailBody(item: ProductListItem, padding: PaddingValues) {
    val product = item.product
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        ProductImage(
            imageUrl = product.imageUrl,
            contentDescription = product.name,
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp),
            cornerRadius = 16
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = product.name,
            color = CatalogTextPrimary,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "${stringResource(R.string.detail_price_prefix)}: ${formatPrice(product.priceCents, product.currency)}",
            color = CatalogHighlight,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )
        if (product.rating > 0.0) {
            Spacer(Modifier.height(8.dp))
            RatingRow(rating = product.rating)
        }
        Spacer(Modifier.height(20.dp))
        StockCta(
            stockState = StockState.from(product),
            onAddToCart = { /* Week 5 */ },
            onNotifyMe = { /* Week 5 */ }
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = product.description,
            color = CatalogTextPrimary,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
private fun RatingRow(rating: Double) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            tint = CatalogWarning,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "%.1f / 5".format(rating),
            color = CatalogTextSecondary,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun StockCta(
    stockState: StockState,
    onAddToCart: () -> Unit,
    onNotifyMe: () -> Unit
) {
    when (stockState) {
        StockState.InStock -> PrimaryCta(
            label = "Add to Cart",
            icon = Icons.Filled.ShoppingCart,
            tint = CatalogHighlight,
            onClick = onAddToCart
        )

        is StockState.LowStock -> PrimaryCta(
            label = "Add to Cart — Only ${stockState.remaining} left",
            icon = Icons.Filled.WarningAmber,
            tint = CatalogWarning,
            onClick = onAddToCart
        )

        StockState.OutOfStock -> PrimaryCta(
            label = "Notify Me When Back",
            icon = Icons.Filled.NotificationsActive,
            tint = CatalogSurfaceVariant,
            onClick = onNotifyMe
        )
    }
}

@Composable
private fun PrimaryCta(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = tint,
            contentColor = CatalogBackground
        )
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}
