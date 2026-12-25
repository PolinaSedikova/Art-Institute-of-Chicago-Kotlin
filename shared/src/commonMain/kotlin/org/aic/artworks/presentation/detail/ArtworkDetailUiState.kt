package org.aic.artworks.presentation.detail

import androidx.compose.runtime.Immutable
import org.aic.artworks.domain.model.Artwork

/**
 * Состояние экрана деталей: ровно один из режимов загрузки, контента или ошибки.
 */
@Immutable
sealed interface ArtworkDetailUiState {
    @Immutable
    data object Loading : ArtworkDetailUiState

    @Immutable
    data class Content(
        val artwork: Artwork,
        val relatedArtworks: List<Artwork>
    ) : ArtworkDetailUiState

    @Immutable
    data class Error(val message: String) : ArtworkDetailUiState
}
