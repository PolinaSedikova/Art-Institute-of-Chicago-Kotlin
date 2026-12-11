package org.aic.artworks.domain.repository

import org.aic.artworks.domain.model.Artwork

interface ArtworkRepository {
    suspend fun getArtworks(
        query: String? = null,
        page: Int = 0,
        pageSize: Int = 20,
    ): List<Artwork>

    suspend fun getArtwork(id: Int): Artwork

    suspend fun getRelatedArtworks(id: Int): List<Artwork>
}
