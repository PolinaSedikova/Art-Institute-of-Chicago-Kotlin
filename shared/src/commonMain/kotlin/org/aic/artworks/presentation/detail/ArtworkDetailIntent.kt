package org.aic.artworks.presentation.detail

sealed interface ArtworkDetailIntent {
    data class RelatedArtworkClicked(val id: Int) : ArtworkDetailIntent
    data class ToggleFavorite(val id: Int) : ArtworkDetailIntent
    data object Retry : ArtworkDetailIntent
}
