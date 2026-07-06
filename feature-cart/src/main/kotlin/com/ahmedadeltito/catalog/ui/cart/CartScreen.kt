package com.ahmedadeltito.catalog.ui.cart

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.feature.cart.R
import com.ahmedadeltito.catalog.ui.common.ProductImage
import com.ahmedadeltito.catalog.ui.common.formatPrice
import com.ahmedadeltito.catalog.ui.common.mergeVerticalPadding
import com.ahmedadeltito.catalog.ui.theme.CatalogAccent
import com.ahmedadeltito.catalog.ui.theme.CatalogBackground
import com.ahmedadeltito.catalog.ui.theme.CatalogSurface
import com.ahmedadeltito.catalog.ui.theme.CatalogTextPrimary
import com.ahmedadeltito.catalog.ui.theme.CatalogTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    onOpenProduct: (ProductId) -> Unit,
    onCheckoutConfirmed: () -> Unit,
    contentPadding: PaddingValues,
    viewModel: CartViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                is CartNavEvent.NavigateToDetail -> onOpenProduct(event.id)
                CartNavEvent.CheckoutConfirmed -> onCheckoutConfirmed()
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.cart_title),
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
        CartContent(
            state = state,
            padding = mergeVerticalPadding(topBarPadding, contentPadding),
            onIntent = viewModel::onIntent
        )
    }
}

@Composable
private fun CartContent(
    state: CartUiState,
    padding: PaddingValues,
    onIntent: (CartUiIntent) -> Unit
) {
    when (state) {
        CartUiState.Loading -> CenteredSpinner(padding)
        CartUiState.Empty -> EmptyState(padding)
        is CartUiState.Loaded -> LoadedCart(
            snapshot = state.snapshot,
            padding = padding,
            onIntent = onIntent
        )
    }
}

@Composable
private fun LoadedCart(
    snapshot: CartSnapshot,
    padding: PaddingValues,
    onIntent: (CartUiIntent) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items = snapshot.rows, key = { it.productId.value }) { row ->
                CartRowItem(row = row, onIntent = onIntent)
            }
        }
        CheckoutBar(snapshot = snapshot, onCheckout = { onIntent(CartUiIntent.Checkout) })
    }
}

@Composable
private fun CartRowItem(row: CartRow, onIntent: (CartUiIntent) -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onIntent(CartUiIntent.OpenProduct(row.productId)) },
        color = CatalogSurface
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProductImage(
                imageUrl = row.product?.imageUrl,
                contentDescription = row.product?.name,
                modifier = Modifier.size(72.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.product?.name
                        ?: stringResource(R.string.cart_product_unavailable),
                    color = CatalogTextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(4.dp))
                row.product?.let { product ->
                    Text(
                        text = formatPrice(product.priceCents.toLong(), product.currency),
                        color = CatalogTextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            QuantityStepper(
                quantity = row.quantity,
                onDecrement = {
                    onIntent(CartUiIntent.ChangeQuantity(id = row.productId, delta = -1))
                },
                onIncrement = {
                    onIntent(CartUiIntent.ChangeQuantity(id = row.productId, delta = 1))
                }
            )
            IconButton(onClick = { onIntent(CartUiIntent.Remove(row.productId)) }) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.cart_remove_content_description),
                    tint = CatalogTextSecondary
                )
            }
        }
    }
}

@Composable
private fun QuantityStepper(
    quantity: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StepperButton(text = "-", onClick = onDecrement)
        Text(
            text = quantity.toString(),
            color = CatalogTextPrimary,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .width(24.dp),
            fontWeight = FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        StepperButton(text = "+", onClick = onIncrement)
    }
}

@Composable
private fun StepperButton(text: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = CatalogBackground,
        modifier = Modifier.size(32.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                color = CatalogAccent,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CheckoutBar(snapshot: CartSnapshot, onCheckout: () -> Unit) {
    val currency = snapshot.currency ?: "USD"
    Surface(
        color = CatalogSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.cart_total_label),
                    color = CatalogTextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = formatPrice(snapshot.totalCents, currency),
                    color = CatalogTextPrimary,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Button(
                onClick = onCheckout,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CatalogAccent,
                    contentColor = CatalogTextPrimary
                )
            ) {
                Text(
                    text = stringResource(R.string.cart_checkout_cta),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CenteredSpinner(padding: PaddingValues) {
    Box(
        modifier = Modifier.fillMaxSize().padding(padding),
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
            text = stringResource(R.string.cart_empty_title),
            color = CatalogTextPrimary,
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.cart_empty_body),
            color = CatalogTextSecondary,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
