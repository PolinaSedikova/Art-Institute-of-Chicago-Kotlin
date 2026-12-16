package org.aic.artworks.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class ArtworkDetails(
    val artwork: Artwork,
    val related: List<Artwork> = emptyList(),
    val isFromCache: Boolean = false,
)
