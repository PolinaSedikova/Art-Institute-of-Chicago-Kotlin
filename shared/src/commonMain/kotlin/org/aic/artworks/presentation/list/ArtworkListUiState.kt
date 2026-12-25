package org.aic.artworks.presentation.list

import androidx.compose.runtime.Immutable
import org.aic.artworks.domain.model.Artwork

/**
 * Состояние экрана каталога. Режимы (загрузка, данные, ошибка) взаимоисключающие,
 * поэтому комбинации вроде «загрузка + ошибка» непредставимы. Поисковый запрос,
 * фильтр избранного и набор избранных id живут вне режима и переживают его смену.
 */
@Immutable
sealed interface ArtworkListState {
    @Immutable
    data object Loading : ArtworkListState

    @Immutable
    data class Content(
        val artworks: List<Artwork>,
        val isOffline: Boolean = false,
        val isLoadingMore: Boolean = false,
        val canLoadMore: Boolean = false
    ) : ArtworkListState

    @Immutable
    data class Error(val message: String) : ArtworkListState
}

@Immutable
data class ArtworkListUiState(
    val query: String = "",
    val favoritesOnly: Boolean = false,
    val favoriteIds: Set<Int> = emptySet(),
    val state: ArtworkListState = ArtworkListState.Loading
)
