package com.ahmedadeltito.catalog.ui.common

/**
 * Shared "cents to display string" helper. Deliberately tiny — every screen that shows a
 * price does the same thing, so hoisting this into :ui-common means the moment we introduce
 * locale-aware formatting (Week 4+), we edit one file.
 */
fun formatPrice(cents: Long, currency: String): String {
    val whole = cents / 100
    val fraction = (cents % 100).toString().padStart(2, '0')
    return "$whole.$fraction $currency"
}
