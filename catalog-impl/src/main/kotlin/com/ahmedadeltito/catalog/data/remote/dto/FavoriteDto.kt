package com.ahmedadeltito.catalog.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Wire shape for the restdb `favorites` collection. Kept intentionally minimal — a single
 * `productId` is enough to reconstruct the favorite. Any user-scoping (userId, deviceId)
 * comes in when we add authentication.
 */
@JsonClass(generateAdapter = true)
data class FavoriteDto(
    @Json(name = "productId") val productId: String
)
