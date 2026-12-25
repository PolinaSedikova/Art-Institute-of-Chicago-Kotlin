package org.aic.artworks.presentation.detail

import androidx.compose.runtime.Immutable
import org.aic.artworks.domain.model.Artwork

/**
 * Состояние экрана деталей: ровно один из режимов загрузки, контента или ошибки.
 * Набор избранных id ортогонален режиму и живёт в [ArtworkDetailUiState].
 */
@Immutable
sealed interface ArtworkDetailState {
    @Immutable
    data object Loading : ArtworkDetailState

    @Immutable
    data class Content(
        val artwork: Artwork,
        val relatedArtworks: List<Artwork>,
        val isOffline: Boolean = false
    ) : ArtworkDetailState

    @Immutable
    data class Error(val message: String) : ArtworkDetailState
}

@Immutable
data class ArtworkDetailUiState(
    val favoriteIds: Set<Int> = emptySet(),
    val state: ArtworkDetailState = ArtworkDetailState.Loading
)
