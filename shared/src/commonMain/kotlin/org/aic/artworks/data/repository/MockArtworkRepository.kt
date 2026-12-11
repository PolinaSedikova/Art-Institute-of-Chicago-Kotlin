package org.aic.artworks.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.aic.artworks.data.mock.mockArtworks
import org.aic.artworks.domain.model.Artwork
import org.aic.artworks.domain.repository.ArtworkRepository

class MockArtworkRepository(
    private val data: List<Artwork> = mockArtworks
) : ArtworkRepository {

    override suspend fun getArtworks(
        query: String?,
        page: Int,
        pageSize: Int,
    ): List<Artwork> = withContext(Dispatchers.Default) {
        val trimmed = query?.trim()
        val filtered = if (trimmed.isNullOrBlank()) {
            data
        } else {
            data.filter { artwork ->
                artwork.title.contains(trimmed, ignoreCase = true) ||
                    artwork.artistDisplay.contains(trimmed, ignoreCase = true) ||
                    artwork.mediumDisplay.contains(trimmed, ignoreCase = true) ||
                    artwork.dateDisplay.contains(trimmed, ignoreCase = true)
            }
        }
        filtered.drop(page * pageSize).take(pageSize)
    }

    override suspend fun getArtwork(id: Int): Artwork = withContext(Dispatchers.Default) {
        data.firstOrNull { it.id == id }
            ?: error("Artwork with id $id not found")
    }

    override suspend fun getRelatedArtworks(id: Int): List<Artwork> =
        withContext(Dispatchers.Default) {
            val current = data.firstOrNull { it.id == id } ?: return@withContext emptyList()
            data.filter {
                it.id != id && it.artistDisplay.equals(current.artistDisplay, ignoreCase = true)
            }
        }
}
