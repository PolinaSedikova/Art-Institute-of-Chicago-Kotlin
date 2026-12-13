package org.aic.artworks.domain.repository

import org.aic.artworks.domain.model.Artwork
import org.aic.artworks.domain.model.ArtworkDetails

interface ArtworkRepository {
    suspend fun getArtworks(
        query: String? = null,
        page: Int = 0,
        pageSize: Int = 20,
    ): List<Artwork>

    suspend fun getArtworkDetails(id: Int): ArtworkDetails
}
