package org.aic.artworks.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ArtworksResponseDto(
    val pagination: PaginationDto? = null,
    val data: List<ArtworkDto> = emptyList(),
)

@Serializable
data class ArtworkResponseDto(
    val data: ArtworkDto? = null,
)

@Serializable
data class PaginationDto(
    val total: Int = 0,
    @SerialName("total_pages") val totalPages: Int = 0,
    @SerialName("current_page") val currentPage: Int = 1,
)
