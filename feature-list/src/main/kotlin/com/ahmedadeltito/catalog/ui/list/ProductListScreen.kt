package com.ahmedadeltito.catalog.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ahmedadeltito.catalog.feature.list.R
import com.ahmedadeltito.catalog.ui.common.ProductRow
import com.ahmedadeltito.catalog.ui.common.mergeVerticalPadding
import com.ahmedadeltito.catalog.ui.theme.CatalogAccent
import com.ahmedadeltito.catalog.ui.theme.CatalogBackground
import com.ahmedadeltito.catalog.ui.theme.CatalogError
import com.ahmedadeltito.catalog.ui.theme.CatalogTextPrimary
import com.ahmedadeltito.catalog.ui.theme.CatalogTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductListScreen(
    onOpenProduct: (com.ahmedadeltito.catalog.domain.model.ProductId) -> Unit,
    contentPadding: PaddingValues,
    viewModel: ProductListViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                is ProductListNavEvent.NavigateToDetail -> onOpenProduct(event.id)
            }
        }
    }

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
        is ProductListUiState.Loaded -> Column(
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            if (state.isRefreshing) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(2.dp),
                    color = CatalogAccent
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items = state.items, key = { it.product.id.value }) { item ->
                    ProductRow(
                        item = item,
                        onClick = { onIntent(ProductListUiIntent.OpenProduct(it)) },
                        onToggleFavorite = { onIntent(ProductListUiIntent.ToggleFavorite(it)) }
                    )
                }
            }
        }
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
