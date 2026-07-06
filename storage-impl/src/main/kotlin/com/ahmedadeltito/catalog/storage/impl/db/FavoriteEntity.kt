package com.ahmedadeltito.catalog.storage.impl.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Row for a single favorite. Keyed by product id.
 *
 * `syncState` values are stored as strings (matching the [SyncState][com.ahmedadeltito.catalog.storage.api.SyncState]
 * enum names). We could use Room `TypeConverter`s but a plain string keeps the schema
 * legible in `.db` inspectors and stays trivially forward-compatible if we ever add a new
 * state (e.g., `Rejected`).
 *
 * `updatedAt` supports future features like "retry oldest first" in the sync worker.
 */
@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val productId: String,
    val syncState: String,
    val updatedAt: Long
)
