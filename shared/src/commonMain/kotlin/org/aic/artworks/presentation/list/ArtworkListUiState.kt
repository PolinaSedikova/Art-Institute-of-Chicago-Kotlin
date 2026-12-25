package org.aic.artworks.presentation.list

import androidx.compose.runtime.Immutable
import org.aic.artworks.domain.model.Artwork

/**
 * Состояние экрана каталога. Взаимоисключающие режимы (загрузка, данные, ошибка)
 * выражены типами, поэтому комбинации вроде «загрузка + ошибка» невозможны.
 */
@Immutable
sealed interface ArtworkListState {
    @Immutable
    data object Loading : ArtworkListState

    @Immutable
    data class Content(
        val artworks: List<Artwork>,
        val isLoadingMore: Boolean = false,
        val canLoadMore: Boolean = false
    ) : ArtworkListState

    @Immutable
    data class Error(val message: String) : ArtworkListState
}

@Immutable
data class ArtworkListUiState(
    val query: String = "",
    val state: ArtworkListState = ArtworkListState.Loading
)
