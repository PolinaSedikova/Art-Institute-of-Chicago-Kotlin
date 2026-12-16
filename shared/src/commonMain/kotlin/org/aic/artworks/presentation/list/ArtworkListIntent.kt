package org.aic.artworks.presentation.list

sealed interface ArtworkListIntent {
    data class QueryChanged(val query: String) : ArtworkListIntent
    data class CardClicked(val id: Int) : ArtworkListIntent
    data class ToggleFavorite(val id: Int) : ArtworkListIntent
    data class SetFavoritesOnly(val enabled: Boolean) : ArtworkListIntent
    data object LoadMore : ArtworkListIntent
    data object Retry : ArtworkListIntent
}
