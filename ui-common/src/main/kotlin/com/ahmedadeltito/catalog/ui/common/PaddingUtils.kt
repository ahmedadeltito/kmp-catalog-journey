package com.ahmedadeltito.catalog.ui.common

import androidx.compose.foundation.layout.PaddingValues

/**
 * Combine the padding produced by a screen's inner Scaffold (top bar) with the outer shell's
 * padding (bottom nav bar). Horizontal padding stays untouched — the shell doesn't add any.
 *
 * Lifted from :feature-list where it used to live so every screen with its own top bar can use
 * the same helper.
 */
fun mergeVerticalPadding(inner: PaddingValues, outer: PaddingValues): PaddingValues =
    PaddingValues(
        top = inner.calculateTopPadding(),
        bottom = inner.calculateBottomPadding() + outer.calculateBottomPadding()
    )
