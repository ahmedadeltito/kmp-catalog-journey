package com.ahmedadeltito.catalog.ui.search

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.search.SortStrategy
import com.ahmedadeltito.catalog.ui.common.ProductImage
import com.ahmedadeltito.catalog.ui.common.formatPrice
import com.ahmedadeltito.catalog.ui.theme.CatalogAccent
import com.ahmedadeltito.catalog.ui.theme.CatalogBackground
import com.ahmedadeltito.catalog.ui.theme.CatalogError
import com.ahmedadeltito.catalog.ui.theme.CatalogHighlight
import com.ahmedadeltito.catalog.ui.theme.CatalogSurface
import com.ahmedadeltito.catalog.ui.theme.CatalogTextPrimary
import com.ahmedadeltito.catalog.ui.theme.CatalogTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onOpenProduct: (ProductId) -> Unit,
    contentPadding: PaddingValues,
    viewModel: SearchViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    var input by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                is SearchNavEvent.NavigateToDetail -> onOpenProduct(event.id)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        // Query input
        OutlinedTextField(
            value = input,
            onValueChange = {
                input = it
                viewModel.onIntent(SearchUiIntent.QueryChanged(it))
            },
            placeholder = { Text("Search products, or try 'category:kitchen'", color = CatalogTextSecondary) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = CatalogTextSecondary) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { viewModel.onIntent(SearchUiIntent.QueryChanged(input)) }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = CatalogTextPrimary,
                unfocusedTextColor = CatalogTextPrimary,
                focusedBorderColor = CatalogAccent,
                unfocusedBorderColor = CatalogSurface,
                cursorColor = CatalogAccent,
                focusedContainerColor = CatalogBackground,
                unfocusedContainerColor = CatalogBackground
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )

        // Sort chips row — Strategy pattern picker.
        SortChipsRow(
            active = state.activeSort,
            onSelected = { viewModel.onIntent(SearchUiIntent.SortSelected(it)) }
        )

        Spacer(Modifier.height(4.dp))

        Box(modifier = Modifier.fillMaxSize()) {
            when (val s = state) {
                is SearchUiState.Idle -> IdleHint()
                is SearchUiState.Loading -> LoadingBlock()
                is SearchUiState.Loaded -> ResultsList(
                    products = s.products,
                    onOpen = { viewModel.onIntent(SearchUiIntent.OpenProduct(it)) }
                )
                is SearchUiState.NoMatches -> EmptyResults(query = s.queryEcho)
                is SearchUiState.Error -> ErrorBlock(
                    message = s.message,
                    canRetry = s.canRetry,
                    onRetry = { viewModel.onIntent(SearchUiIntent.Retry) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SortChipsRow(
    active: SortStrategy,
    onSelected: (SortStrategy) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SortStrategy.ALL.forEach { strategy ->
            FilterChip(
                selected = strategy.id == active.id,
                onClick = { onSelected(strategy) },
                label = { Text(strategy.displayName) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = CatalogSurface,
                    labelColor = CatalogTextPrimary,
                    selectedContainerColor = CatalogAccent,
                    selectedLabelColor = CatalogBackground
                )
            )
        }
    }
}

@Composable
private fun IdleHint() {
    CenterMessage(
        title = "Start typing to search",
        body = "Free text matches product names and descriptions. Prefix with 'category:xxx' to filter by category."
    )
}

@Composable
private fun LoadingBlock() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = CatalogAccent)
    }
}

@Composable
private fun EmptyResults(query: String) {
    CenterMessage(
        title = "No matches",
        body = "Nothing found for \"$query\". Try a different keyword or check the spelling."
    )
}

@Composable
private fun ErrorBlock(message: String, canRetry: Boolean, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Search failed",
            color = CatalogError,
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(Modifier.height(12.dp))
        Text(message, color = CatalogTextSecondary, style = MaterialTheme.typography.bodyMedium)
        if (canRetry) {
            Spacer(Modifier.height(20.dp))
            Button(onClick = onRetry) { Text("Retry") }
        }
    }
}

@Composable
private fun CenterMessage(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = CatalogTextPrimary, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(12.dp))
        Text(body, color = CatalogTextSecondary, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ResultsList(products: List<Product>, onOpen: (ProductId) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items = products, key = { it.id.value }) { product ->
            SearchResultRow(product = product, onClick = { onOpen(product.id) })
        }
    }
}

@Composable
private fun SearchResultRow(product: Product, onClick: () -> Unit) {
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
                modifier = Modifier.size(64.dp),
                cornerRadius = 8
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    color = CatalogTextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = product.category,
                    color = CatalogTextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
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
