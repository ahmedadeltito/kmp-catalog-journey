package com.ahmedadeltito.catalog.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.ahmedadeltito.catalog.R
import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.ui.list.formatPrice
import com.ahmedadeltito.catalog.ui.theme.CatalogAccent
import com.ahmedadeltito.catalog.ui.theme.CatalogBackground
import com.ahmedadeltito.catalog.ui.theme.CatalogError
import com.ahmedadeltito.catalog.ui.theme.CatalogHighlight
import com.ahmedadeltito.catalog.ui.theme.CatalogTextPrimary
import com.ahmedadeltito.catalog.ui.theme.CatalogTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    onBack: () -> Unit,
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CatalogBackground
                )
            )
        },
        containerColor = CatalogBackground
    ) { padding ->
        when (val s = state) {
            ProductDetailUiState.Loading -> CenteredSpinner(padding)
            is ProductDetailUiState.Loaded -> DetailBody(product = s.product, padding = padding)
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
private fun DetailBody(product: Product, padding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        AsyncImage(
            model = product.imageUrl,
            contentDescription = product.name,
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .background(CatalogAccent.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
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
        Spacer(Modifier.height(20.dp))
        Text(
            text = product.description,
            color = CatalogTextPrimary,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}
