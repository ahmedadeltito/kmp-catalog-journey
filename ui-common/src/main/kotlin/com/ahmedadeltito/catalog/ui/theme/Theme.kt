package com.ahmedadeltito.catalog.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColors = darkColorScheme(
    primary = CatalogAccent,
    onPrimary = CatalogTextPrimary,
    secondary = CatalogHighlight,
    onSecondary = CatalogBackground,
    background = CatalogBackground,
    onBackground = CatalogTextPrimary,
    surface = CatalogSurface,
    onSurface = CatalogTextPrimary,
    surfaceVariant = CatalogSurfaceVariant,
    onSurfaceVariant = CatalogTextSecondary,
    error = CatalogError,
    onError = CatalogTextPrimary
)

// Week 1 ships the dark scheme for both light and dark modes — matches the slide deck vibe and
// keeps the surface area small. A light scheme is trivial to add later without changing callers.
private val LightColors = DarkColors

@Composable
fun CatalogTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography = CatalogTypography,
        content = content
    )
}
