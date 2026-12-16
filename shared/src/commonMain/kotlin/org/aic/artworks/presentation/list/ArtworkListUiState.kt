package org.aic.artworks.presentation.list

import androidx.compose.runtime.Immutable
import org.aic.artworks.domain.model.Artwork

@Immutable
data class ArtworkListUiState(
    val query: String = "",
    val artworks: List<Artwork> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isOffline: Boolean = false,
    val favoritesOnly: Boolean = false,
    val favoriteIds: Set<Int> = emptySet(),
    val errorMessage: String? = null,
    val canLoadMore: Boolean = true,
)
