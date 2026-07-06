package com.ahmedadeltito.catalog.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.model.ProductListItem
import com.ahmedadeltito.catalog.ui.theme.CatalogError
import com.ahmedadeltito.catalog.ui.theme.CatalogHighlight
import com.ahmedadeltito.catalog.ui.theme.CatalogSurface
import com.ahmedadeltito.catalog.ui.theme.CatalogTextPrimary
import com.ahmedadeltito.catalog.ui.theme.CatalogTextSecondary

/**
 * The one product row every list-shaped screen uses (List, Search, Favorites). Shows the
 * image, the name, the price, and a heart toggle.
 *
 * ### Contract
 *
 *   * `item.product` is the shape shown. `item.isFavorite` drives the heart icon (filled vs
 *     outlined) and its content description.
 *   * `onClick` opens the row (typically navigates to detail).
 *   * `onToggleFavorite` fires when the heart is tapped. The caller is responsible for
 *     dispatching the intent to the ViewModel — the row is pure UI.
 *
 * Keep this row idempotent — Compose recomposes it whenever the surrounding list changes,
 * so no per-row state (no remember { mutableStateOf(...) }); everything comes from `item`.
 */
@Composable
fun ProductRow(
    item: ProductListItem,
    onClick: (ProductId) -> Unit,
    onToggleFavorite: (ProductId) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick(item.product.id) },
        colors = CardDefaults.cardColors(containerColor = CatalogSurface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProductImage(
                imageUrl = item.product.imageUrl,
                contentDescription = item.product.name,
                modifier = Modifier.size(72.dp),
                cornerRadius = 8
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.product.name,
                    color = CatalogTextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = formatPrice(item.product.priceCents, item.product.currency),
                    color = CatalogHighlight,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                item.product.category.takeIf { it.isNotBlank() }?.let { category ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = category.replaceFirstChar { it.uppercase() },
                        color = CatalogTextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            IconButton(onClick = { onToggleFavorite(item.product.id) }) {
                if (item.isFavorite) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Remove from favorites",
                        tint = CatalogError
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = "Add to favorites",
                        tint = CatalogTextSecondary
                    )
                }
            }
        }
    }
}
