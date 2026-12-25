package org.aic.artworks.presentation.list

sealed interface ArtworkListIntent {
    data class QueryChanged(val query: String) : ArtworkListIntent
    data class CardClicked(val id: Int) : ArtworkListIntent
    data object LoadMore : ArtworkListIntent
    data object Retry : ArtworkListIntent
}
