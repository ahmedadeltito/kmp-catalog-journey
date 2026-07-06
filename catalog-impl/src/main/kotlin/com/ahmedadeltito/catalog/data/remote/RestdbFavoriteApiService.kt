package com.ahmedadeltito.catalog.data.remote

import com.ahmedadeltito.catalog.data.remote.dto.FavoriteDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Retrofit-facing contract for the restdb.io Favorites collection (Week 4).
 *
 * Restdb URL shape (matches the shape students set up in `docs/RESTDB_SETUP.md`):
 *   POST    {baseUrl}/favorites        body: { productId }
 *   DELETE  {baseUrl}/favorites/{id}
 *
 * ### Graceful degradation if the collection isn't set up
 *
 * If students haven't created a `favorites` collection in their restdb workspace, the
 * `POST` will return 404. `NetworkErrorMapper` translates that to `DomainError.NotFound`,
 * which the sync worker treats as a **terminal** failure — i.e., rolls back the local
 * write. That's actually a great demo of the rollback pattern working end-to-end.
 */
interface RestdbFavoriteApiService {

    @POST("favorites")
    suspend fun addFavorite(@Body favorite: FavoriteDto)

    @DELETE("favorites/{id}")
    suspend fun removeFavorite(@Path("id") productId: String)
}
