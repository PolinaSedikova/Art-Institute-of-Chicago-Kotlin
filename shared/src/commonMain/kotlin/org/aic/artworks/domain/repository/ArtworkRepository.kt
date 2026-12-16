package org.aic.artworks.domain.repository

import org.aic.artworks.domain.model.Artwork
import org.aic.artworks.domain.model.ArtworkDetails
import org.aic.artworks.domain.model.ArtworksPage

interface ArtworkRepository {
    suspend fun getArtworks(
        query: String? = null,
        page: Int = 0,
        pageSize: Int = 20,
    ): ArtworksPage

    suspend fun getArtworkDetails(id: Int): ArtworkDetails

    /**
     * Работы по списку id: сначала из кэша, недостающие — из сети.
     *
     * Используется экраном «Избранное» и экспортом CSV, поэтому в офлайне
     * возвращает только то, что реально сохранилось на устройстве.
     */
    suspend fun getCachedArtworksByIds(
        ids: Set<Int>,
        query: String? = null,
    ): List<Artwork>
}
