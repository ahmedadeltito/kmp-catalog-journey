package com.ahmedadeltito.catalog.ui.common

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.ahmedadeltito.catalog.ui.theme.CatalogAccent
import com.ahmedadeltito.catalog.ui.theme.CatalogError
import com.ahmedadeltito.catalog.ui.theme.CatalogSurface
import com.ahmedadeltito.catalog.ui.theme.CatalogTextSecondary

/**
 * Network-backed product image with visible loading + error states, so failures never look like
 * "nothing happened".
 *
 * The three states rendered:
 *  - null/blank URL     → placeholder icon (grey square)
 *  - loading            → spinner overlay on the surface color
 *  - error              → broken-image icon in the error color, and the failure gets logged with
 *                         the offending URL so `adb logcat -s ProductImage:E` shows it.
 */
@Composable
fun ProductImage(
    imageUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Int = 8
) {
    val shape = RoundedCornerShape(cornerRadius.dp)

    if (imageUrl.isNullOrBlank()) {
        PlaceholderBox(modifier = modifier.clip(shape)) {
            Icon(
                imageVector = Icons.Filled.Image,
                contentDescription = null,
                tint = CatalogTextSecondary
            )
        }
        return
    }

    SubcomposeAsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(imageUrl)
            .crossfade(true)
            .listener(
                onError = { _, result ->
                    Log.e("ProductImage", "Failed to load $imageUrl", result.throwable)
                }
            )
            .build(),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(shape),
        loading = {
            PlaceholderBox {
                CircularProgressIndicator(
                    color = CatalogAccent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        error = {
            PlaceholderBox {
                Icon(
                    imageVector = Icons.Filled.BrokenImage,
                    contentDescription = null,
                    tint = CatalogError
                )
            }
        }
    )
}

@Composable
private fun PlaceholderBox(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CatalogSurface),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
